# 🎯 Crosshair Indicator PLUS

Crosshair Indicator PLUS is a lightweight client-side mod that changes the color of your crosshair based on your ability to hit or critical hit an enemy player:

- 🔴 **Red crosshair** when you're in range and can land a **regular hit**. (Sprint hit, sweep hit)

- 🔵 **Blue crosshair** when you're able to land a **critical hit** (falling, midair, etc).

preview 1: credit reddishgreen
<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/BG71BJHX3qk" title="YouTube video player" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe>

## 🧩 Features

- Modify the crosshair's colors in the config, enable/disable functionality

- **Use your own crosshair texture by changing your texturepack.**

- **Compatible with ANY texturepack.** Unlike Crosshair Indicator.

- **Crosshair tweaks:** change the crosshair's size and opacity, or turn off vanilla's background blending so it is drawn in one solid color. The attack indicator gets its own blending and opacity settings.

- **Choose when the crosshair shows:** hide it completely, hide it in inventories and chests, keep it in third person, or always show it in spectator mode.

- **Debug crosshair options:** keep the normal crosshair with F3 open, or use the 3D debug crosshair all the time.

- Every tweak starts at vanilla's behavior, so nothing changes until you turn it on.

- Fully client-side. Works on any server.

## 📦 Requirements

- [Fabric Loader](https://fabricmc.net/use/)
- [YetAnotherConfigLib (YACL)](https://modrinth.com/mod/yacl), required
- [Mod Menu](https://modrinth.com/mod/modmenu), optional, adds a settings button to the mods list

## Configuration

Open the settings from **Mod Menu**, or edit `config/advancedcrosshair.json` by hand.

| Setting | Default | Notes |
|---|---|---|
| Advanced Crosshair | ON | Master switch. Off means a completely untouched vanilla HUD. |
| Normal hit color | ON, `#FFFF3333` | Any `#AARRGGBB` or `#RRGGBB` hex code, alpha included. |
| Critical hit color | ON, `#FF0080FF` | Turning this off falls back to the normal hit color, since a crit-capable moment is still a hit. |
| Blend with background | ON | Vanilla inverts whatever is behind the crosshair, so it shifts through shades of grey. Off draws the idle crosshair solid in the idle color instead. |
| Idle color | `#FFFFFFFF` | Used when blending is off. White keeps a resource pack's crosshair in its own colors. |
| Crosshair scale | 100% | 50% to 500%. The attack indicator moves down to stay clear of a scaled-up crosshair. |
| Crosshair opacity | 100% | 0% to 100%, hit colors included. With blending on, lower values make the inverted crosshair fainter. |
| Hide crosshair | OFF | Never draws the crosshair. The attack indicator is unaffected. |
| Hide in containers | OFF | Hides the crosshair while an inventory, chest or other container is open. |
| Show in third person | OFF | Vanilla hides the crosshair in third person. |
| Always show in spectator | OFF | Vanilla only shows it in spectator while you are aimed at something usable. |
| Attack indicator: blend with background | ON | Off draws the attack indicator solid white instead of inverting what is behind it. |
| Attack indicator opacity | 100% | 0% hides it. |
| Crosshair with F3 open | OFF | On, the normal crosshair is drawn instead of the debug one. |
| Always use debug crosshair | OFF | Shows the 3D debug crosshair without F3. Servers that enforce reduced debug info still hide it. |

Mod Menu is optional. Without it the mod still works and the JSON file is still read.

## 📍 Why is this useful?

- Very useful for landing **Punish Crits** and **W-Release Crits** effectively.

- Can help newer players understand and practice hit timing and mechanics

preview 2: my own footage
<iframe width="560" height="315" src="https://www.youtube-nocookie.com/embed/5TjTWdTVAE0" title="YouTube video player" frameborder="0" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share" allowfullscreen></iframe>

### Crosshair Indicator PLUS helps you hit smarter, not harder!
