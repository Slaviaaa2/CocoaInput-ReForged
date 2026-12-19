import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.Rect;

public class CompositionProbe extends IMEReceiver {
    String value = "abc";
    int cursor = 1, writes;
    protected void setText(String text) { value = text; writes++; }
    protected String getText() { return value; }
    protected int getCursorPos() { return cursor; }
    protected void setCursorPos(int p) {
        if (p < 0 || p > value.length()) throw new AssertionError(p);
        cursor = p;
    }
    protected void setSelectionPos(int p) {}
    protected void setCursorInvisible() {}
    public Rect getRect() { return null; }
    protected void insertTextNative(String s) {
        value = new StringBuilder(value).insert(cursor, s).toString();
        cursor += s.length();
    }
    public static void main(String[] args) {
        var box = new CompositionProbe();
        box.cancelComposition();
        assert box.writes == 0;
        box.setMarkedText("に", -1, 99, 0, 0);
        box.setMarkedText("日本", 99, 3, 0, 0);
        box.cancelComposition();
        assert box.value.equals("abc") && box.cursor == 1;
        box.setMarkedText("に", 1, 0, 0, 0);
        box.insertText("日", 0, 0);
        box.insertText("本", 0, 0);
        assert box.value.equals("a日本bc");
        box.setMarkedText("ほ", 0, 0, 0, 0);
        box.value = "";
        box.cancelComposition();
        assert box.value.isEmpty() && box.cursor == 0;
    }
}
