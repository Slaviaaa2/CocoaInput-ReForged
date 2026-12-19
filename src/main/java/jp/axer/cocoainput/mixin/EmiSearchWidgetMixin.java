package jp.axer.cocoainput.mixin;

import jp.axer.cocoainput.plugin.EmiInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.emi.emi.screen.widget.EmiSearchWidget", remap = false)
public abstract class EmiSearchWidgetMixin implements EmiInput {
    @Unique private boolean cocoainput$composing;

    @Override
    public void cocoainput$setComposing(boolean composing) {
        cocoainput$composing = composing;
    }

    // EMI normally blurs on Enter, potentially before the IME delivers its commit.
    @Inject(method = "keyPressed(III)Z", at = @At("HEAD"), cancellable = true)
    private void cocoainput$keepFocus(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (cocoainput$composing && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            cir.setReturnValue(true);
        }
    }
}
