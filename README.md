# Lumen: modular Fabric client for Minecraft Java 1.21.11

Target: **Minecraft 1.21.11**, Fabric Loader 0.20.1+, Fabric API 0.141.6+1.21.11, Java 21 (the build itself needs Java 25 for Loom 1.19).

## Install
1. Install Fabric Loader for 1.21.11 and put Fabric API in `mods/`.
2. Put `lumen-client-1.0.0+mc1.21.11.jar` in `mods/`.
3. In game press **Right Shift** for the menu (changeable on the Keybinds page). Chat commands start with `.` (try `.help`).

## Build
`./gradlew build` (JDK 25 runs Gradle; code targets Java 21). The jar is in `build/libs/`.
In-game tests: `./gradlew runClientGameTest` (needs a display; CI uses xvfb + Mesa software GL).

## Safety gate
Server-sensitive modules (marked PRIVATE in the menu: combat, movement cheats, X-Ray, etc.) run **only in single-player or on private-network servers you authorize** (192.168.x, 10.x, 172.16-31.x, localhost) on the Safety page. On public servers they are switched off and cannot be enabled. This is enforced in code and unit-tested.

## What was actually tested
Automated, on GitHub Actions with a real 1.21.11 client in a single-player world (see `.github/workflows/build.yml`, `src/gametest`):
- 10 unit tests of the core (events, safety gate, settings, config/profiles, Discord handshake against a fake socket).
- Every one of the 61 switchable modules enabled for 8 ticks/frames without crashing; all enabled together for 60 ticks.
- Behaviour checks: Sprint, Speed (4.1 -> 11.0 blocks/20 ticks), Reach and Step attributes and restore, Fullbright, NoFall (lethal fall survived, control fall hurts), Fly, KillAura damaging a zombie, FreeCam, X-Ray (screenshot shows only ores), chat commands, notifications, profile create/switch/delete.
- Screenshots reviewed by hand: ClickGUI pages, HUD editor, HUD elements, ESP boxes on zombie/cow/items/chest, hitboxes, Chams.

## Not verified, or known limits
- Tracers and Nametags (they only target players; no second player in the test), Criticals, Aim Assist, Trigger Bot, Auto Clicker, Velocity/Anti Knockback, Spider, Elytra Helper, Inventory Manager, Chest Stealer, Auto Eat, Auto Tool, Fast Place/Break, Cave/Block Finder, Minimap accuracy, Damage Indicator, Breadcrumbs, Waypoints, Entity Indicators: they run without crashing but their behaviour was **not** checked in detail.
- World overlays (ESP, tracers, text) are drawn as 2D projections with the GUI renderer, always on top of the world except where a line-of-sight check hides small boxes behind blocks. The game's own gizmo renderer did not draw in the headless test environment, so it is not used.
- Discord Rich Presence needs your own Discord application ID and was only tested against a fake IPC server.
- Fast Break boost is capped (~1.4x) because servers reject more; NoFall can still take ~1 damage at terminal velocity; FreeCam leaves interactions tied to your own aim.
- Animation smoothness and real-GPU FPS cannot be judged by automated tests; tests ran with software rendering.
- Built and tested for 1.21.11 only.

Font: Roboto (SIL OFL, see `LICENSE-Roboto-OFL.txt`).
