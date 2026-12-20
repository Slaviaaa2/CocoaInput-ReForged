package jp.axer.cocoainput.arch.x11;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;
import com.sun.jna.WString;
import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.CocoaInputController;
import jp.axer.cocoainput.plugin.CocoaInputScreen;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.Rect;
import jp.axer.cocoainput.util.XimPatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeX11;

public class X11Controller implements CocoaInputController {
	static volatile X11IMEOperator focusedOperator = null;
	private static final StringBuilder preeditBuffer = new StringBuilder();
	private static final AtomicInteger preeditGen = new AtomicInteger();
	private static final AtomicInteger commitGen = new AtomicInteger();

	/** Applies XIM incremental PreeditDraw patches to a StringBuilder safely. */
	public static String applyXimPatch(StringBuilder buf, int chgFirst, int chgLength, String text) {
		return XimPatch.apply(buf, chgFirst, chgLength, text);
	}

	Handle.DrawCallback c_draw = new Handle.DrawCallback() {
		@Override
		public void invoke(int caret, int chg_first, int chg_length, short length, boolean iswstring,
				String rawstring, WString rawwstring, int primary, int secondary, int tertiary) {
			X11IMEOperator target = focusedOperator;
			if (target == null) return;
			// Copy native string contents before returning from XIM callback.
			String chunk = iswstring && rawwstring != null ? rawwstring.toString() : rawstring;
			if (chunk == null) chunk = "";
			if (length > 0 && chunk.length() > length) {
				chunk = chunk.substring(0, length);
			}
			final String patch = chunk;
			final int clauseStart = Math.max(0, secondary);
			final int clauseLen = Math.max(0, tertiary - secondary);
			preeditGen.incrementAndGet();
			Minecraft.getInstance().execute(() -> {
				if (focusedOperator != target) return;
				String full = applyXimPatch(preeditBuffer, chg_first, chg_length, patch);
				if (full.isEmpty()) {
					preeditBuffer.setLength(0);
					target.owner.cancelComposition();
				} else {
					int pos = clauseLen > 0 ? Math.clamp(clauseStart, 0, full.length()) : Math.clamp(caret, 0, full.length());
					target.owner.setMarkedText(full, pos, clauseLen, 0, 0);
					updateCursorLocation(target.owner);
				}
			});
		}
	};

	private static int[] cursorLocation(IMEReceiver receiver) {
		if (receiver == null) return new int[] { 0, 0 };
		Rect rect = receiver.getRect();
		if (rect == null) return new int[] { 0, 0 };
		double scale = CocoaInput.getScreenScaledFactor();
		return new int[] {
			(int) Math.round(rect.getX() * scale),
			(int) Math.round(rect.getY() * scale)
		};
	}

	static void updateCursorLocation(IMEReceiver receiver) {
		int[] point = cursorLocation(receiver);
		Handle.INSTANCE.set_cursor_position(point[0], point[1]);
	}

	static void clearPreeditBuffer() {
		preeditBuffer.setLength(0);
		preeditGen.incrementAndGet();
	}

	Handle.DoneCallback c_done = new Handle.DoneCallback() {
		@Override
		public void invoke() {
			final X11IMEOperator target = focusedOperator;
			if (target == null) return;
			final int donePreeditGen = preeditGen.get();
			final int doneCommitGen = commitGen.get();
			// Defer one tick so Fcitx5's post-PreeditDone commit runs first;
			// Escape/cancel/auto-EN-switch without a commit clears cleanly.
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> mc.execute(() -> {
				if (focusedOperator == target && preeditGen.get() == donePreeditGen && commitGen.get() == doneCommitGen) {
					preeditBuffer.setLength(0);
					target.owner.cancelComposition();
				}
			}));
		}
	};

	private static void setupKeyboardEvent() {
		Minecraft mc = Minecraft.getInstance();
		GLFW.glfwSetCharModsCallback(window, (win, codepoint, mods) -> {
			final String ch = String.valueOf(Character.toChars(codepoint));
			commitGen.incrementAndGet();
			mc.execute(() -> {
				X11IMEOperator target = X11Controller.focusedOperator;
				if (target != null) {
					preeditBuffer.setLength(0);
					target.owner.insertText(ch, 0, 0);
				} else {
					mc.keyboardHandler.charTyped(win, codepoint, mods);
				}
			});
		});
	}

	private static final long window = Minecraft.getInstance().getWindow().getWindow();

	public X11Controller() throws IOException {
		if (GLFWNativeX11.glfwGetX11Display() == 0L) {
			throw new IOException("No X11 display");
		}
		CocoaInput.copyLibrary("libx11cocoainput.so", "x11/libx11cocoainput.so");
		Logger.log("Call clang initializer");
		long xWindow = GLFWNativeX11.glfwGetX11Window(window);
		if (xWindow == 0L) throw new IOException("No X11 window");
		int initialized = Handle.INSTANCE.initialize(window, xWindow, this.c_draw,
				this.c_done, Logger.clangLog, Logger.clangError, Logger.clangDebug);
		if (initialized == 0) {
			throw new IOException("Could not initialize an X11 input context");
		}
		setupKeyboardEvent();
		Handle.INSTANCE.set_focus(0);
		Logger.log("Finished clang initializer");
		Logger.log("X11Controller finished initialize");
	}

	@Override
	public IMEOperator generateIMEOperator(IMEReceiver arg0) {
		return new X11IMEOperator(arg0);
	}

	@Override
	public void screenOpenNotify(Screen gui) {
		if (gui instanceof CocoaInputScreen screen && screen.cocoainput$getReceiver() != null) {
			return;
		}
		X11IMEOperator current = X11Controller.focusedOperator;
		if (current != null) {
			current.setFocused(false);
			X11Controller.focusedOperator = null;
		}
	}
}
