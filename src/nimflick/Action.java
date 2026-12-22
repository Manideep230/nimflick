package nimflick;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** One proposed operation. Coordinates are logical pixels on the primary display. */
record Action(Kind kind, int x, int y, String text, String note) {
    enum Kind { POINT, CLICK, TYPE, UP, DOWN, ANSWER }

    Action {
        if (kind == null || text == null || note == null) throw new IllegalArgumentException("Incomplete step.");
        if (kind == Kind.TYPE) Keys.validate(text);
        else if (!text.isEmpty()) throw new IllegalArgumentException("Unexpected text.");
        if (note.isBlank() || note.length() > 280 || note.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Expected a short, single-line explanation.");
    }

    boolean targeted() {
        return kind == Kind.POINT || kind == Kind.CLICK || kind == Kind.UP || kind == Kind.DOWN;
    }

    boolean input() { return kind != Kind.POINT && kind != Kind.ANSWER; }

    String label() {
        return switch (kind) {
            case POINT -> "Show marker";
            case CLICK -> "Click once";
            case TYPE -> "Type text";
            case UP -> "Scroll up";
            case DOWN -> "Scroll down";
            case ANSWER -> "Guidance";
        };
    }

    static Action at(Kind kind, Point p, String note) {
        return new Action(kind, p.x, p.y, "", note);
    }

    static Action reply(String note) { return new Action(Kind.ANSWER, 0, 0, "", note); }

    static Action manual(String raw, Rectangle area) {
        String cmd = raw.stripLeading();
        String lower = cmd.toLowerCase(Locale.ROOT).stripTrailing();
        if (lower.startsWith("type "))
            return new Action(Kind.TYPE, 0, 0, cmd.substring(5), "Type into the focused field using a US keyboard layout. No Enter key.");
        if (lower.equals("scroll up") || lower.equals("scroll down")) {
            return at(lower.endsWith("up") ? Kind.UP : Kind.DOWN, new Point((int)area.getCenterX(), (int)area.getCenterY()),
                    "Move to the center of the selected area and scroll three ticks.");
        }
        return null;
    }

    // A model can propose a pointer or one click. It never supplies keystrokes.
    static Action fromModel(String json, Rectangle area, boolean guide) {
        Map<?, ?> data = Json.object(Json.parse(json));
        if (!data.keySet().equals(Set.of("action","x","y","note")))
            throw new IllegalArgumentException("Unexpected model fields.");
        String action = Json.string(data.get("action"));
        String note = Json.string(data.get("note"));
        if (note.length() > 180) throw new IllegalArgumentException("Model explanation is too long.");
        int x = position(data.get("x"), area.x, area.width);
        int y = position(data.get("y"), area.y, area.height);
        if (action.equals("answer")) return reply(note);
        if (!action.equals("click") && !action.equals("point"))
            throw new IllegalArgumentException("Unsupported model action.");
        Kind kind = guide || action.equals("point") ? Kind.POINT : Kind.CLICK;
        return new Action(kind, x, y, "", note);
    }

    private static int position(Object value, int origin, int length) {
        if (!(value instanceof Long v) || v < 0 || v > 1000 || length < 1)
            throw new IllegalArgumentException("Invalid target coordinates.");
        return origin + (int)Math.round(v * (length - 1) / 1000.0);
    }
}
