package jp.axer.cocoainput.util;

public final class TextSanitizer {
    private TextSanitizer() {}

    public static boolean isAllowedChatChar(char c) {
        return c != '\u00A7' && c >= ' ' && c != 0x7F;
    }

    public static String sanitize(String input, boolean allowNewlines) {
        if (input == null || input.isEmpty()) return "";
        int len = input.length();
        StringBuilder out = null;
        for (int i = 0; i < len; ) {
            char c = input.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < len && Character.isLowSurrogate(input.charAt(i + 1))) {
                    if (out != null) {
                        out.append(c).append(input.charAt(i + 1));
                    }
                    i += 2;
                    continue;
                }
                if (out == null) out = new StringBuilder(len).append(input, 0, i);
                i++;
                continue;
            }
            if (Character.isLowSurrogate(c) || c == '\u00A7' || c == 0x7F || (c < ' ' && !(allowNewlines && c == '\n'))) {
                if (out == null) out = new StringBuilder(len).append(input, 0, i);
                i++;
                continue;
            }
            if (out != null) out.append(c);
            i++;
        }
        return out == null ? input : out.toString();
    }

    public static String sanitizeChat(String input) {
        if (input == null || input.isEmpty()) return "";
        int len = input.length();
        StringBuilder out = null;
        for (int i = 0; i < len; ) {
            char c = input.charAt(i);
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < len && Character.isLowSurrogate(input.charAt(i + 1))) {
                    if (out != null) {
                        out.append(c).append(input.charAt(i + 1));
                    }
                    i += 2;
                    continue;
                }
                if (out == null) out = new StringBuilder(len).append(input, 0, i);
                i++;
                continue;
            }
            if (Character.isLowSurrogate(c) || !isAllowedChatChar(c)) {
                if (out == null) out = new StringBuilder(len).append(input, 0, i);
                i++;
                continue;
            }
            if (out != null) out.append(c);
            i++;
        }
        return out == null ? input : out.toString();
    }
}
