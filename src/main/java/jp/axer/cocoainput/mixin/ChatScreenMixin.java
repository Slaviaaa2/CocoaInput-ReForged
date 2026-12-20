package jp.axer.cocoainput.mixin;

import jp.axer.cocoainput.plugin.EditBoxAccess;
import jp.axer.cocoainput.util.TextSanitizer;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Shadow protected EditBox input;

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void cocoainput$guardCompositionKeys(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (input instanceof EditBoxAccess access && access.cocoainput$isComposing()) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                access.cocoainput$cancelComposition();
                cir.setReturnValue(true);
            } else if (keyCode == GLFW.GLFW_KEY_ENTER
                || keyCode == GLFW.GLFW_KEY_KP_ENTER
                || keyCode == GLFW.GLFW_KEY_TAB
                || keyCode == GLFW.GLFW_KEY_UP
                || keyCode == GLFW.GLFW_KEY_DOWN) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "normalizeChatMessage", at = @At("RETURN"), cancellable = true)
    private void cocoainput$sanitizeOutgoingChat(String message, CallbackInfoReturnable<String> cir) {
        String normalized = cir.getReturnValue();
        String safe = TextSanitizer.sanitizeChat(normalized);
        if (!safe.equals(normalized)) {
            cir.setReturnValue(safe);
        }
    }
}
