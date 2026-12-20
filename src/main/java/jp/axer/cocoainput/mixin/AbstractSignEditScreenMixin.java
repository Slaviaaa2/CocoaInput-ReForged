package jp.axer.cocoainput.mixin;

import jp.axer.cocoainput.plugin.CocoaInputScreen;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.util.TextSanitizer;
import jp.axer.cocoainput.wrapper.AbstractSignEditScreenWrapper;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import org.lwjgl.glfw.GLFW;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSignEditScreen.class)
public class AbstractSignEditScreenMixin implements CocoaInputScreen {
	@Shadow @Final private String[] messages;
	@Unique AbstractSignEditScreenWrapper wrapper;

	@Inject(method = "init", at = @At("RETURN"))
	private void init(CallbackInfo ci) {
		if (wrapper != null) {
			wrapper.close();
		}
		wrapper = new AbstractSignEditScreenWrapper((AbstractSignEditScreen)(Object)this);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void cocoainput$guardLineSwitch(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (wrapper != null && wrapper.isComposing()) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				wrapper.cancelComposition();
				cir.setReturnValue(true);
			} else if (keyCode == GLFW.GLFW_KEY_ENTER
				|| keyCode == GLFW.GLFW_KEY_KP_ENTER
				|| keyCode == GLFW.GLFW_KEY_UP
				|| keyCode == GLFW.GLFW_KEY_DOWN) {
				cir.setReturnValue(true);
			}
		}
	}

	@Inject(method = "keyPressed", at = @At("RETURN"))
	private void cocoainput$afterLineSwitch(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (wrapper != null && (keyCode == GLFW.GLFW_KEY_ENTER
			|| keyCode == GLFW.GLFW_KEY_KP_ENTER
			|| keyCode == GLFW.GLFW_KEY_UP
			|| keyCode == GLFW.GLFW_KEY_DOWN)) {
			wrapper.onLineChanged();
		}
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void cocoainput$onRemoved(CallbackInfo ci) {
		cocoainput$onClose();
		for (int i = 0; i < messages.length; i++) {
			messages[i] = TextSanitizer.sanitize(messages[i], false);
		}
	}

	@Redirect(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractSignEditScreen;frame:I", opcode = Opcodes.PUTFIELD))
	private void injectCurosr(AbstractSignEditScreen esc, int n) {
		if (wrapper == null) wrapper = new AbstractSignEditScreenWrapper((AbstractSignEditScreen)(Object)this);
		esc.frame = wrapper.renewCursorCounter();
	}

	@Override
	public IMEReceiver cocoainput$getReceiver() {
		return wrapper;
	}

	@Override
	public void cocoainput$onClose() {
		if (wrapper != null) {
			wrapper.close();
		}
	}
}
