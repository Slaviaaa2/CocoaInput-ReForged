package jp.axer.cocoainput.arch.x11;

import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;

public class X11IMEOperator implements IMEOperator {
	public IMEReceiver owner;
	private boolean focus=false;
	public X11IMEOperator(IMEReceiver op) {
		this.owner=op;
	}

	@Override
	public void discardMarkedText() {
		if (focus) {
			owner.insertText("", 0, 0);
		}
	}

	@Override
	public void removeInstance() {
		setFocused(false);
	}

	@Override
	public void setFocused(boolean arg0) {
		if(arg0==focus) {
			return ;
		}
		focus=arg0;
		if(arg0) {
			if (X11Controller.focusedOperator != null && X11Controller.focusedOperator != this) {
				X11Controller.focusedOperator.setFocused(false);
			}
			owner.beginInput();
			X11Controller.focusedOperator=this;
			X11Controller.updateCursorLocation(owner);
			Handle.INSTANCE.set_focus(1);
		}
		else {
			if(X11Controller.focusedOperator==this) {
				X11Controller.focusedOperator = null;
				Handle.INSTANCE.set_focus(0);
				owner.cancelComposition();
			}
		}

	}

}
