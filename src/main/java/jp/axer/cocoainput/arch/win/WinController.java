package jp.axer.cocoainput.arch.win;

import com.sun.jna.Pointer;
import com.sun.jna.WString;
import java.io.IOException;
import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.arch.win.Handle.DoneCallback;
import jp.axer.cocoainput.arch.win.Handle.PreeditCallback;
import jp.axer.cocoainput.arch.win.Handle.RectCallback;
import jp.axer.cocoainput.plugin.CocoaInputController;
import jp.axer.cocoainput.plugin.CocoaInputScreen;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public class WinController implements CocoaInputController {
	static volatile WinIMEOperator focusedOperator = null;

	PreeditCallback pc = new PreeditCallback() {
		@Override
		public void invoke(WString str, int cursor, int length) {
			final WinIMEOperator target = focusedOperator;
			if (target == null) return;
			// Copy out of native buffer before returning from WndProc callback.
			final String text = str == null ? "" : str.toString();
			Logger.debug("marked " + text + " " + cursor + " " + length);
			Minecraft.getInstance().execute(() -> {
				if (focusedOperator != target) return;
				if (text.isEmpty()) {
					target.owner.cancelComposition();
				} else {
					target.owner.setMarkedText(text, cursor, length, 0, 0);
				}
			});
		}
	};

	DoneCallback dc = new DoneCallback() {
		@Override
		public void invoke(WString str) {
			final WinIMEOperator target = focusedOperator;
			if (target == null) return;
			final String text = str == null ? "" : str.toString();
			Logger.debug("done (" + text + ")");
			Minecraft.getInstance().execute(() -> {
				if (focusedOperator != target) return;
				if (text.isEmpty()) {
					target.owner.cancelComposition();
				} else {
					target.owner.insertText(text, 0, 0);
				}
			});
		}
	};

	RectCallback rc = new RectCallback() {
		@Override
		public int invoke(Pointer ret) {
			WinIMEOperator target = focusedOperator;
			if (target == null) return 1;
			Logger.debug("Rect callback");
			Rect point = target.owner.getRect();
			float[] buff = point == null
				? new float[] { 0, 0, 0, 0 }
				: new float[] { point.getX(), point.getY(), point.getWidth(), point.getHeight() };
			double factor = CocoaInput.getScreenScaledFactor();
			buff[0] *= factor;
			buff[1] *= factor;
			buff[2] *= factor;
			buff[3] *= factor;
			ret.write(0, buff, 0, 4);
			return 0;
		}
	};

	public WinController() {
		Logger.log("This is Windows Controller");
		try {
			CocoaInput.copyLibrary("libwincocoainput.dll", "win/libwincocoainput.dll");
		} catch (IOException e) {
			e.printStackTrace();
		}
		Handle.INSTANCE.initialize(
			org.lwjgl.glfw.GLFWNativeWin32.glfwGetWin32Window(Minecraft.getInstance().getWindow().getWindow()),
			pc, dc, rc, Logger.clangLog, Logger.clangError, Logger.clangDebug
		);
	}

	@Override
	public IMEOperator generateIMEOperator(IMEReceiver arg0) {
		return new WinIMEOperator(arg0);
	}

	@Override
	public void screenOpenNotify(Screen gui) {
		if (gui instanceof CocoaInputScreen screen && screen.cocoainput$getReceiver() != null) {
			return;
		}
		WinIMEOperator current = WinController.focusedOperator;
		if (current != null) {
			current.setFocused(false);
		}
	}
}
