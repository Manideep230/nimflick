package nimflick;

import java.awt.event.KeyEvent;

/** Explicit keystroke vocabulary for direct user text only. */
final class Keys {
    private static final String BASE = "1234567890-=[]\\;',./" + (char)96;
    private static final String SHIFTED = "!@#$%^&*()_+{}|:\"<>?~";
    private static final int[] CODES = {
        KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5, KeyEvent.VK_6,
        KeyEvent.VK_7, KeyEvent.VK_8, KeyEvent.VK_9, KeyEvent.VK_0, KeyEvent.VK_MINUS, KeyEvent.VK_EQUALS,
        KeyEvent.VK_OPEN_BRACKET, KeyEvent.VK_CLOSE_BRACKET, KeyEvent.VK_BACK_SLASH, KeyEvent.VK_SEMICOLON,
        KeyEvent.VK_QUOTE, KeyEvent.VK_COMMA, KeyEvent.VK_PERIOD, KeyEvent.VK_SLASH, KeyEvent.VK_BACK_QUOTE
    };

    record Stroke(int code, boolean shift) {}
    static Stroke stroke(char c) {
        if (c == ' ') return new Stroke(KeyEvent.VK_SPACE, false);
        if (c >= 'a' && c <= 'z') return new Stroke(KeyEvent.VK_A+c-'a', false);
        if (c >= 'A' && c <= 'Z') return new Stroke(KeyEvent.VK_A+c-'A', true);
        int i = BASE.indexOf(c);
        if (i >= 0) return new Stroke(CODES[i], false);
        i = SHIFTED.indexOf(c);
        if (i >= 0) return new Stroke(CODES[i], true);
        throw new IllegalArgumentException("Use one line of printable US keyboard characters.");
    }

    static void validate(String text) {
        if (text.isBlank() || text.length() > 120)
            throw new IllegalArgumentException("Type between 1 and 120 characters.");
        for (char c : text.toCharArray()) stroke(c);
    }
}
