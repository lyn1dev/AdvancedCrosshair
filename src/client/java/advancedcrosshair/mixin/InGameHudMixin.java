package advancedcrosshair.mixin;

import java.util.function.Function;

import advancedcrosshair.config.AdvancedCrosshairConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InGameHud.class)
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

    @Shadow private MinecraftClient client;

    /** Skips the whole crosshair pass, attack indicator included, behind a container screen. */
    @Inject(
        method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
        at = @At("HEAD"),
        cancellable = true
    )
    private void advancedcrosshair$hideInContainers(DrawContext context, RenderTickCounter tickCounter,
                                                    CallbackInfo ci) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (config.modEnabled && config.hideInContainers && client.currentScreen instanceof HandledScreen<?>) {
            ci.cancel();
        }
    }

    /** Vanilla returns early unless the camera is first person. */
    @Redirect(
        method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/option/Perspective;isFirstPerson()Z"
        )
    )
    private boolean advancedcrosshair$isFirstPerson(Perspective perspective) {
        if (perspective.isFirstPerson()) {
            return true;
        }
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        return config.modEnabled && config.showInThirdPerson;
    }

    /** In spectator mode vanilla only draws the crosshair over things you can open or use. */
    @Inject(
        method = "shouldRenderSpectatorCrosshair(Lnet/minecraft/util/hit/HitResult;)Z",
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
     *
     * <p>1.21.4 and 1.21.5 still pass a {@code Function<Identifier, RenderLayer>}
     * here; 1.21.6 replaced it with a RenderPipeline, which is why that band needs
     * its own jar.
     */
    @Redirect(
        method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V"
        )
    )
    private void advancedcrosshair$drawSprite(DrawContext context, Function<Identifier, RenderLayer> layers,
                                              Identifier sprite, int x, int y, int width, int height) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (!config.modEnabled) {
            advancedcrosshair$indicatorOffset = 0;
            context.drawGuiTexture(layers, sprite, x, y, width, height);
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
                context.drawGuiTexture(layers, sprite, drawX, drawY, scaledWidth, scaledHeight,
                        advancedcrosshair$grey(opacity));
            } else {
                // The vanilla crosshair layer blends by inverting against the
                // backdrop, which would swallow the tint, so draw the same sprite
                // through the plain GUI layer instead.
                context.drawGuiTexture(RenderLayer::getGuiTextured, sprite, drawX, drawY, scaledWidth, scaledHeight,
                        advancedcrosshair$fade(tint, opacity));
            }
            return;
        }

        if (path.startsWith(ATTACK_INDICATOR_PREFIX)) {
            if (config.indicatorOpacity > 0.0F) {
                context.drawGuiTexture(advancedcrosshair$indicatorLayers(config, layers), sprite,
                        x, y + advancedcrosshair$indicatorOffset, width, height,
                        advancedcrosshair$indicatorColor(config));
            }
            return;
        }

        context.drawGuiTexture(layers, sprite, x, y, width, height);
    }

    /** The attack indicator's progress bar uses the sub-rectangle overload. */
    @Redirect(
        method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIIIIIII)V"
        )
    )
    private void advancedcrosshair$drawSpriteRegion(DrawContext context, Function<Identifier, RenderLayer> layers,
                                                    Identifier sprite, int textureWidth, int textureHeight,
                                                    int u, int v, int x, int y, int width, int height) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        if (!config.modEnabled || !sprite.getPath().startsWith(ATTACK_INDICATOR_PREFIX)) {
            context.drawGuiTexture(layers, sprite, textureWidth, textureHeight, u, v, x, y, width, height);
            return;
        }
        int drawY = y + advancedcrosshair$indicatorOffset;
        if (config.indicatorBlendWithBackground && config.indicatorOpacity >= 1.0F) {
            context.drawGuiTexture(layers, sprite, textureWidth, textureHeight, u, v, x, drawY, width, height);
            return;
        }
        if (config.indicatorOpacity <= 0.0F) {
            return;
        }
        // These versions have no coloured overload for a sprite region, so draw
        // the whole sprite in colour and clip it to the region instead.
        context.enableScissor(x, drawY, x + width, drawY + height);
        context.drawGuiTexture(advancedcrosshair$indicatorLayers(config, layers), sprite,
                x - u, drawY - v, textureWidth, textureHeight, advancedcrosshair$indicatorColor(config));
        context.disableScissor();
    }

    /** Vanilla's inverting layer, or the plain one when the indicator should not blend. */
    @Unique
    private static Function<Identifier, RenderLayer> advancedcrosshair$indicatorLayers(
            AdvancedCrosshairConfig config, Function<Identifier, RenderLayer> vanilla) {
        return config.indicatorBlendWithBackground ? vanilla : RenderLayer::getGuiTextured;
    }

    @Unique
    private static int advancedcrosshair$indicatorColor(AdvancedCrosshairConfig config) {
        return config.indicatorBlendWithBackground
                ? advancedcrosshair$grey(config.indicatorOpacity)
                : advancedcrosshair$fade(WHITE, config.indicatorOpacity);
    }

    /**
     * Opacity for a sprite drawn through the inverting layer, which ignores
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
     * Vanilla skips the flat crosshair while the F3 debug screen draws its
     * three-dimensional one. Reporting the debug screen as hidden puts the normal
     * crosshair back, which is what the option asks for.
     *
     * <p>On these versions the check is still inlined in renderCrosshair; 1.21.6
     * moved it into a helper method.
     */
    @Redirect(
        method = "renderCrosshair(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/hud/DebugHud;shouldShowDebugHud()Z"
        )
    )
    private boolean advancedcrosshair$debugCrosshairVisible(DebugHud debugHud) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();
        boolean visible = debugHud.shouldShowDebugHud();
        if (!visible && config.modEnabled && config.alwaysUseDebugCrosshair) {
            // Draw the debug crosshair with F3 closed too. Vanilla's reduced
            // debug info check comes right after this call and still applies.
            // It only ever drew it in first person, so third person keeps the
            // normal one.
            visible = client.options.getPerspective().isFirstPerson();
        }
        if (!visible) {
            return false;
        }
        return !(config.modEnabled && config.showWithDebugHud);
    }

    @Unique
    private int advancedcrosshair$tint(AdvancedCrosshairConfig config) {
        if (client == null || client.player == null || client.world == null) {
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
        boolean isFalling = client.player.getVelocity().y < 0.0D
                         && !client.player.isOnGround()
                         && !client.player.isClimbing()
                         && !client.player.isTouchingWater(); // More reliable than isSwimming().

        if (!isFalling) return false;

        // Check for conditions that prevent critical hits.
        if (client.player.hasStatusEffect(StatusEffects.BLINDNESS)) return false;
        if (client.player.hasVehicle()) return false;
        if (client.player.isSprinting()) return false;

        return true;
    }

    @Unique
    private boolean advancedcrosshair$isLookingAtValidTarget() {
        if (client.crosshairTarget instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity livingTarget) {
            return livingTarget.isAlive();
        } else if (client.targetedEntity instanceof LivingEntity livingTarget) {
            return livingTarget.isAlive();
        }

        return false;
    }
}
