package advancedcrosshair.mixin;

import advancedcrosshair.config.AdvancedCrosshairConfig;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Hud.class)
public class InGameHudMixin {

    /** Sentinel meaning "draw exactly what vanilla would have drawn". */
    @Unique private static final int NO_TINT = 0;
    /** Sprite the vanilla HUD uses for the crosshair; packs restyle it but cannot rename it. */
    @Unique private static final String CROSSHAIR_SPRITE_PATH = "hud/crosshair";
    @Unique private static final String ATTACK_INDICATOR_PREFIX = "hud/crosshair_attack_indicator";
    @Unique private static final int WHITE = 0xFFFFFFFF;

    /**
     * How far down the attack indicator has to move to clear a scaled-up
     * crosshair. Set while drawing the crosshair, which vanilla always does
     * first, and consumed by the indicator draws later in the same method.
     */
    @Unique private int advancedcrosshair$indicatorOffset;

    @Shadow private Minecraft minecraft;

    /** Skips the whole crosshair pass, attack indicator included, behind a container screen. */
    @Inject(
        method = "extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void advancedcrosshair$hideInContainers(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker,
                                                    CallbackInfo ci) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (config.modEnabled && config.hideInContainers
                && minecraft.gui.screen() instanceof AbstractContainerScreen<?>) {
            ci.cancel();
        }
    }

    /** Vanilla returns early unless the camera is first person. */
    @Redirect(
        method = "extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"
        )
    )
    private boolean advancedcrosshair$isFirstPerson(CameraType cameraType) {
        if (cameraType.isFirstPerson()) {
            return true;
        }
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        return config.modEnabled && config.showInThirdPerson;
    }

    /** In spectator mode vanilla only draws the crosshair over things you can open or use. */
    @Inject(
        method = "canRenderCrosshairForSpectator(Lnet/minecraft/world/phys/HitResult;)Z",
        at = @At("HEAD"),
        cancellable = true
    )
    private void advancedcrosshair$alwaysShowInSpectator(HitResult hitResult, CallbackInfoReturnable<Boolean> cir) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (config.modEnabled && config.alwaysShowInSpectator) {
            cir.setReturnValue(true);
        }
    }

    /**
     * Vanilla draws the crosshair with the sprite it resolved from the GUI atlas,
     * which is whatever the active resource pack provides. Instead of cancelling
     * the method and drawing our own shape, we intercept that draw and re-issue it
     * scaled and tinted, so the pack's own artwork is what changes.
     *
     * <p>The same overload also draws the attack indicator, so we switch on the
     * sprite rather than on call order: the crosshair is scaled and tinted, the
     * indicator is only shifted down to stay clear of it, and anything else is
     * forwarded untouched.
     */
    @Redirect(
        method = "extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"
        )
    )
    private void advancedcrosshair$drawSprite(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
                                              Identifier sprite, int x, int y, int width, int height) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (!config.modEnabled) {
            advancedcrosshair$indicatorOffset = 0;
            graphics.blitSprite(pipeline, sprite, x, y, width, height);
            return;
        }

        String path = sprite.getPath();

        if (CROSSHAIR_SPRITE_PATH.equals(path)) {
            float opacity = config.hideCrosshair ? 0.0F : config.crosshairOpacity;
            if (opacity <= 0.0F) {
                // Nothing drawn, so there is nothing for the attack indicator to clear.
                advancedcrosshair$indicatorOffset = 0;
                return;
            }
            int scaledWidth = Math.max(1, Math.round(width * config.crosshairScale));
            int scaledHeight = Math.max(1, Math.round(height * config.crosshairScale));
            // Half the growth is how much further the crosshair now reaches below centre.
            advancedcrosshair$indicatorOffset = (scaledHeight - height) / 2;

            int drawX = x + width / 2 - scaledWidth / 2;
            int drawY = y + height / 2 - scaledHeight / 2;

            int tint = advancedcrosshair$tint(config);
            if (tint == NO_TINT && !config.blendWithBackground) {
                // Giving the idle crosshair a colour sends it down the tinted path,
                // which skips vanilla's invert-against-the-backdrop blend.
                tint = config.idleColor;
            }
            if (tint == NO_TINT) {
                graphics.blitSprite(pipeline, sprite, drawX, drawY, scaledWidth, scaledHeight,
                        advancedcrosshair$grey(opacity));
            } else {
                // The vanilla crosshair pipeline blends by inverting against the
                // backdrop, which would swallow the tint, so draw the same sprite
                // through the plain GUI pipeline instead.
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, drawX, drawY, scaledWidth, scaledHeight,
                        advancedcrosshair$fade(tint, opacity));
            }
            return;
        }

        if (path.startsWith(ATTACK_INDICATOR_PREFIX)) {
            if (config.indicatorOpacity > 0.0F) {
                graphics.blitSprite(advancedcrosshair$indicatorPipeline(config, pipeline), sprite,
                        x, y + advancedcrosshair$indicatorOffset, width, height,
                        advancedcrosshair$indicatorColor(config));
            }
            return;
        }

        graphics.blitSprite(pipeline, sprite, x, y, width, height);
    }

    /** The attack indicator's progress bar uses the sub-rectangle overload. */
    @Redirect(
        method = "extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V"
        )
    )
    private void advancedcrosshair$drawSpriteRegion(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
                                                    Identifier sprite, int textureWidth, int textureHeight,
                                                    int u, int v, int x, int y, int width, int height) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (!config.modEnabled || !sprite.getPath().startsWith(ATTACK_INDICATOR_PREFIX)) {
            graphics.blitSprite(pipeline, sprite, textureWidth, textureHeight, u, v, x, y, width, height);
            return;
        }
        if (config.indicatorOpacity > 0.0F) {
            graphics.blitSprite(advancedcrosshair$indicatorPipeline(config, pipeline), sprite,
                    textureWidth, textureHeight, u, v, x, y + advancedcrosshair$indicatorOffset, width, height,
                    advancedcrosshair$indicatorColor(config));
        }
    }

    /** Vanilla's inverting pipeline, or the plain one when the indicator should not blend. */
    @Unique
    private static RenderPipeline advancedcrosshair$indicatorPipeline(AdvancedCrosshairConfig config,
                                                                      RenderPipeline vanilla) {
        return config.indicatorBlendWithBackground ? vanilla : RenderPipelines.GUI_TEXTURED;
    }

    @Unique
    private static int advancedcrosshair$indicatorColor(AdvancedCrosshairConfig config) {
        return config.indicatorBlendWithBackground
                ? advancedcrosshair$grey(config.indicatorOpacity)
                : advancedcrosshair$fade(WHITE, config.indicatorOpacity);
    }

    /**
     * Opacity for a sprite drawn through the inverting pipeline, which ignores
     * alpha. A grey vertex colour inverts the backdrop only part of the way,
     * which reads as a fainter crosshair. Full opacity is plain white, the
     * colour vanilla's own draw uses.
     */
    @Unique
    private static int advancedcrosshair$grey(float opacity) {
        int level = Math.round(Math.max(0.0F, Math.min(1.0F, opacity)) * 255.0F);
        return 0xFF000000 | level << 16 | level << 8 | level;
    }

    /** Scales a colour's own alpha by the opacity, for sprites drawn without blending. */
    @Unique
    private static int advancedcrosshair$fade(int argb, float opacity) {
        int alpha = Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, opacity)));
        return alpha << 24 | argb & 0x00FFFFFF;
    }

    /**
     * Vanilla skips the flat crosshair entirely while the F3 debug screen draws
     * its three-dimensional one. Reporting that entry as disabled puts the normal
     * crosshair back, which is what the option asks for.
     */
    @Redirect(
        method = "extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/Identifier;)Z"
        )
    )
    private boolean advancedcrosshair$debugCrosshairEnabled(DebugScreenEntryList entries, Identifier entry) {
        boolean enabled = entries.isCurrentlyEnabled(entry);
        if (!enabled) {
            return false;
        }
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        return !(config.modEnabled && config.showWithDebugHud);
    }

    @Unique
    private int advancedcrosshair$tint(AdvancedCrosshairConfig config) {
        if (minecraft == null || minecraft.player == null || minecraft.level == null) {
            return NO_TINT;
        }
        if (!advancedcrosshair$isLookingAtValidTarget()) {
            return NO_TINT;
        }

        // A crit-capable moment still counts as a normal hit, so when the crit
        // colour is switched off we fall through to the normal one rather than
        // showing nothing.
        if (config.criticalHitEnabled && advancedcrosshair$isReadyForCriticalHit()) {
            return config.criticalHitColor;
        }
        return config.normalHitEnabled ? config.normalHitColor : NO_TINT;
    }

    @Unique
    private boolean advancedcrosshair$isReadyForCriticalHit() {
        // Velocity provides instant client-side feedback for falling state.
        boolean isFalling = minecraft.player.getDeltaMovement().y < 0.0D
                         && !minecraft.player.onGround()
                         && !minecraft.player.onClimbable()
                         && !minecraft.player.isInWater(); // More reliable than isSwimming().

        if (!isFalling) return false;

        // Check for conditions that prevent critical hits.
        if (minecraft.player.hasEffect(MobEffects.BLINDNESS)) return false;
        if (minecraft.player.isPassenger()) return false;
        if (minecraft.player.isSprinting()) return false;

        return true;
    }

    @Unique
    private boolean advancedcrosshair$isLookingAtValidTarget() {
        if (minecraft.hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity livingTarget) {
            return livingTarget.isAlive();
        } else if (minecraft.crosshairPickEntity instanceof LivingEntity livingTarget) {
            return livingTarget.isAlive();
        }

        return false;
    }
}
