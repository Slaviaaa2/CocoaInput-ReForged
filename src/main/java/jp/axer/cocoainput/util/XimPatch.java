package jp.axer.cocoainput.util;

/** Pure Java helper for applying XIM incremental PreeditDraw patches safely. */
public final class XimPatch {
    private XimPatch() {}

    public static String apply(StringBuilder buf, int chgFirst, int chgLength, String text) {
        int start = Math.clamp(chgFirst, 0, buf.length());
        int end = Math.clamp(start + Math.max(0, chgLength), start, buf.length());
        buf.replace(start, end, text == null ? "" : text);
        return buf.toString();
    }
}
