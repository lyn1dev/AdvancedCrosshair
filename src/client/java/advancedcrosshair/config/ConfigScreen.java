package advancedcrosshair.config;

import java.awt.Color;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.BooleanControllerBuilder;
import dev.isxander.yacl3.api.controller.ColorControllerBuilder;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Settings screen, built with YetAnotherConfigLib and reached through Mod Menu.
 *
 * <p>YACL supplies the graphical colour picker — hue wheel, saturation and
 * lightness gradient, and an alpha slider — that the two colour options open,
 * so colours can be dialled in visually instead of typed as hex.
 */
public final class ConfigScreen {

    private ConfigScreen() {
    }

    public static Screen create(Screen parent) {
        AdvancedCrosshairConfig config = AdvancedCrosshairConfig.get();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.literal("Advanced Crosshair"))
                .category(ConfigCategory.createBuilder()
                        .name(Component.literal("Crosshair"))

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("General"))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Enable Advanced Crosshair"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Master switch. When off the HUD is left exactly as vanilla draws it.")))
                                        .binding(true,
                                                () -> config.modEnabled,
                                                value -> config.modEnabled = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Visibility"))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Hide crosshair"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Never draws the crosshair. The attack indicator still shows; set its "
                                                        + "opacity to 0% or turn it off in vanilla's settings to hide it too.")))
                                        .binding(false,
                                                () -> config.hideCrosshair,
                                                value -> config.hideCrosshair = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Hide in containers"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Hides the crosshair while an inventory, chest or other container is open. "
                                                        + "Handy for containers with see-through backgrounds.")))
                                        .binding(false,
                                                () -> config.hideInContainers,
                                                value -> config.hideInContainers = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Show in third person"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Vanilla hides the crosshair in third person. On, it stays in the middle "
                                                        + "of the screen.")))
                                        .binding(false,
                                                () -> config.showInThirdPerson,
                                                value -> config.showInThirdPerson = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Always show in spectator"))
                                        .description(OptionDescription.of(Component.literal(
                                                "In spectator mode vanilla only shows the crosshair while you are aimed "
                                                        + "at something you can use. On, it always shows.")))
                                        .binding(false,
                                                () -> config.alwaysShowInSpectator,
                                                value -> config.alwaysShowInSpectator = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Idle crosshair"))
                                .description(OptionDescription.of(Component.literal(
                                        "Shown when you are not aimed at anything you could hit.")))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Blend with background"))
                                        .description(OptionDescription.of(Component.literal(
                                                "On, the crosshair inverts whatever is behind it, like vanilla, so it "
                                                        + "shifts through shades of grey. Off, it is drawn solid in the idle colour.")))
                                        .binding(true,
                                                () -> config.blendWithBackground,
                                                value -> config.blendWithBackground = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Color>createBuilder()
                                        .name(Component.literal("Idle colour"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Used when blending is off. White keeps a resource pack's crosshair in its own colours.")))
                                        .binding(new Color(AdvancedCrosshairConfig.DEFAULT_IDLE_COLOR, true),
                                                () -> new Color(config.idleColor, true),
                                                value -> config.idleColor = value.getRGB())
                                        .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(true))
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Normal hit"))
                                .description(OptionDescription.of(Component.literal(
                                        "Shown whenever you are aimed at a living entity you could hit.")))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Colour normal hits"))
                                        .binding(true,
                                                () -> config.normalHitEnabled,
                                                value -> config.normalHitEnabled = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Color>createBuilder()
                                        .name(Component.literal("Normal hit colour"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Opens a colour picker. Alpha is respected, so lower it for a subtler tint.")))
                                        .binding(new Color(AdvancedCrosshairConfig.DEFAULT_NORMAL_HIT_COLOR, true),
                                                () -> new Color(config.normalHitColor, true),
                                                value -> config.normalHitColor = value.getRGB())
                                        .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(true))
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Critical hit"))
                                .description(OptionDescription.of(Component.literal(
                                        "Shown when the hit would land as a critical. Turning this off falls back to "
                                                + "the normal hit colour, since a crit-capable moment is still a hit.")))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Colour critical hits"))
                                        .binding(true,
                                                () -> config.criticalHitEnabled,
                                                value -> config.criticalHitEnabled = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Color>createBuilder()
                                        .name(Component.literal("Critical hit colour"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Opens a colour picker. Alpha is respected, so lower it for a subtler tint.")))
                                        .binding(new Color(AdvancedCrosshairConfig.DEFAULT_CRITICAL_HIT_COLOR, true),
                                                () -> new Color(config.criticalHitColor, true),
                                                value -> config.criticalHitColor = value.getRGB())
                                        .controller(opt -> ColorControllerBuilder.create(opt).allowAlpha(true))
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Appearance"))
                                .option(Option.<Float>createBuilder()
                                        .name(Component.literal("Crosshair scale"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Size of the crosshair relative to vanilla. The attack indicator moves "
                                                        + "down to stay clear of a scaled-up crosshair.")))
                                        .binding(AdvancedCrosshairConfig.DEFAULT_SCALE,
                                                () -> config.crosshairScale,
                                                value -> config.crosshairScale = value)
                                        .controller(opt -> FloatSliderControllerBuilder.create(opt)
                                                .range(AdvancedCrosshairConfig.MIN_SCALE, AdvancedCrosshairConfig.MAX_SCALE)
                                                .step(0.05F)
                                                .formatValue(value -> Component.literal(Math.round(value * 100.0F) + "%")))
                                        .build())
                                .option(Option.<Float>createBuilder()
                                        .name(Component.literal("Crosshair opacity"))
                                        .description(OptionDescription.of(Component.literal(
                                                "How see-through the crosshair is, hit colours included. With "
                                                        + "blending on, lower values make the inverted crosshair fainter. "
                                                        + "0% hides it.")))
                                        .binding(AdvancedCrosshairConfig.DEFAULT_OPACITY,
                                                () -> config.crosshairOpacity,
                                                value -> config.crosshairOpacity = value)
                                        .controller(opt -> FloatSliderControllerBuilder.create(opt)
                                                .range(0.0F, 1.0F)
                                                .step(0.05F)
                                                .formatValue(value -> Component.literal(Math.round(value * 100.0F) + "%")))
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Attack indicator"))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Blend with background"))
                                        .description(OptionDescription.of(Component.literal(
                                                "On, the attack indicator inverts whatever is behind it, like vanilla. "
                                                        + "Off, it is drawn solid white.")))
                                        .binding(true,
                                                () -> config.indicatorBlendWithBackground,
                                                value -> config.indicatorBlendWithBackground = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Float>createBuilder()
                                        .name(Component.literal("Attack indicator opacity"))
                                        .description(OptionDescription.of(Component.literal(
                                                "How see-through the attack indicator is. 0% hides it.")))
                                        .binding(AdvancedCrosshairConfig.DEFAULT_OPACITY,
                                                () -> config.indicatorOpacity,
                                                value -> config.indicatorOpacity = value)
                                        .controller(opt -> FloatSliderControllerBuilder.create(opt)
                                                .range(0.0F, 1.0F)
                                                .step(0.05F)
                                                .formatValue(value -> Component.literal(Math.round(value * 100.0F) + "%")))
                                        .build())
                                .build())

                        .group(OptionGroup.createBuilder()
                                .name(Component.literal("Debug crosshair"))
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Crosshair with F3 open"))
                                        .description(OptionDescription.of(Component.literal(
                                                "When on, the normal crosshair is drawn instead of the debug screen's "
                                                        + "three-dimensional one.")))
                                        .binding(false,
                                                () -> config.showWithDebugHud,
                                                value -> config.showWithDebugHud = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .option(Option.<Boolean>createBuilder()
                                        .name(Component.literal("Always use debug crosshair"))
                                        .description(OptionDescription.of(Component.literal(
                                                "Shows the debug screen's three-dimensional crosshair even with "
                                                        + "F3 closed. Servers that enforce reduced debug info still hide it.")))
                                        .binding(false,
                                                () -> config.alwaysUseDebugCrosshair,
                                                value -> config.alwaysUseDebugCrosshair = value)
                                        .controller(opt -> BooleanControllerBuilder.create(opt)
                                                .coloured(true)
                                                .onOffFormatter())
                                        .build())
                                .build())
                        .build())
                .save(config::save)
                .build()
                .generateScreen(parent);
    }
}
