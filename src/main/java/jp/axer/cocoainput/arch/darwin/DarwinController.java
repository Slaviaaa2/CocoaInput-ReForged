package jp.axer.cocoainput.arch.darwin;

import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.plugin.CocoaInputController;
import jp.axer.cocoainput.plugin.CocoaInputScreen;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.ModLogger;
import net.minecraft.client.gui.screens.Screen;

public class DarwinController implements CocoaInputController {
    static volatile DarwinIMEOperator focusedOperator = null;

    public DarwinController() throws Exception {
        CocoaInput.copyLibrary("libcocoainput.dylib", "darwin/libcocoainput.dylib");
        Handle.INSTANCE.initialize(CallbackFunction.Func_log, CallbackFunction.Func_error, CallbackFunction.Func_debug);
        ModLogger.log("DarwinController has been initialized.");
    }

    @Override
    public IMEOperator generateIMEOperator(IMEReceiver ime) {
        return new DarwinIMEOperator(ime);
    }

    @Override
    public void screenOpenNotify(Screen gui) {
        if (gui instanceof CocoaInputScreen screen && screen.cocoainput$getReceiver() != null) {
            return;
        }
        // Do not call refreshInstance(): it drops persistent widgets (e.g. EMI search) from the native map.
        DarwinIMEOperator current = focusedOperator;
        if (current != null) {
            current.setFocused(false);
        }
    }
}
