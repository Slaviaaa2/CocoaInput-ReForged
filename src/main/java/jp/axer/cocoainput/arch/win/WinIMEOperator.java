package jp.axer.cocoainput.arch.win;

import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;

public class WinIMEOperator implements IMEOperator {
	public IMEReceiver owner;
	private boolean focus = false;

	public WinIMEOperator(IMEReceiver op) {
		this.owner = op;
	}

	@Override
	public void discardMarkedText() {
		if (focus) {
			owner.cancelComposition();
		}
	}

	@Override
	public void removeInstance() {
		setFocused(false);
	}

	@Override
	public void setFocused(boolean arg0) {
		if (arg0 == focus) return;
		focus = arg0;
		Logger.debug("setFocusedCalled " + arg0);
		if (arg0) {
			if (WinController.focusedOperator != null && WinController.focusedOperator != this) {
				WinController.focusedOperator.setFocused(false);
			}
			owner.beginInput();
			WinController.focusedOperator = this;
			Handle.INSTANCE.set_focus(1);
		} else if (WinController.focusedOperator == this) {
			WinController.focusedOperator = null;
			Handle.INSTANCE.set_focus(0);
			owner.cancelComposition();
		}
	}
}
