package jp.axer.cocoainput.arch.x11;

import java.io.IOException;
import java.lang.reflect.Field;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWNativeX11;

import com.sun.jna.WString;

import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.CocoaInputController;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public class X11Controller implements CocoaInputController {

	static X11IMEOperator focusedOperator = null;

	Handle.DrawCallback c_draw = new Handle.DrawCallback() {
		public void invoke(int caret, int chg_first, int chg_length, short length, boolean iswstring,
				String rawstring, WString rawwstring, int primary, int secondary, int tertiary) {
			// PreeditDraw can be called synchronously inside XUnsetICFocus.
			// Never make another XIM call or log the user's composition here.
			X11IMEOperator target = focusedOperator;
			if (target == null) return;
			String text = iswstring && rawwstring != null ? rawwstring.toString() : rawstring;
			target.owner.setMarkedText(text == null ? "" : text, caret, tertiary - secondary, 0, 0);
		}
	};

	private static int[] cursorLocation(IMEReceiver receiver) {
		if (receiver == null) {
			return new int[] { 0, 0 };
		}
		Rect rect = receiver.getRect();
		if (rect == null) {
			return new int[] { 0, 0 };
		}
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

	Handle.DoneCallback c_done = new Handle.DoneCallback() {
		public void invoke() {

			// Fcitx5 can send PreeditDone immediately before the commit event.
			// Do not clear the marked text here; the commit callback owns that
			// replacement and clearing it would discard the committed text.
		}
	};

	private static void setupKeyboardEvent() {
		Minecraft mc = Minecraft.getInstance();
		GLFW.glfwSetCharModsCallback(window, (p_228000_1_, p_228000_3_, p_228000_4_) -> {
			Minecraft.getInstance().execute(() -> {
				if (X11Controller.focusedOperator != null) {

					X11Controller.focusedOperator.owner.insertText(String.valueOf(Character.toChars(p_228000_3_)), 0,
							0);

				} else {
					mc.keyboardHandler.charTyped(p_228000_1_, p_228000_3_, p_228000_4_);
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
		try {
			Field wrapper = gui.getClass().getField("wrapper");
			wrapper.setAccessible(true);
			if (wrapper.get(gui) instanceof IMEReceiver)
				return;
		} catch (Exception e) {
			/* relax */}
		if (X11Controller.focusedOperator != null) {
			X11Controller.focusedOperator.setFocused(false);
			X11Controller.focusedOperator = null;
		}
	}

}
