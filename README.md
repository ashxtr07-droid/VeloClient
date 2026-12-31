# VeloClient 0.3.0 (Minecraft 26.2, Fabric, client-side)

**Status:** builds on GitHub Actions and core tests pass. Not yet play-tested.

## Build
Needs Java 25 and Gradle 9.9.4: run `gradle build`. The JAR appears in `build/libs/`.

Every push builds on GitHub Actions; download the JAR from the run's artifacts.

## Install
Put the JAR (not the `-sources` one) and Fabric API 0.161.2+26.2 in `mods/`, with Fabric Loader 0.20.1 or newer.

## Use
Right Alt opens Customize HUD. Rebind it in VeloClient Settings or Options > Controls.
Drag to move, scroll to resize, shift-click to select several, hover for the minimise button.

## Features (149; target is 150)
- Motion Blur
- FPS Counter
- Memory Usage
- Coordinates
- Nether Converter
- Chunk Position
- Facing Direction
- Yaw and Pitch
- Compass Bar
- Biome
- Dimension
- Block Light
- Sky Light
- Spawn Light Warning
- Height vs Sea Level
- World Day
- Session Start Distance
- Speedometer
- Vertical Speed
- Top Speed
- Distance Travelled
- Fall Distance
- Mount Status
- Health Numbers
- Armor Points
- Hunger and Saturation
- Air Supply
- Experience Progress
- Effect Timers
- Damage Taken Counter
- Helmet Durability
- Chestplate Durability
- Leggings Durability
- Boots Durability
- Held Item Info
- Offhand Item Info
- Totem Count
- Golden Apple Count
- Ender Pearl Count
- Arrow Count
- End Crystal Count
- Obsidian Count
- Firework Count
- Torch Count
- Free Inventory Slots
- Held Item Total
- Click Speed
- Keystrokes
- Movement State
- Target Info
- Target Health
- Block Info
- Ping
- Server Address
- Player Count
- Real Time Clock
- Calendar Date
- Session Timer
- Break Reminder
- Stopwatch
- Countdown Timer
- Death Counter
- Death Waypoint
- Quick Waypoint
- Low Health Warning
- Low Food Warning
- Low Air Warning
- Low Durability Warning
- No Offhand Totem
- Inventory Full Warning
- Low Arrow Warning
- Burning Warning
- Freezing Warning
- Void Warning
- Copy Coordinates
- Copy Teleport Command
- Copy Server Address
- Copy Target Name
- Set Waypoint
- Clear Waypoint
- Start/Stop Stopwatch
- 5 Minute Countdown
- Reset Session Stats
- Short Render Distance
- Short Simulation Distance
- No Entity Shadows
- VSync Off
- 60 FPS Cap
- Steady Camera
- Fixed FOV
- No Screen Distortion
- No Darkness Pulse
- Toggle Sprint
- Toggle Sneak
- Attack Cooldown
- Shield Status
- Item Cooldown
- Last Damage Taken
- Held Enchantments
- Fall Damage Estimate
- Elytra Flight Data
- Elytra Durability
- Average Speed
- Waypoint Arrow
- Waypoint ETA
- Weather
- Look Distance
- Idle Timer
- Inventory Preview
- Armor Overview
- Dot Crosshair
- Gap Crosshair
- Corner Crosshair
- Cooldown Bar
- Target Health Bar
- Low Health Edge
- Damage Flash Edge
- Centre Guides
- Photo Grid
- Cinematic Bars
- Screen Dimmer
- Hide Vanilla Crosshair
- Hide Scoreboard
- Hide Boss Bars
- Hide Big Titles
- Hide Effect Icons
- Hide Item Name Popup
- Hide Chat Overlay
- No Auto-Jump
- Raw Mouse Input
- Sound Subtitles
- No Hurt Tilt
- No Lightning Flash
- Calm Enchant Glint
- See-Through Chat
- Compact Chat
- PvP HUD Preset
- Survival HUD Preset
- Minimal HUD Preset
- Share Coordinates
- Share Death Point
- Waypoint To Death
- Food Count
- Potion Count
- Cobweb Count
- XP Bottle Count
- Water Bucket Count
- Shield Count
- Zoom

## Compatibility
One mixin (motion blur, adapted from NovaBlur, see THIRD_PARTY.md) and no bundled mods. Some HUD features replace vanilla HUD layers through Fabric API. Sodium, Lithium and Mod Menu are expected to coexist but are untested.
No optional integrations yet.

## Known limitations
- Fewer than 150 features.
- No FPS benchmark has been run; no performance claim is made.
- HUD color uses presets; there is no per-channel theme color picker.
- Keybinds exist only for the menu, zoom, waypoint, copy coordinates and stopwatch.
- Feature settings are edited in the HUD editor toolbar; there are no per-feature settings screens.
- One HUD position may overlap vanilla elements until you move it.
