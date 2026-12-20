package jp.axer.cocoainput.wrapper;

import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.ModLogger;
import jp.axer.cocoainput.util.Rect;
import jp.axer.cocoainput.util.TextSanitizer;
import jp.axer.cocoainput.util.WrapperUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.HangingSignEditScreen;
import net.minecraft.world.level.block.StandingSignBlock;

public class AbstractSignEditScreenWrapper extends IMEReceiver {
    private final AbstractSignEditScreen owner;
    private final IMEOperator myIME;

    public AbstractSignEditScreenWrapper(AbstractSignEditScreen field) {
        ModLogger.debug("AbstractSignEditScreen init: " + field.hashCode());
        owner = field;
        myIME = CocoaInput.getController().generateIMEOperator(this);
        myIME.setFocused(true);
    }

    public void close() {
        cancelComposition();
        myIME.setFocused(false);
        myIME.removeInstance();
    }

    public void onLineChanged() {
        cancelComposition();
        beginInput();
        myIME.setFocused(true);
        onCursorChanged();
    }

    private Font getFont() {
        try {
            return WrapperUtil.makeFont(owner);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    protected String filterCandidate(String prefix, String inserted, String suffix) {
        if (inserted.isEmpty()) return "";
        Font font = getFont();
        if (font == null || owner.sign == null) return inserted;
        int maxWidth = owner.sign.getMaxTextLineWidth();
        int used = font.width(prefix) + font.width(suffix);
        if (used >= maxWidth) return "";
        int budget = maxWidth - used;
        if (font.width(inserted) <= budget) return inserted;
        StringBuilder fit = new StringBuilder(inserted.length());
        for (int i = 0; i < inserted.length(); ) {
            int cp = inserted.codePointAt(i);
            int charCount = Character.charCount(cp);
            fit.appendCodePoint(cp);
            if (font.width(fit.toString()) > budget) {
                fit.setLength(fit.length() - charCount);
                break;
            }
            i += charCount;
        }
        return fit.toString();
    }

    @Override
    protected void setText(String text) {
        String safe = TextSanitizer.sanitize(text, false);
        owner.setMessage(safe);
    }

    @Override
    protected String getText() {
        if (owner.line < 0 || owner.line >= owner.messages.length) return "";
        String line = owner.messages[owner.line];
        return line == null ? "" : line;
    }

    @Override
    protected void setCursorInvisible() {
        owner.frame = 6;
    }

    @Override
    protected int getCursorPos() {
        if (owner.signField == null) return getText().length();
        return Math.clamp(owner.signField.getCursorPos(), 0, getText().length());
    }

    @Override
    protected void setCursorPos(int p) {
        if (owner.signField == null) return;
        owner.signField.setCursorPos(Math.clamp(p, 0, getText().length()), false);
    }

    @Override
    protected void setSelectionPos(int p) {
        if (owner.signField == null) return;
        int clamped = Math.clamp(p, 0, getText().length());
        owner.signField.setSelectionRange(clamped, clamped);
    }

    @Override
    public Rect getRect() {
        Font font = getFont();
        String current = getText();
        int pos = Math.clamp(isComposing() ? originalCursorPosition : getCursorPos(), 0, current.length());
        int lineHeight = owner.sign != null ? owner.sign.getTextLineHeight() : 10;
        float y;
        if (owner instanceof HangingSignEditScreen) {
            y = 125 + (owner.line - 1) * lineHeight;
        } else {
            y = 91 + (owner.line - 1) * lineHeight;
            if (owner.sign != null && !(owner.sign.getBlockState().getBlock() instanceof StandingSignBlock)) {
                y += 30;
            }
        }
        int offset = font != null ? font.width(current.substring(0, pos)) / 2 : 0;
        return new Rect(owner.width / 2f + offset, y, 0, lineHeight);
    }

    public int renewCursorCounter() {
        return owner.frame + (cursorVisible ? 1 : 0);
    }
}
