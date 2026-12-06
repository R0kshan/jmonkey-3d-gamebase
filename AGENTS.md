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

- A grass ground plane, a sun, ambient light, and a fill light for the PBR (glTF) materials,
  which ignore ambient light.
- A low-poly mannequin character with idle, run, sprint, push, jump, fall, pick-up and
  climbing animations, chosen from what the character is doing; see
  [docs/CHARACTER.md](docs/CHARACTER.md).
- Tomb Raider-style climbing on interactables marked climbable: grab ledges, hang, shimmy, pull up,
  and climb a rock wall freely; see [docs/CLIMBING.md](docs/CLIMBING.md).
- Physics with Minie (Bullet): a solid floor, and a `BetterCharacterControl` capsule on the
  character, so it collides with the world, pushes interactables and jumps for real.
- Action-game controls in the style of Elden Ring or Skyrim: the mouse always turns the camera,
  WASD moves relative to the camera, the character turns to face where it runs, Left Shift
  sprints, Space jumps. Holding left click lets the mouse tilt the camera up and down.
- A test course of low-poly interactables around the start (stacks, ramps, stairs, rocks,
  collectible coins and gems with an on-screen counter); see
  [docs/INTERACTABLES.md](docs/INTERACTABLES.md). F7 draws the collision shapes.
- A startup settings dialog that remembers the player's choices.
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

- `src/main/java/org/project/r0kshan/Gamebase.java`: the application. It starts the game and
  attaches the app states; add new features as their own `AppState` rather than here.
- `src/main/java/org/project/r0kshan/SceneState.java`: the grass ground and the lights.
- `src/main/java/org/project/r0kshan/PhysicsWorldState.java`: the floor body and the F7
  physics debug view.
- `src/main/java/org/project/r0kshan/player/`: the player's character (`PlayerState`): its
  keys (`PlayerInput`), running relative to the camera (`Steering`) and the camera that follows
  it (`ThirdPersonCamera`).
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
- `src/main/resources/assets/`: models (`Models/Mannequin/Mannequin.glb`,
  `Models/Interactables/*.glb`, and the previous `Models/Humanoid/*.glb`), materials and textures.
- `tools/blender/`: scripts that generate the mannequin and the interactable models, and their
  preview images.
- `src/test/java/org/project/r0kshan/`: unit tests for logic that does not need a display.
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
  `/* default */` (required by PMD), and cover it in `src/test`. `Gamebase`, `SceneState`,
  `PlayerState` and `ThirdPersonCamera` are excluded from coverage because they need a display.
- Key mappings use physical key positions: `KeyInput.KEY_W` is the Z key on an AZERTY keyboard.
- Tuning values are named constants at the top of the class that uses them: speeds in
  `PlayerState`, camera sensitivity and tilt in `ThirdPersonCamera`, lights in `SceneState`.
  Change them there rather than adding inline numbers.
