package jp.axer.cocoainput.wrapper;

import java.util.List;
import java.util.Optional;
import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.ModLogger;
import jp.axer.cocoainput.util.Rect;
import jp.axer.cocoainput.util.TextSanitizer;
import jp.axer.cocoainput.util.WrapperUtil;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

public class BookEditScreenWrapper extends IMEReceiver {
    private final IMEOperator myIME;
    private final BookEditScreen owner;

    public BookEditScreenWrapper(BookEditScreen field) {
        ModLogger.debug("BookEditScreen init: " + field.hashCode());
        owner = field;
        this.allowTextDecoration = () -> !owner.isSigning;
        myIME = CocoaInput.getController().generateIMEOperator(this);
        myIME.setFocused(true);
    }

    public void close() {
        cancelComposition();
        myIME.setFocused(false);
        myIME.removeInstance();
    }

    @Override
    protected boolean allowNewlines() {
        return !owner.isSigning;
    }

    @Override
    protected void setText(String text) {
        String safe = TextSanitizer.sanitize(text, allowNewlines());
        if (owner.isSigning) {
            owner.title = safe.length() > 16 ? safe.substring(0, 16) : safe;
        } else {
            owner.setCurrentPageText(safe);
        }
    }

    @Override
    protected String getText() {
        String value = owner.isSigning ? owner.title : owner.getCurrentPageText();
        return value == null ? "" : value;
    }

    @Override
    protected void setCursorInvisible() {
        owner.frameTick = 6;
    }

    @Override
    protected int getCursorPos() {
        String value = getText();
        int raw = owner.isSigning
            ? (owner.titleEdit == null ? value.length() : owner.titleEdit.getCursorPos())
            : (owner.pageEdit == null ? value.length() : owner.pageEdit.getCursorPos());
        return Math.clamp(raw, 0, value.length());
    }

    @Override
    protected void setCursorPos(int p) {
        int clamped = Math.clamp(p, 0, getText().length());
        if (owner.isSigning) {
            if (owner.titleEdit != null) owner.titleEdit.setCursorPos(clamped, false);
        } else {
            if (owner.pageEdit != null) owner.pageEdit.setCursorPos(clamped, false);
        }
    }

    @Override
    protected void setSelectionPos(int p) {
        int clamped = Math.clamp(p, 0, getText().length());
        if (owner.isSigning) {
            if (owner.titleEdit != null) owner.titleEdit.setSelectionRange(clamped, clamped);
        } else {
            if (owner.pageEdit != null) owner.pageEdit.setSelectionRange(clamped, clamped);
        }
    }

    @Override
    public Rect getRect() {
        Font font = null;
        try {
            font = WrapperUtil.makeFont(owner);
        } catch (Exception ignored) {
        }
        if (font == null) return null;
        if (owner.isSigning) {
            String title = owner.title == null ? "" : owner.title;
            int pos = Math.clamp(isComposing() ? originalCursorPosition : getCursorPos(), 0, title.length());
            return new Rect(
                font.width(title.substring(0, pos)) / 2f + ((owner.width - 192) / 2f) + 36 + 58,
                50 + font.lineHeight,
                0,
                font.lineHeight
            );
        } else {
            String text = getText();
            int pos = Math.clamp(isComposing() ? originalCursorPosition : getCursorPos(), 0, text.length());
            String before = text.substring(0, pos);
            StringSplitter manager = font.getSplitter();
            List<FormattedText> lines = manager.splitLines(before, 116, Style.EMPTY);
            final String[] lastLine = {""};
            FormattedText.ContentConsumer<ComponentContents> acceptor = part -> {
                lastLine[0] = part;
                return Optional.empty();
            };
            if (!lines.isEmpty()) {
                lines.get(lines.size() - 1).visit(acceptor);
            }
            int lineCount = Math.max(1, lines.size());
            return new Rect(
                ((owner.width - 192) / 2f) + 36 + font.width(lastLine[0] == null ? "" : lastLine[0]),
                34 + lineCount * font.lineHeight,
                0,
                font.lineHeight
            );
        }
    }

    public int renewCursorCounter() {
        return owner.frameTick + (cursorVisible ? 1 : 0);
    }
}
