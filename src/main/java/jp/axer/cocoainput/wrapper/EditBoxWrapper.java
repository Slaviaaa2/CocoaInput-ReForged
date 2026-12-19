
package jp.axer.cocoainput.wrapper;

import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.EmiInput;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.ModLogger;
import jp.axer.cocoainput.util.Rect;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.Util;

public class EditBoxWrapper extends IMEReceiver {
    private IMEOperator myIME;
    private EditBox owner;

    public EditBoxWrapper(EditBox field) {
        ModLogger.debug("EditBox init: " + field.hashCode());
        owner = field;
        // EMI parses the actual field contents as a query, including formatting codes.
        if (field instanceof EmiInput) allowTextDecoration = () -> false;
        myIME = CocoaInput.getController().generateIMEOperator(this);
    }

    public void setCanLoseFocus(boolean newParam) {
        if (!newParam) setFocused(true);
    }

    public void setFocused(boolean newParam) {
        if (owner instanceof EmiInput search) {
            if (!newParam) search.cocoainput$setComposing(false);
        } else {
            owner.setFormatter((text, offset) -> Component.literal(text).getVisualOrderText());
        }
        myIME.setFocused(newParam);
    }

    @Override
    public void setMarkedText(String text, int caret, int length, int start, int end) {
        if (owner instanceof EmiInput search) {
            if (text.isEmpty()) {
                cancelComposition();
                return;
            }
            search.cocoainput$setComposing(true);
        }
        super.setMarkedText(text, caret, length, start, end);
    }

    @Override
    public void insertText(String text, int start, int length) {
        if (owner instanceof EmiInput search) search.cocoainput$setComposing(false);
        super.insertText(text, start, length);
    }

    @Override
    protected void insertTextNative(String text) {
        if (owner instanceof EmiInput) {
            if (!text.isEmpty()) owner.insertText(text);
        } else {
            super.insertTextNative(text);
        }
    }

    @Override
    protected void insertTextEmurated(String text) {
        if (owner instanceof EmiInput) insertTextNative(text);
        else super.insertTextEmurated(text);
    }

    protected void setText(String text) {
        owner.setValue(text);
    }

	protected String getText() {
		return owner.value;
	}

	protected void setCursorInvisible() {
        //(Util.getMillis() - this.focusedTime) / 300L % 2L == 0L ... true is drawing cursor
        owner.focusedTime = (long)(Util.getMillis() / 300) * 300 - 1;
	}

	protected int getCursorPos() {
		return owner.getCursorPosition();
	}

	protected void setCursorPos(int p) {
		owner.moveCursorTo(p, true);
	}

	protected void setSelectionPos(int p) {
		owner.setHighlightPos(p);
	}


    @Override
    public Rect getRect() {
        return new Rect(//{x,y}
                (owner.font.width(owner.getValue().substring(0, Math.clamp(originalCursorPosition, 0, owner.getValue().length()))) + (owner.bordered ? owner.getX() + 4 : owner.getX())),
                (owner.font.lineHeight + (owner.bordered ? owner.getY() + (owner.getHeight() - 8) / 2 : owner.getY())),
                owner.getWidth(),
                owner.getHeight()

        );
    }

	protected void notifyParent(String text) {
        owner.onValueChange(text);

	}


}
