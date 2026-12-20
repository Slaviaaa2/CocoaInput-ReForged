package jp.axer.cocoainput.arch.darwin;

import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import java.util.UUID;
import jp.axer.cocoainput.CocoaInput;
import jp.axer.cocoainput.arch.darwin.CallbackFunction.Func_firstRectForCharacterRange;
import jp.axer.cocoainput.arch.darwin.CallbackFunction.Func_insertText;
import jp.axer.cocoainput.arch.darwin.CallbackFunction.Func_setMarkedText;
import jp.axer.cocoainput.plugin.IMEOperator;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.ModLogger;
import jp.axer.cocoainput.util.Rect;

public class DarwinIMEOperator implements IMEOperator {
    IMEReceiver owner;
    String uuid;
    Func_insertText insertText_p;
    Func_setMarkedText setMarkedText_p;
    Func_firstRectForCharacterRange firstRectForCharacterRange_p;
    private final Memory rectMemory = new Memory(Float.BYTES * 4);
    boolean isFocused = false;

    public DarwinIMEOperator(IMEReceiver field) {
        this.owner = field;
        uuid = UUID.randomUUID().toString();
        insertText_p = (str, position, length) -> {
            ModLogger.debug("Textfield " + uuid + " received inserted text.");
            if (str == null || str.isEmpty()) {
                owner.cancelComposition();
            } else {
                owner.insertText(str, position, length);
            }
        };
        setMarkedText_p = (str, position1, length1, position2, length2) -> {
            ModLogger.debug("MarkedText changed at " + uuid + ".");
            if (str == null || str.isEmpty()) {
                owner.cancelComposition();
            } else {
                owner.setMarkedText(str, position1, length1, position2, length2);
            }
        };
        firstRectForCharacterRange_p = () -> {
            ModLogger.debug("Called to determine where to draw.");
            Rect point = owner.getRect();
            float[] buff = point == null
                ? new float[]{0, 0, 0, 0}
                : new float[]{point.getX(), point.getY(), point.getWidth(), point.getHeight()};
            double factor = CocoaInput.getScreenScaledFactor();
            buff[0] *= factor;
            buff[1] *= factor;
            buff[2] *= factor;
            buff[3] *= factor;
            rectMemory.write(0, buff, 0, 4);
            return rectMemory;
        };
        ModLogger.log("IMEOperator addInstance: " + uuid);
        Handle.INSTANCE.addInstance(uuid, insertText_p, setMarkedText_p, firstRectForCharacterRange_p);
    }

    public void discardMarkedText() {
        owner.cancelComposition();
        Handle.INSTANCE.discardMarkedText(uuid);
    }

    public void removeInstance() {
        setFocused(false);
        Handle.INSTANCE.removeInstance(uuid);
    }

    public void setFocused(boolean yn) {
        if (yn != isFocused) {
            ModLogger.log("IMEOperator.setFocused: " + (yn ? "true" : "false"));
            if (yn) {
                if (DarwinController.focusedOperator != null && DarwinController.focusedOperator != this) {
                    DarwinController.focusedOperator.setFocused(false);
                }
                owner.beginInput();
                DarwinController.focusedOperator = this;
                Handle.INSTANCE.setIfReceiveEvent(uuid, 1);
            } else {
                if (DarwinController.focusedOperator == this) {
                    DarwinController.focusedOperator = null;
                }
                Handle.INSTANCE.setIfReceiveEvent(uuid, 0);
                owner.cancelComposition();
            }
            isFocused = yn;
        }
    }
}
