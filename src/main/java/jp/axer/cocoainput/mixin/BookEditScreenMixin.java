package jp.axer.cocoainput.mixin;

import jp.axer.cocoainput.plugin.CocoaInputScreen;
import jp.axer.cocoainput.plugin.IMEReceiver;
import jp.axer.cocoainput.wrapper.BookEditScreenWrapper;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import org.lwjgl.glfw.GLFW;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BookEditScreen.class)
public class BookEditScreenMixin implements CocoaInputScreen {
	@Unique BookEditScreenWrapper wrapper;

	@Inject(method = "init*", at = @At("RETURN"))
	private void init(CallbackInfo ci) {
		if (wrapper != null) {
			wrapper.close();
		}
		wrapper = new BookEditScreenWrapper((BookEditScreen)(Object)this);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void cocoainput$guardSigningKeys(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		if (wrapper != null && wrapper.isComposing()) {
			if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
				wrapper.cancelComposition();
				cir.setReturnValue(true);
			} else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
				cir.setReturnValue(true);
			}
		}
	}

	@Inject(method = "pageForward", at = @At("HEAD"))
	private void cocoainput$beforePageForward(CallbackInfo ci) {
		if (wrapper != null) wrapper.cancelComposition();
	}

	@Inject(method = "pageBack", at = @At("HEAD"))
	private void cocoainput$beforePageBack(CallbackInfo ci) {
		if (wrapper != null) wrapper.cancelComposition();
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

	@Inject(method = "tick", at = @At("HEAD"))
	private void cocoainput$ensureWrapper(CallbackInfo ci) {
		if (wrapper == null) wrapper = new BookEditScreenWrapper((BookEditScreen)(Object)this);
	}

	@Redirect(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/inventory/BookEditScreen;frameTick:I", opcode = Opcodes.PUTFIELD))
	private void injectCursor(BookEditScreen esc, int n) {
		if (wrapper == null) wrapper = new BookEditScreenWrapper((BookEditScreen)(Object)this);
		esc.frameTick = wrapper.renewCursorCounter();
	}
}
