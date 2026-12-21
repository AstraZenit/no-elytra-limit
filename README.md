# No Elytra Limit 🚀

**No Elytra Limit** is a lightweight, highly configurable **Fabric and NeoForge** mod that removes the default velocity caps imposed on Elytra flight in Minecraft while adding customizable visual trails, sonic boom effects, supersonic audio, and quality-of-life features.

By default, Minecraft caps your maximum speed and applies heavy air resistance while flying with an Elytra. This mod removes those restrictions, allowing you to stack acceleration with firework rockets, fly across your world at insane speeds, and customize every part of the experience!

***

## ⚡ Features

*   **No Velocity Cap:** Removes the hardcoded speed limit on Elytra flight—fly as fast as your hardware can render!
*   **Cumulative Firework Boosts:** Every firework rocket you ignite continuously adds extra speed to your current vector without instant speed resets.
*   **Built-In Speedometer:** Toggleable real-time action bar overlay tracking your velocity and real position-based speed in blocks per second (bps).
*   **Custom Elytra Trails:** Two wing ribbons for every visible player, with **Fixed Color**, **Rainbow RGB**, or **Custom Gradient** modes.
*   **Trails Toggle:** Enable or disable Elytra trails completely, both client-side and server-side.
*   **Visual Color Picker:** Choose colors with an HSV square and hue bar, pick from presets, or build a gradient with up to 8 color stops—add/remove stops and edit each one.
*   **Trail Styles & Duration:** Choose **Solid** or **Glow** style, set trail duration, or use `-1` for an infinite trail. Other players' trails have their own configurable duration.
*   **Per-Player Trail Sync:** Your trail color, mode, gradient, and style are synced between client and server.
*   **Sonic Boom:** Break the sound barrier to trigger particles, a visible expanding shockwave, and a boom for nearby players. Configure sonic speed, cooldown, and radius.
*   **Supersonic Audio:** Dynamic wind/roar layers at high speed, a distance-based flyby sound for nearby players, adjustable sound travel speed, and an optional Doppler effect.
*   **Glass Breaker:** Fly through glass at high speed without crashing (`20+ m/s` with Elytra).
*   **Fully Configurable:** Tune every feature from Mod Menu / Cloth Config with tooltips, categories, and translated options. Disable the extra effects to leave only the speed-limit removal and glass breaking.
*   **Dedicated Server Support:** Server owners can control and sync critical settings via `no-elytra-limit-server.json`, including `trailsEnabled`.
*   **Expanded Localization:** Full translations for 30 English and Spanish locales.

***

## 🎮 Commands

You can control the mod on the fly using the `/elytralimit` command tree:

*   `/elytralimit on` — Enables the mod and custom flight mechanics.
*   `/elytralimit off` — Disables the mod and restores vanilla limits.
*   `/elytralimit speedo` — Toggles the built-in action bar speedometer on or off.
*   `/elytralimit status` — Shows current status, max speed, multiplier, and speedometer state.
*   `/elytralimit speed <value>` — Sets the maximum speed limit dynamically (`0` for infinite).
*   `/elytralimit multiplier <value>` — Adjusts the firework rocket boost multiplier dynamically.

***

## ⚙️ Configuration

You can configure the mod via **Mod Menu** (Fabric) / **Cloth Config**, the config files, or the in-game commands.

### General

*   **Max Speed (m/s):** Set a custom velocity ceiling (default: `300.0`, use `0.0` for infinite speed).
*   **Rocket Multiplier:** Adjust how much acceleration each firework rocket applies (default: `1.5x`).
*   **Enable Trails:** Enable or disable Elytra trails completely (default: `true`).
*   **Trail Color:** Fixed color, rainbow RGB, or custom gradient with visual picker.
*   **Trail Duration:** Trail fade-out duration in seconds (`-1` for infinite).
*   **Trail Style:** Solid or Glow.
*   **Others' Trail Duration:** Fade-out duration for other players' trails (`0.1–30 s`).

### Sonic Boom & Audio

*   **Enable Sonic Boom:** Toggle the sonic boom and shockwave effect.
*   **Sonic Speed (m/s):** Minimum speed required to trigger supersonic effects (default: `35`).
*   **Sonic Boom Cooldown (s):** Minimum time between consecutive sonic booms.
*   **Sonic Boom Radius (blocks):** Radius in which nearby players see and hear the boom.
*   **Enable Speed Audio:** Toggle high-speed wind/roar and flyby sounds.
*   **Speed Audio Volume:** Master volume for speed audio and flyby sound.
*   **Sound Travel Speed (m/s):** Controls sound delay (real life is about `343 m/s`).
*   **Doppler Effect:** Changes the pitch as a fast player approaches or moves away.
*   **Flyby Radius (blocks):** Maximum distance (`2–10`) at which another player hears your supersonic pass.

### Config Files

*   `config/no-elytra-limit.properties` — Local mod configuration, including `trailsEnabled`.
*   `config/no-elytra-limit-server.json` — Dedicated server configuration: `maxSpeed`, `rocketMultiplier`, `trailDuration`, `trailsEnabled`, `sonicBoomEnabled`, `dopplerEnabled`, `speedAudioEnabled`.

***

## 🛠️ Requirements

### Fabric

*   **Fabric Loader**
*   **Fabric API**
*   **Cloth Config API** — Required for the in-game config screen
*   **Mod Menu** — Required to access settings from the Mods menu

### NeoForge

*   **NeoForge**
*   **Cloth Config API** — Required for the in-game config screen

***

## 📦 Supported Versions

| Loader | Minecraft Versions |
|---|---|
| Fabric | 1.21.1, 1.21.2, 26.1.1, 26.1.2, 26.4.1 |
| NeoForge | 1.21.1, 26.1.1 |

***

## 📩 Specific Version Requests

If you need a build of **No Elytra Limit** for a specific Minecraft version, feel free to contact me on Discord: **`astrazenit`**.

***

## 📄 License

MIT License.
