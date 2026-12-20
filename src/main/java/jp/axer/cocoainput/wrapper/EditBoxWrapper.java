package jp.axer.cocoainput.wrapper;

import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.EmiInput;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.ModLogger;
import jp.axer.cocoainput.util.PreeditCharSequence;
import jp.axer.cocoainput.util.Rect;
import net.minecraft.Util;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.FormattedCharSequence;

public class EditBoxWrapper extends IMEReceiver {
    private final IMEOperator myIME;
    private final EditBox owner;

    public EditBoxWrapper(EditBox field) {
        ModLogger.debug("EditBox init: " + field.hashCode());
        owner = field;
        // EMI parses the actual field contents as a query; keep styling off there too.
        if (field instanceof EmiInput) allowTextDecoration = () -> false;
        myIME = CocoaInput.getController().generateIMEOperator(this);
    }

    public void setCanLoseFocus(boolean newParam) {
        if (!newParam) setFocused(true);
    }

    public void setFocused(boolean newParam) {
        if (owner instanceof EmiInput search && !newParam) {
            search.cocoainput$setComposing(false);
        }
        myIME.setFocused(newParam);
    }

    public FormattedCharSequence decorate(FormattedCharSequence sequence, int displayPos) {
        if (!isComposing() || (allowTextDecoration != null && !allowTextDecoration.getAsBoolean())) {
            return sequence;
        }
        return new PreeditCharSequence(
            sequence,
            displayPos,
            getPreeditStart(),
            getPreeditLength(),
            getClauseStart(),
            getClauseLength(),
            isAdvancedPreeditDraw()
        );
    }

    @Override
    public void setMarkedText(String text, int caret, int length, int start, int end) {
        if (owner instanceof EmiInput search) {
            search.cocoainput$setComposing(!text.isEmpty());
        }
        super.setMarkedText(text, caret, length, start, end);
    }

    @Override
    public void insertText(String text, int start, int length) {
        if (owner instanceof EmiInput search) search.cocoainput$setComposing(false);
        super.insertText(text, start, length);
    }

    @Override
    public void cancelComposition() {
        if (owner instanceof EmiInput search) search.cocoainput$setComposing(false);
        super.cancelComposition();
    }

    @Override
    protected void insertTextNative(String text) {
        if (!text.isEmpty() && owner.isFocused()) {
            owner.insertText(text);
        } else if (!text.isEmpty()) {
            super.insertTextNative(text);
        }
    }

    @Override
    protected void insertTextEmurated(String text) {
        insertTextNative(text);
    }

    @Override
    protected void setText(String text) {
        owner.setValue(text);
    }

    @Override
    protected String getText() {
        return owner.value;
    }

    @Override
    protected void setCursorInvisible() {
        // (Util.getMillis() - this.focusedTime) / 300L % 2L == 0L ... true draws cursor
        owner.focusedTime = (Util.getMillis() / 300L) * 300L - 1L;
    }

    @Override
    protected int getCursorPos() {
        return owner.getCursorPosition();
    }

    @Override
    protected void setCursorPos(int p) {
        owner.moveCursorTo(p, false);
    }

    @Override
    protected void setSelectionPos(int p) {
        owner.setHighlightPos(p);
    }

    @Override
    public Rect getRect() {
        String value = owner.getValue();
        int pos = Math.clamp(isComposing() ? originalCursorPosition : owner.getCursorPosition(), 0, value.length());
        return new Rect(
            owner.font.width(value.substring(0, pos)) + (owner.bordered ? owner.getX() + 4 : owner.getX()),
            owner.font.lineHeight + (owner.bordered ? owner.getY() + (owner.getHeight() - 8) / 2 : owner.getY()),
            owner.getWidth(),
            owner.getHeight()
        );
    }

    @Override
    protected void notifyParent(String text) {
        owner.onValueChange(text);
    }
}
