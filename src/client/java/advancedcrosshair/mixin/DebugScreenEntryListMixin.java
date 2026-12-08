package advancedcrosshair.mixin;

import advancedcrosshair.config.AdvancedCrosshairConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The three-dimensional crosshair is a debug screen entry. Both the world
 * renderer, which draws it, and the HUD, which skips the flat crosshair while
 * it is drawn, ask this list whether the entry is on, so answering yes here
 * swaps the crosshair everywhere at once.
 */
@Mixin(DebugScreenEntryList.class)
public class DebugScreenEntryListMixin {

    @Inject(method = "isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z", at = @At("HEAD"), cancellable = true)
    private void advancedcrosshair$alwaysUseDebugCrosshair(Identifier entry, CallbackInfoReturnable<Boolean> cir) {
        if (!DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR.equals(entry)) {
            return;
        }
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        // Reduced debug info hides this entry in vanilla, so it stays hidden here too.
        if (config.modEnabled && config.alwaysUseDebugCrosshair
                && !Minecraft.getInstance().showOnlyReducedInfo()) {
            cir.setReturnValue(true);
        }
    }
}
