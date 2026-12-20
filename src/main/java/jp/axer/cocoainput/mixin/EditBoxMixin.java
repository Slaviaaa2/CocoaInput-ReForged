package jp.axer.cocoainput.mixin;

import java.util.function.BiFunction;
import jp.axer.cocoainput.plugin.EditBoxAccess;
import jp.axer.cocoainput.wrapper.EditBoxWrapper;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public class EditBoxMixin implements EditBoxAccess {
	@Shadow private boolean canLoseFocus;
	@Unique EditBoxWrapper wrapper;

	@Inject(method = "<init>(Lnet/minecraft/client/gui/Font;IIIILnet/minecraft/client/gui/components/EditBox;Lnet/minecraft/network/chat/Component;)V", at = @At("RETURN"))
	private void init(CallbackInfo ci) {
		wrapper = new EditBoxWrapper((EditBox)(Object)this);
	}

	@Inject(method = "setFocused", at = @At("HEAD"))
	private void setFocused(boolean b, CallbackInfo ci) {
		if (wrapper == null) return;
		if (!b && !this.canLoseFocus) return;
		wrapper.setFocused(b);
	}

	@Inject(method = "setCanLoseFocus", at = @At("HEAD"))
	private void setCanLoseFocus(boolean b, CallbackInfo ci) {
		if (wrapper != null) wrapper.setCanLoseFocus(b);
	}

	@Inject(method = "onClick", at = @At("HEAD"))
	private void cocoainput$onClick(double mouseX, double mouseY, CallbackInfo ci) {
		if (wrapper != null && wrapper.isComposing()) wrapper.cancelComposition();
	}

	@Inject(method = "setValue", at = @At("HEAD"))
	private void cocoainput$onSetValue(String value, CallbackInfo ci) {
		if (wrapper != null && wrapper.isComposing() && !wrapper.isInternalUpdate()) {
			wrapper.cancelComposition();
		}
	}

	@Redirect(
		method = "renderWidget",
		at = @At(value = "INVOKE", target = "Ljava/util/function/BiFunction;apply(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
	)
	@SuppressWarnings("unchecked")
	private Object cocoainput$decoratePreedit(BiFunction<String, Integer, FormattedCharSequence> formatter, Object text, Object offset) {
		FormattedCharSequence base = formatter.apply((String) text, (Integer) offset);
		return wrapper == null ? base : wrapper.decorate(base, (Integer) offset);
	}

	@Override
	public boolean cocoainput$isComposing() {
		return wrapper != null && wrapper.isComposing();
	}

	@Override
	public void cocoainput$cancelComposition() {
		if (wrapper != null) wrapper.cancelComposition();
	}
}
