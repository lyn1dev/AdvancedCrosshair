package advancedcrosshair.mixin;

import advancedcrosshair.config.AdvancedCrosshairConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntries;
import net.minecraft.client.gui.hud.debug.DebugHudProfile;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The three-dimensional crosshair is a debug HUD entry. Both the world
 * renderer, which draws it, and the HUD, which skips the flat crosshair while
 * it is drawn, ask this profile whether the entry is visible, so answering yes
 * here swaps the crosshair everywhere at once.
 */
@Mixin(DebugHudProfile.class)
public class DebugHudProfileMixin {

    @Inject(method = "isEntryVisible(Lnet/minecraft/util/Identifier;)Z", at = @At("HEAD"), cancellable = true)
    private void advancedcrosshair$alwaysUseDebugCrosshair(Identifier entry, CallbackInfoReturnable<Boolean> cir) {
        if (!DebugHudEntries.THREE_DIMENSIONAL_CROSSHAIR.equals(entry)) {
            return;
        }
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        // Reduced debug info hides this entry in vanilla, so it stays hidden here too.
        if (config.modEnabled && config.alwaysUseDebugCrosshair
                && !MinecraftClient.getInstance().hasReducedDebugInfo()) {
            cir.setReturnValue(true);
        }
    }
}
