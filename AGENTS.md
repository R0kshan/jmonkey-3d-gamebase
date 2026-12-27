# AGENTS.md

Entry point for AI agents and new contributors working in this repository.

## Before adding any code

Read [.agents/reference/CLEAN_CODE.md](.agents/reference/CLEAN_CODE.md) and follow its principles.
Every change is expected to respect them: small focused functions, descriptive names, named
constants instead of magic numbers, no comments (the code explains itself; only the Javadoc and
markers the tools require), and the boy scout rule.

Then follow [.agents/reference/WORKING_METHODOLOGY.md](.agents/reference/WORKING_METHODOLOGY.md)
for every feature: meaningful unit tests that pass, 0 PMD warnings, and a project that compiles,
all checked before each commit.

## What this repository is

A 3D game base built with jMonkeyEngine, used to learn and experiment with game development.
The current goals (see [README.md](README.md)) are:

- a humanoid character with controls and animations that can interact with the environment
- physics
- a basic settings menu

Current state:

- A random landscape from a world seed (saved with each game): rolling hills, a few walkable
  mountains at random places inside the world, a flat clearing around the start for the test
  course, and an edge along a wandering outline that turns into a plain or a drop
  (`LandscapeShape.defaults(seed)`, change it with `withBoundary`), walled in by an invisible wall.
  Trees, rocks, bushes, plants, flowers and mushrooms from Quaternius's Stylized Nature MegaKit
  (CC0) are spread over it, and grass covers all of it, the clearing included; trees and boulders
  are solid. The land is streamed in square patches: each is built as the camera nears it (at most
  one per frame) and dropped once it is well beyond the Draw distance setting, so that setting
  bounds the drawn triangles and the memory; within the setting plus a margin the land stays solid
  under patches that are merely hidden.
- A sky, a sun, ambient light, and a fill light for the PBR (glTF) materials, which ignore
  ambient light.
- A wooden mannequin character with idle, run, sprint, push, jump, fall, pick-up and climbing
  animations, chosen from what the character is doing: Quaternius's Universal Animation Library
  (CC0), retimed so the feet keep pace with the game's speeds and placed where the game holds
  the body on ledges and walls.
- Tomb Raider-style climbing on interactables marked climbable: grab ledges, hang, shimmy, pull up,
  and climb a rock wall freely.
- Physics with Minie (Bullet): solid ground, and a `BetterCharacterControl` capsule on the
  character, so it collides with the world, pushes interactables and jumps for real.
- Action-game controls in the style of Elden Ring or Skyrim: the mouse always turns the camera,
  WASD moves relative to the camera, the character turns to face where it runs, Left Shift
  sprints, Space jumps, E interacts. Holding left click lets the mouse tilt the camera up and
  down. Gamepads work too (left stick, right stick to look, A jump, X interact, L3 sprint, Start
  pause), and the menus work with the arrow keys, Enter, the D-pad, A and B. The log names each
  controller plugged in or out, and says when one is ignored because its layout is unknown.
- Everything the player does is a named action (`GameAction`) with keyboard, mouse and gamepad
  bindings; Settings > Controls changes the look sensitivity, the stick dead zone and inverts
  vertical look, and rebinds the actions on one page per group, Gameplay (movement, actions and
  the right-stick camera) and Menu (press a key or button; conflicting actions of the same group
  swap; reset a group to its defaults). Pause and the mouse clicks in menus stay fixed.
- An Interact action: whatever carries an `InteractionControl` shows a prompt with its verb when
  the player faces it within reach. Dynamic physics objects can be pushed with it.
- A test course of low-poly interactables around the start (stacks, ramps, stairs, rocks,
  collectible coins and gems with an on-screen counter). F7 draws the collision shapes.
- A main menu (new game, load game, settings, quit) and a pause menu on Escape (resume, save,
  settings, main menu, quit). Any number of games can be saved, one numbered slot each, in jME's
  storage folder (`~/.jme3/Gamebase/saves/slot-<n>.properties` on Linux): the player's position
  and facing, the collectibles picked up, and when it was saved. Load game, greyed out until a
  save exists, lists the most recent saves with their progress and time; picking one offers Load
  or Delete, and deleting asks first. A game saves back into the slot it was loaded from; a new
  game gets a new slot the first time it is saved.
- Graphics settings (resolution, display mode, v-sync, frame rate limit, anti-aliasing, shadows,
  draw distance, performance overlay), applied with Apply, and audio settings (master, music and effects
  volume), heard at once. They are kept in the Java preferences between runs. Music plays
  throughout; clicks, jumps and pickups have sound effects.
- In-game profiling: F6 toggles the detailed profiler, F5 the stats overlay.

## Technical stack

| Area | Choice |
|------|--------|
| Language | Java 21 |
| Build | Maven |
| Engine | jMonkeyEngine 3.8.1-stable (core, desktop, lwjgl3, plugins, awt-dialogs) |
| Physics | Minie 9.0.2 (Bullet; Maven pulls in the desktop native libraries with it) |
| Logging | Log4j2 2.25.3, configured in `src/main/resources/log4j2.xml` |
| Boilerplate | Lombok (`@Log4j2`) |
| Tests | JUnit 5.14 (Jupiter), run by Surefire 3.7 |
| Coverage | JaCoCo |
| Static analysis | Checkstyle, PMD 7, SpotBugs with find-sec-bugs |
| CI | GitHub Actions (`.github/workflows/build.yml`) and SonarQube Cloud |

## Repository layout

- `src/main/java/org/project/r0kshan/Gamebase.java`: the application. It starts the game and
  attaches the app states; add new features as their own `AppState` rather than here.
- `src/main/java/org/project/r0kshan/state/GameAppState.java`: the base of the game's app
  states, with the root and GUI nodes and the physics space; extend it rather than
  `BaseAppState`. It depends only on jME, so any package can use it.
- `src/main/java/org/project/r0kshan/SceneState.java`: the sky, the lights and the sun's
  shadows.
- `src/main/java/org/project/r0kshan/landscape/`: the random landscape: what shapes it
  (`LandscapeShape`, `Relief`, `Boundary`, `WorldEdge`), seeded noise (`Noise`, `Seeds`), its
  heights (`Heightmap`, shaped by `Landforming`), the terrain mesh (`TerrainMesh`), the scenery
  kinds and how they are spread (`Scenery`, `Spread`, `Footing`, `Obstacle`, `Scatter`, `Prop`),
  its bodies (`Solids`) and the app state that builds it (`LandscapeState`).
- `src/main/java/org/project/r0kshan/GameFlow.java` and `GameSession.java`: moving between the
  menus and the game, and one game being played (pausing freezes it in place).
- `src/main/java/org/project/r0kshan/input/`: input for any game: bindings (`Binding`: key, mouse
  button, gamepad button or stick direction), the standard gamepad layout read through GLFW
  (`PadButton`, `PadAxis`, `GlfwGamepads`), the community controller layouts GLFW gets on top
  of its own, matched to new firmware by model (`ControllerMappings`, from
  `resources/input/gamecontrollerdb.txt`), per-action bindings with rebinding and storage
  (`ControlBindings<A>`), and the app state turning input into actions each frame
  (`Controls<A>`). This game's actions are `GameAction`, its controls `GameControls`.
- `src/main/java/org/project/r0kshan/interaction/`: the Interact action for any spatial
  (`InteractionControl`, `InteractionState`).
- `src/main/java/org/project/r0kshan/menu/`: the mouse-driven menu: pages of buttons and
  choices (`MenuPage`, `MenuButton`, `MenuChoice`), where they go on screen (`MenuLayout`), how
  they look (`MenuView`) and the app state that shows them (`MenuScreen`).
- `src/main/java/org/project/r0kshan/settings/`: every graphics and audio option (`Setting`),
  the settings pages (`SettingsPages`) and keeping them between runs (`SettingsStore`).
- `src/main/java/org/project/r0kshan/save/`: numbered save slots for any kind of saved game
  (`SaveSlots<T>` with a `SaveFormat<T>`, `SaveSlot<T>`) and their menu pages to list, load and
  delete them (`SaveSlotMenu<T>`); this game's save (`SaveGame`) and its format
  (`SaveGameFormat`).
- `src/main/java/org/project/r0kshan/audio/`: music and sound effects (`SoundState`, `Sound`).
- `src/main/java/org/project/r0kshan/PhysicsWorldState.java`: the F7 physics debug view.
- `src/main/java/org/project/r0kshan/player/`: the player's character (`PlayerState`): its
  actions read for movement and look (`PlayerInput`), running relative to the camera
  (`Steering`) and the camera that follows it (`ThirdPersonCamera`).
- `src/main/java/org/project/r0kshan/character/`: the character's animations: the clips
  (`CharacterClip`), which one fits the current motion (`Motion`), and the control that plays
  them (`CharacterAnimationControl`).
- `src/main/java/org/project/r0kshan/climb/`: climbing: which objects are climbable
  (`Climbable`), finding ledges and climbing walls with physics rays (`LedgeFinder`, `Ledge`,
  `LedgeReach`, `WallFinder`, `WallSpot`), and the control that hangs, shimmies and climbs
  (`ClimbControl`, `ClimbPhase`, `ClimbPath`).
- `src/main/java/org/project/r0kshan/interactables/`: the physics test interactables: their types
  and bodies (`InteractableType`), where they go (`InteractableLayout`), how they are built
  (`InteractableFactory`), pickups (`CollectibleControl`) and the app state that places them
  (`InteractablesState`).
- `src/main/resources/game.properties`: the game's developer configuration, read through
  `GameConfig` when the game starts and not changed by the player; it holds how wide the land is
  (`landscape.size`, in metres) and how many cells that width is cut into (`landscape.cells`), so
  the samples are `size / cells` metres apart. Raise both together for a wider world at the same
  detail; the cells alone only make the same world finer, at the square of the cost.
- `src/main/resources/assets/`: models (`Models/Mannequin/Mannequin.glb`,
  `Models/Interactables/*.glb`, `Models/Nature/*.gltf`, and the previous `Models/Humanoid/*.glb`)
  and sounds.
- `tools/assets/import_nature_kit.py`: copies the scenery models `Scenery` uses into
  `Models/Nature/` from the Stylized Nature MegaKit, kept in the separate R0kshan/3d-model-assets
  repository (clone it next to this one), shrinking their textures (`pip install Pillow`).
- `tools/audio/generate_sounds.py`: synthesizes the music loop and sound effects in
  `assets/Sounds/` (standard library only).
- `tools/blender/`: scripts that build the mannequin and generate the interactable models, and
  their preview images (`pip install bpy Pillow`, run from the repository root).
  `import_mannequin.py` builds `Mannequin.glb` from the library's `UAL1_RM.glb`, kept in the
  separate R0kshan/quaternius-universal-animation-library repository (clone it next to this one).
  It picks the library clip for each `CharacterClip` and fits it to the game's run, sprint,
  shimmy and wall-climb speeds and its ledge and wall distances, so change both together.
- `src/test/java/org/project/r0kshan/`: unit tests. `Headless` runs a real app without a window
  or sound card, so app states (game sessions, saves and loads, shadows, sound volumes, the
  performance overlay, the menu buttons) are tested in place.
  Physics tests load the Bullet native library themselves
  (`NativeLibraryLoader.loadNativeLibrary("bulletjme", true)`), and load assets through
  `TestAssets`, which roots the classpath locator at `assets/`.
- `config/`: Checkstyle, PMD and SpotBugs rulesets and exclusions.

## Build, check and run

- Full check, as CI runs it: `CI=true mvn -B verify`.
  The PMD and SpotBugs profiles only activate when `CI=true` is set, so a plain `mvn verify`
  can pass locally while CI fails. Always run the `CI=true` form before committing; see
  [WORKING_METHODOLOGY.md](.agents/reference/WORKING_METHODOLOGY.md).
- Run the game: start `org.project.r0kshan.Gamebase` from the IDE. On macOS do not pass
  `-XstartOnFirstThread`; the game switches to the async GLFW build itself.

## Conventions

- Work on a branch and open a pull request against `main`.
- Commit messages follow Conventional Commits: `feat:`, `fix:`, `chore:`, `docs:`.
- Lines are at most 100 characters (Checkstyle and PMD both enforce it).
- Keep logic that can be tested without a display in small package-private methods marked
  `/* default */` (required by PMD), and cover it in `src/test`. Code that needs an app
  state is tested through `Headless`. `Gamebase`, `PlayerState`, `ThirdPersonCamera`,
  `MenuScreen`, `MenuView` and `GlfwGamepads` are excluded from coverage because they need a real
  window, mouse, keyboard or controller.
- Key bindings use physical key positions: `KeyInput.KEY_W` is the Z key on an AZERTY keyboard;
  the menus show each key's name in the player's own layout.
- Read input through actions, never raw keys: add a `GameAction` with its default bindings and
  subscribe with `GameControls.onPress`, or read `isHeld` / `value` each frame. Listeners run in
  the frame's update, so they may attach, detach or change anything. Put it in the group it is
  used with (`Gameplay` or `Menu`): only actions of the same group conflict, so a button may
  both jump and confirm.
- The game's name is `Gamebase.NAME`: the window title, and the folder of its settings and
  saves. The README lists every place a new game changes; keep that list up to date.
- Tuning values are named constants at the top of the class that uses them: speeds in
  `PlayerState`, camera sensitivity and tilt in `ThirdPersonCamera`, lights in `SceneState`, the land in `LandscapeShape` and `Landforming`, the
  scenery in `Scenery`.
  Change them there rather than adding inline numbers. A few developer knobs that are easier to
  find in one place live in `src/main/resources/game.properties`, read through `GameConfig`.
