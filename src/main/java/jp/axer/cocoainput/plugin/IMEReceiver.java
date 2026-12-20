package jp.axer.cocoainput.plugin;

import java.util.function.BooleanSupplier;
import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.util.Rect;
import jp.axer.cocoainput.util.TextSanitizer;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

public abstract class IMEReceiver {
	private int length = 0;
	private int clauseStart = 0;
	private int clauseLength = 0;
	private int caretOffset = 0;
	private boolean internalUpdate = false;
	private @Nullable String lastComposedSnapshot = null;
	protected boolean cursorVisible = true;
	private boolean preeditBegin = false;
	protected int originalCursorPosition = 0;
	protected @Nullable BooleanSupplier allowTextDecoration;

	public boolean isComposing() {
		return preeditBegin && length > 0;
	}

	public int getPreeditStart() {
		return originalCursorPosition;
	}

	public int getPreeditLength() {
		return length;
	}

	public int getClauseStart() {
		return clauseStart;
	}

	public int getClauseLength() {
		return clauseLength;
	}

	public int getCaretOffset() {
		return caretOffset;
	}

	public boolean isInternalUpdate() {
		return internalUpdate;
	}

	protected boolean allowNewlines() {
		return false;
	}

	protected String filterCandidate(String prefix, String inserted, String suffix) {
		return inserted;
	}

	protected void onCursorChanged() {
	}

	/** Capture the insertion point before an input method starts composing. */
	public void beginInput() {
		if (!preeditBegin) {
			String value = safeGetText();
			originalCursorPosition = Math.clamp(getCursorPos(), 0, value.length());
		}
	}

	private String safeGetText() {
		String value = getText();
		return value == null ? "" : value;
	}

	private void setTextInternal(String text) {
		boolean prev = internalUpdate;
		internalUpdate = true;
		try {
			setText(text);
		} finally {
			internalUpdate = prev;
		}
	}

	private void setCursorInternal(int pos) {
		boolean prev = internalUpdate;
		internalUpdate = true;
		try {
			String value = safeGetText();
			int clamped = Math.clamp(pos, 0, value.length());
			setCursorPos(clamped);
			setSelectionPos(clamped);
		} finally {
			internalUpdate = prev;
		}
	}

	private void clearState() {
		preeditBegin = false;
		length = 0;
		clauseStart = 0;
		clauseLength = 0;
		caretOffset = 0;
		lastComposedSnapshot = null;
		cursorVisible = true;
	}

	private void syncWithExternalEdit(String value) {
		if (preeditBegin && lastComposedSnapshot != null && !value.equals(lastComposedSnapshot)) {
			clearState();
			originalCursorPosition = Math.clamp(getCursorPos(), 0, value.length());
		}
	}

	/** Replace [pos, pos + len) with plain text and return how many characters actually landed. */
	private int replaceMarkedText(String text, int pos, int len) {
		String value = safeGetText();
		int start = Math.clamp(pos, 0, value.length());
		int end = Math.clamp(start + Math.max(0, len), start, value.length());
		String prefix = value.substring(0, start);
		String suffix = value.substring(end);
		String accepted = filterCandidate(prefix, text, suffix);
		originalCursorPosition = start;
		setTextInternal(prefix + accepted + suffix);
		String updated = safeGetText();
		int baseLen = Math.min(updated.length(), prefix.length() + suffix.length());
		return Math.max(0, updated.length() - baseLen);
	}

	// Focus loss or empty preedit without active composition must not rewrite the field.
	public void cancelComposition() {
		if (!preeditBegin) {
			clearState();
			return;
		}
		String value = safeGetText();
		boolean matches = lastComposedSnapshot == null || value.equals(lastComposedSnapshot);
		int savedStart = Math.clamp(originalCursorPosition, 0, value.length());
		int savedLen = length;
		clearState();
		if (matches && savedLen > 0) {
			replaceMarkedText("", savedStart, savedLen);
			setCursorInternal(savedStart);
			onCursorChanged();
		}
	}

	public void insertText(String aString, int position1, int length1) {
		String sanitized = TextSanitizer.sanitize(aString, allowNewlines());
		String value = safeGetText();
		syncWithExternalEdit(value);
		if (preeditBegin) {
			int savedStart = Math.clamp(originalCursorPosition, 0, value.length());
			int savedLen = length;
			clearState();
			if (savedLen > 0) {
				replaceMarkedText("", savedStart, savedLen);
				setCursorInternal(savedStart);
			}
		} else {
			clearState();
			beginInput();
		}
		if (sanitized.isEmpty()) {
			onCursorChanged();
			return;
		}
		if (isNativeCharTyped()) {
			insertTextNative(sanitized);
		} else {
			insertTextEmurated(sanitized);
		}
		onCursorChanged();
	}

	protected boolean isNativeCharTyped() {
		return CocoaInput.config == null || CocoaInput.config.isNativeCharTyped();
	}

	protected boolean isAdvancedPreeditDraw() {
		return CocoaInput.config == null || CocoaInput.config.isAdvancedPreeditDraw();
	}

	public void setMarkedText(String aString, int position1, int length1, int position2, int length2) {
		String sanitized = TextSanitizer.sanitize(aString, allowNewlines());
		if (sanitized.isEmpty()) {
			cancelComposition();
			return;
		}
		String value = safeGetText();
		syncWithExternalEdit(value);
		if (!preeditBegin) {
			originalCursorPosition = Math.clamp(getCursorPos(), 0, value.length());
			preeditBegin = true;
		}
		int insertedLen = replaceMarkedText(sanitized, originalCursorPosition, length);
		length = insertedLen;
		if (insertedLen == 0) {
			clearState();
			onCursorChanged();
			return;
		}
		int rawStart = Math.clamp(position1, 0, insertedLen);
		int rawLen = Math.clamp(length1, 0, insertedLen - rawStart);
		boolean allowDecor = allowTextDecoration == null || allowTextDecoration.getAsBoolean();
		if (allowDecor && isAdvancedPreeditDraw()) {
			clauseStart = rawStart;
			clauseLength = rawLen;
			caretOffset = rawLen > 0 ? rawStart : Math.clamp(position1, 0, insertedLen);
		} else {
			clauseStart = 0;
			clauseLength = 0;
			caretOffset = insertedLen;
		}
		lastComposedSnapshot = safeGetText();
		if (allowDecor) {
			cursorVisible = rawLen == 0;
			if (cursorVisible) {
				setCursorInternal(originalCursorPosition + caretOffset);
			} else {
				setCursorInvisible();
				setCursorInternal(originalCursorPosition + clauseStart);
			}
		} else {
			cursorVisible = false;
			setCursorInvisible();
			setCursorInternal(originalCursorPosition + insertedLen);
		}
		onCursorChanged();
	}

	public abstract Rect getRect();

	abstract protected void setText(String text);

	abstract protected String getText();

	abstract protected void setCursorInvisible();

	abstract protected int getCursorPos();

	abstract protected void setCursorPos(int p);

	abstract protected void setSelectionPos(int p);

	protected void insertTextNative(String text) {
		text.codePoints().forEach(c -> {
			Minecraft instance = Minecraft.getInstance();
			instance.keyboardHandler.charTyped(instance.getWindow().getWindow(), c, 0);
		});
	}

	protected void insertTextEmurated(String aString) {
		String value = safeGetText();
		int pos = Math.clamp(getCursorPos(), 0, value.length());
		int inserted = replaceMarkedText(aString, pos, 0);
		length = 0;
		setCursorInternal(pos + inserted);
		notifyParent(safeGetText());
	}

	protected void notifyParent(String text) {
	}
}
