package jp.axer.cocoainput.arch.dummy;

import jp.axer.cocoainput.plugin.CocoaInputController;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import net.minecraft.client.gui.screens.Screen;

public class DummyController implements CocoaInputController{

    @Override
    public IMEOperator generateIMEOperator(IMEReceiver ime) {
        return new DummyIMEOperator();
    }

	@Override
	public void screenOpenNotify(Screen sc) {

	}
}
