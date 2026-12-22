package nimflick;

import java.util.*;

/** Bounded JSON reader for the two local HTTP interfaces. */
final class Json {
    private final String src;
    private int i;
    private Json(String src) { this.src = src; }

    static Object parse(String src) {
        Json parser = new Json(src);
        Object result = parser.read(0);
        parser.ws();
        if (parser.i != src.length()) throw invalid();
        return result;
    }

    static String string(Object value) {
        if (value instanceof String s) return s;
        throw invalid();
    }

    static Map<?, ?> object(Object value) {
        if (value instanceof Map<?, ?> m) return m;
        throw invalid();
    }

    static String quote(String s) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '\\', '"' -> out.append('\\').append(c);
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 32) out.append(String.format("\\u%04x", (int)c));
                    else out.append(c);
                }
            }
        }
        return out.append('"').toString();
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Unexpected JSON from the local service.");
    }
    private void ws() { while (i < src.length() && " \n\r\t".indexOf(src.charAt(i)) >= 0) i++; }
    private boolean eat(char c) {
        if (i < src.length() && src.charAt(i) == c) { i++; return true; }
        return false;
    }
    private void expect(char c) { if (!eat(c)) throw invalid(); }

    private Object read(int depth) {
        ws();
        if (depth > 24 || i == src.length()) throw invalid();
        if (eat('{')) {
            var map = new HashMap<String,Object>();
            ws();
            if (eat('}')) return map;
            do {
                ws();
                String key = readString();
                if (map.containsKey(key)) throw invalid();
                ws(); expect(':');
                map.put(key, read(depth + 1));
                ws();
            } while (eat(','));
            expect('}');
            return map;
        }
        if (eat('[')) {
            var list = new ArrayList<Object>();
            ws();
            if (eat(']')) return list;
            do { list.add(read(depth + 1)); ws(); } while (eat(','));
            expect(']');
            return list;
        }
        if (src.charAt(i) == '"') return readString();
        if (src.startsWith("null",i)) { i+=4; return null; }
        if (src.startsWith("true",i)) { i+=4; return true; }
        if (src.startsWith("false",i)) { i+=5; return false; }
        int start = i;
        eat('-');
        if (!eat('0')) digits();
        boolean decimal = eat('.');
        if (decimal) digits();
        if (eat('e') || eat('E')) {
            decimal = true;
            if (!eat('+')) eat('-');
            digits();
        }
        String number = src.substring(start,i);
        try {
            if (!decimal) return Long.parseLong(number);
            return Double.parseDouble(number);
        } catch (NumberFormatException e) { throw invalid(); }
    }

    private void digits() {
        int start = i;
        while (i < src.length() && src.charAt(i) >= '0' && src.charAt(i) <= '9') i++;
        if (start == i) throw invalid();
    }

    private String readString() {
        expect('"');
        StringBuilder out = new StringBuilder();
        while (i < src.length()) {
            char c = src.charAt(i++);
            if (c == '"') return out.toString();
            if (c < 32) throw invalid();
            if (c == '\\') {
                if (i == src.length()) throw invalid();
                c = src.charAt(i++);
                int idx = "\"\\/bfnrt".indexOf(c);
                if (idx >= 0) c = "\"\\/\b\f\n\r\t".charAt(idx);
                else if (c == 'u' && i+4 <= src.length()) {
                    int code = 0;
                    for (int k = 0; k < 4; k++) {
                        int digit = Character.digit(src.charAt(i++),16);
                        if (digit < 0) throw invalid();
                        code = code * 16 + digit;
                    }
                    c = (char)code;
                } else throw invalid();
            }
            out.append(c);
        }
        throw invalid();
    }
}
