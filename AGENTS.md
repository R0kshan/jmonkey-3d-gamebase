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

A 3D game base built with jMonkeyEngine, used to learn and experiment with game development:
a template of generic, configurable features, and an example game built on them.
The current goals (see [README.md](README.md)) are:

- a humanoid character with controls and animations that can interact with the environment
- physics
- a basic settings menu

Current state of the base, as the example game shows it:

- A grass ground plane, a sun, ambient light, and a fill light for the PBR (glTF) materials,
  which ignore ambient light.
- A low-poly mannequin character with idle, run, sprint, push, jump, fall, pick-up and
  climbing animations, chosen from what the character is doing.
- Tomb Raider-style climbing on interactables marked climbable: grab ledges, hang, shimmy, pull up,
  and climb a rock wall freely.
- Physics with Minie (Bullet): a solid floor, and a `BetterCharacterControl` capsule on the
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
  performance overlay), applied with Apply, and audio settings (master, music and effects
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
| Tests | JUnit 3.8.1 (`junit.framework.TestCase`) |
| Coverage | JaCoCo |
| Static analysis | Checkstyle, PMD 7, SpotBugs with find-sec-bugs |
| CI | GitHub Actions (`.github/workflows/build.yml`) and SonarQube Cloud |

## Repository layout

The repository is a template: copy it to start a game. Every package is a generic part of the
base, except `example`, the only place with game content. A new game replaces `example`.

Base, under `src/main/java/org/project/r0kshan/`:

- `input/`: input for any game: bindings (`Binding`: key, mouse button, gamepad button or stick
  direction), the standard gamepad layout read through GLFW (`PadButton`, `PadAxis`,
  `GlfwGamepads`), the community controller layouts GLFW gets on top of its own, matched to new
  firmware by model, with the standard HID gamepad layout for unknown Linux models of that shape
  (`ControllerMappings`, `JoystickShape`, from `resources/input/gamecontrollerdb.txt`),
  per-action bindings with rebinding and storage (`ControlBindings<A>`), and the app state
  turning input into a game's actions each frame (`Controls<A>`, actions are a `ControlAction`
  enum).
- `menu/`: the menu for mouse, keyboard and gamepad: pages of buttons and choices (`MenuPage`,
  `MenuButton`, `MenuChoice`), where they go on screen (`MenuLayout`), how they look
  (`MenuView`) and the app state that shows them (`MenuScreen`, with an optional click sound).
- `settings/`: every graphics, audio and look option (`Setting`), the settings pages for any
  game's actions (`SettingsPages<A>`, `BindingsPage<A>`) and keeping them between runs, under the
  game's name (`SettingsStore`).
- `save/`: numbered save slots for any kind of saved game (`SaveSlots<T>` with a
  `SaveFormat<T>`, `SaveSlot<T>`), kept under the game's name, and their menu pages to list, load
  and delete them (`SaveSlotMenu<T>`).
- `audio/`: music and sound effects of any game (`SoundState` plays any `AudioAsset`).
- `scene/`: a textured ground, the lights and the sun's shadows (`SceneState`).
- `physics/`: the floor body and the F7 physics debug view (`PhysicsWorldState`).
- `player/`: the player's character (`PlayerState`), given its model, its body (`CharacterBody`:
  speeds, capsule, climbing) and its input (`PlayerInput<A>`, reading the game's action for
  each `PlayerControl`); running relative to the camera (`Steering`) and the camera that follows
  it (`ThirdPersonCamera`).
- `character/`: the character's model and clip names (`CharacterModel`), its animations
  (`CharacterClip`), which one fits the current motion (`Motion`), and the control that plays
  them (`CharacterAnimationControl`).
- `climb/`: climbing: which objects are climbable (`Climbable`), how the character climbs
  (`ClimbSettings`), finding ledges and climbing walls with physics rays (`LedgeFinder`,
  `Ledge`, `LedgeReach`, `WallFinder`, `WallSpot`), and the control that hangs, shimmies and
  climbs (`ClimbControl`, `ClimbPhase`, `ClimbPath`), one `ClimbState` per phase (`NotClimbing`,
  `Hanging`, `ClimbingUp`, `OnWall`) moving the `Climber`.
- `statemachine/`: a state machine (`State`, `StateMachine`): each state runs a frame and returns
  the state to switch to, with enter and exit hooks. Give a character or enemy with phases one
  state class per phase.
- `interaction/`: the Interact action for any spatial (`InteractionControl`,
  `InteractionState`).
- `interactables/`: objects placed in the world: the game's kinds of object
  (`InteractableType`, usually an enum), where they go (`Placement`), how they are built
  (`InteractableFactory`), pickups (`CollectibleControl`) and the app state that places them,
  pushes the dynamic ones and counts pickups (`InteractablesState`).

Example game, `src/main/java/org/project/r0kshan/example/`:

- `Gamebase`: the application, its name, and the app states it attaches.
- `GameAction` and `GameControls`: its actions and their default bindings, and which plays each
  `PlayerControl`.
- `GameFlow` and `GameSession`: its menus, and one game being played (pausing freezes it).
- `SaveGame` and `SaveGameFormat`: what it saves.
- `Sound` and `Music`: its sounds; `CourseModel` and `CourseLayout`: its test course.

Elsewhere:

- `src/main/resources/assets/`: the example's models (`Models/Mannequin/Mannequin.glb`,
  `Models/Interactables/*.glb`, and the previous `Models/Humanoid/*.glb`), materials, textures
  and sounds.
- `tools/audio/generate_sounds.py`: synthesizes the music loop and sound effects in
  `assets/Sounds/` (standard library only).
- `tools/blender/`: scripts that generate the mannequin and the interactable models, and their
  preview images.
- `src/test/java/org/project/r0kshan/`: unit tests, in the package of the code they test.
  `Headless` runs a real app without a window or sound card, so app states are tested in place;
  `example/ExampleApp` adds the example's controls. Physics tests load the Bullet native library
  themselves (`NativeLibraryLoader.loadNativeLibrary("bulletjme", true)`), and load assets
  through `TestAssets`, which roots the classpath locator at `assets/`.
- `config/`: Checkstyle, PMD and SpotBugs rulesets and exclusions.

## Build, check and run

- Full check, as CI runs it: `CI=true mvn -B verify`.
  The PMD and SpotBugs profiles only activate when `CI=true` is set, so a plain `mvn verify`
  can pass locally while CI fails. Always run the `CI=true` form before committing; see
  [WORKING_METHODOLOGY.md](.agents/reference/WORKING_METHODOLOGY.md).
- Run the example: start `org.project.r0kshan.example.Gamebase` from the IDE. On macOS do not pass
  `-XstartOnFirstThread`; the game switches to the async GLFW build itself.

## Conventions

- Work on a branch and open a pull request against `main`.
- Keep the base generic: no package outside `example` refers to it, nor names a model, sound,
  material or action of a game. What varies between games comes in through generic types (a
  game's actions or saves), interfaces a game implements (`InteractableType`, `AudioAsset`) or
  small records with defaults (`CharacterBody`, `ClimbSettings`, `CharacterModel`). Base tests
  use their own small test types, never the example's.
- Commit messages follow Conventional Commits: `feat:`, `fix:`, `chore:`, `docs:`.
- Lines are at most 100 characters (Checkstyle and PMD both enforce it).
- Keep logic that can be tested without a display in small package-private methods marked
  `/* default */` (required by PMD), and cover it in `src/test`. Code that needs an app
  state is tested through `Headless`. `Gamebase`, `PlayerState`, `ThirdPersonCamera`,
  `MenuScreen`, `MenuView` and `GlfwGamepads` are excluded from coverage because they need a real
  window, mouse, keyboard or controller.
- Key bindings use physical key positions: `KeyInput.KEY_W` is the Z key on an AZERTY keyboard;
  the menus show each key's name in the player's own layout.
- Read input through actions, never raw keys: add an action to the game's `ControlAction` enum
  (`GameAction` in the example) with its default bindings and subscribe with `Controls.onPress`,
  or read `isHeld` / `value` each frame. Listeners run in the frame's update, so they may
  attach, detach or change anything. Put it in the group it is used with (`Gameplay` or `Menu`
  in the example): only actions of the same group conflict, so a button may both jump and
  confirm.
- Tuning values a game sets are record components with defaults: speeds and capsule in
  `CharacterBody`, climbing in `ClimbSettings`. The base's own tuning values are named constants
  at the top of the class that uses them: camera sensitivity and tilt in `ThirdPersonCamera`,
  lights in `SceneState`. Never add inline numbers.
