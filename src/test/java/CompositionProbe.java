import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.Rect;
import jp.axer.cocoainput.util.TextSanitizer;
import jp.axer.cocoainput.util.XimPatch;

public class CompositionProbe extends IMEReceiver {
    String value = "abc";
    int cursor = 1, writes, maxLen = 256, maxWidth = 9999;

    protected void setText(String text) {
        if (text.length() > maxLen) text = text.substring(0, maxLen);
        value = text;
        writes++;
    }
    protected String getText() { return value; }
    protected int getCursorPos() { return cursor; }
    protected void setCursorPos(int p) {
        if (p < 0 || p > value.length()) throw new AssertionError("cursor out of bounds: " + p + " for " + value.length());
        cursor = p;
    }
    protected void setSelectionPos(int p) {}
    protected void setCursorInvisible() {}
    public Rect getRect() { return null; }
    protected boolean isNativeCharTyped() { return true; }
    protected boolean isAdvancedPreeditDraw() { return true; }
    protected String filterCandidate(String prefix, String inserted, String suffix) {
        int room = Math.max(0, maxWidth - prefix.length() - suffix.length());
        return inserted.length() > room ? inserted.substring(0, room) : inserted;
    }
    protected void insertTextNative(String s) {
        String updated = new StringBuilder(value).insert(cursor, s).toString();
        if (updated.length() > maxLen) updated = updated.substring(0, maxLen);
        cursor = Math.min(updated.length(), cursor + s.length());
        value = updated;
    }

    public static void main(String[] args) {
        // 1. No-op cancel without composition
        var box = new CompositionProbe();
        box.cancelComposition();
        assert box.writes == 0;

        // 2. Plain preedit never writes section signs, clamps invalid clause ranges
        box.setMarkedText("に", -1, 99, 0, 0);
        assert !box.value.contains("\u00A7") : box.value;
        assert box.isComposing() && box.value.equals("aにbc");
        box.setMarkedText("日本", 99, 3, 0, 0);
        assert !box.value.contains("\u00A7") && box.value.equals("a日本bc");
        box.cancelComposition();
        assert box.value.equals("abc") && box.cursor == 1 && !box.isComposing();

        // 3. Empty preedit cancels cleanly without poisoning field with formatting codes
        box.setMarkedText("かな", 0, 2, 0, 0);
        box.setMarkedText("", 0, 0, 0, 0);
        assert box.value.equals("abc") && !box.isComposing() && !box.value.contains("\u00A7");

        // 4. Rapid Meltype commit + immediate new preedit
        box.setMarkedText("に", 1, 0, 0, 0);
        box.insertText("日", 0, 0);
        box.setMarkedText("ほん", 0, 2, 0, 0);
        box.insertText("本", 0, 0);
        assert box.value.equals("a日本bc") && !box.value.contains("\u00A7");

        // 5. Sanitizer strips section sign, control chars, DEL, lone surrogates
        String dirty = "hi\u00A7r\n\t\u0000\u007F\uD800world\uD83D\uDE00";
        String clean = TextSanitizer.sanitize(dirty, false);
        assert clean.equals("hirworld\uD83D\uDE00") : clean;
        assert TextSanitizer.sanitizeChat(dirty).equals("hirworld\uD83D\uDE00");
        assert TextSanitizer.sanitize("a\nb\u00A7c", true).equals("a\nbc");

        // 6. External mutation resets state safely without deleting unrelated text
        box.setMarkedText("ほ", 0, 0, 0, 0);
        box.value = "";
        box.cursor = 0;
        box.cancelComposition();
        assert box.value.isEmpty() && box.cursor == 0 && !box.isComposing();

        // 7. maxLength truncation never desyncs replacement range
        var capped = new CompositionProbe();
        capped.value = "12345";
        capped.cursor = 5;
        capped.maxLen = 7;
        capped.setMarkedText("abcdef", 0, 2, 0, 0);
        assert capped.value.equals("12345ab") : capped.value;
        assert capped.getPreeditLength() == 2;
        capped.cancelComposition();
        assert capped.value.equals("12345") : capped.value;

        // 8. Width filter (Sign-style) trims preedit cleanly
        var sign = new CompositionProbe();
        sign.value = "ab";
        sign.cursor = 1;
        sign.maxWidth = 4;
        sign.setMarkedText("12345", 0, 2, 0, 0);
        assert sign.value.equals("a12b") : sign.value;
        sign.insertText("xy", 0, 0);
        assert sign.value.equals("axyb") : sign.value;

        // 9. XIM incremental PreeditDraw patching
        var buf = new StringBuilder("にほんご");
        assert XimPatch.apply(buf, 2, 2, "語").equals("にほ語");
        assert XimPatch.apply(buf, 0, 2, "日本").equals("日本語");
        assert XimPatch.apply(buf, 99, 5, "!").equals("日本語!");
        assert XimPatch.apply(buf, 0, 99, "").isEmpty();
    }
}
