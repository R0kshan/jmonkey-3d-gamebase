# Project review and guide to physics-ready objects

> Draft. A review of the repository as of commit `30ea570`, then a guide to adding rocks,
> pushable objects and collectibles to test physics, collision and animation.

## 1. Review of what's there so far

### What works well

- The tooling is unusually strict for a learning project. Checkstyle, PMD 7, SpotBugs, JaCoCo
  and Sonar all run in CI, and `AGENTS.md` plus the `.agents/` reference docs explain the
  setup clearly.
- The controls are thought through. Movement and camera directions are flattened onto the
  ground, the turn rate is constant, and `turnToward` takes the short way round. The camera
  math is pulled out and unit-tested, including the tricky ±π wrap-around.
- The macOS async-GLFW workaround and the saved settings dialog are solid pieces of work.

### Worth fixing

1. **Two model files differ only by letter case:** `SciFi_ExoSuit.glb` and
   `SciFi_Exosuit.glb`. macOS and Windows treat those as the same name, so checkouts there
   break or keep only one. There is also about 46 MB of mostly duplicate `.glb` files under
   `assets/Models/Humanoid/`. Remove the unused ones and consider Git LFS for binaries.
2. **`Gamebase` is monolithic.** It is 468 lines and needs a `TooManyMethods` suppression.
   Adding physics is the natural moment to split it into `AppState` classes such as
   `WorldState`, `PlayerState` and `PhysicsState`.
3. **Noisy logging.** Every keypress logs at `info`, including `"Composer : {}"` and
   `"Determine animation"`. There is also a duplicated `if (isPressed)` block in the action
   listener. Switch these logs to `debug`.
4. **Some magic numbers remain**, against the project's own rules:
   - `player.rotate(0, -10f, 0)` rotates by −10 radians, about −573°. That is probably not
     what was meant.
   - The camera setup uses inline `0.2f` (default tilt) and `6f` (distance).
5. **`MOVE_SPEED = 20`** means 20 m/s if 1 unit = 1 m. A sprinting human does about 7 m/s.
   This matters once physics and collisions arrive.
6. **Asset loading** goes through a `FileLocator` relative to the module root, which won't
   work from a packaged jar. Assets in `src/main/resources` are already on the classpath, so
   the default locator is enough.
7. `jme3-android-native` looks unnecessary for a desktop-only game.

## 2. Adding rocks, crates and collectible objects

1. **Add a physics library.** Use [Minie](https://github.com/stephengold/Minie), the
   community-maintained Bullet integration. It is generally preferred over the bundled
   `jme3-jbullet`, and the Minie 9.x line is built against jme3-core 3.8.1-stable, so it
   matches this project's engine version. Add `com.github.stephengold:Minie` to `pom.xml`
   and check [Maven Central](https://central.sonatype.com/artifact/com.github.stephengold/Minie)
   for the exact latest 9.x version. Minie replaces `jme3-bullet`; do not add both.
2. **Create a `PhysicsState`** that attaches a `BulletAppState`. Call
   `bulletAppState.setDebugEnabled(true)` while developing so collision shapes are drawn as
   wireframes. That is the easiest way to confirm collisions are working.
3. **Make the ground solid.** Give it a static `RigidBodyControl` (mass 0). A
   `PlaneCollisionShape` or a thin box works better than the quad's mesh.
4. **Rocks (static obstacles):** load or build the rock, then add
   `new RigidBodyControl(CollisionShapeFactory.createMeshShape(rock), 0f)`.
5. **Crates and boulders you can push:** use mass > 0 with a box or hull shape
   (`CollisionShapeFactory.createDynamicMeshShape`). Moving mesh shapes are slow and behave
   badly in Bullet.
6. **Make the player physical.** Replace `character.move(...)` with a
   `BetterCharacterControl`:
   - `setWalkDirection(walk.mult(speed))` handles movement.
   - `jump()` gives a real jump, with the jump animation playing on top.
   - `isOnGround()` tells you when the jump has ended, instead of counting down a timer.
7. **Collectibles:** use a `GhostControl`, which detects overlaps without blocking movement.
   - Add a small custom `Control` that makes the item spin and bob.
   - Each frame, check `ghost.getOverlappingObjects()` for the player.
   - On contact, remove the item, play a pickup animation or sound, and increment a counter.

   The pickup decision ("is the player within range?") can be a small package-private
   `/* default */` method covered by a unit test, which fits the working methodology.

Useful references: [Physics](https://wiki.jmonkeyengine.org/docs/3.9/physics/physics.html),
[Walking Character](https://wiki.jmonkeyengine.org/docs/3.9/physics/control/walking_character.html),
[Bullet Pitfalls](https://wiki.jmonkeyengine.org/docs/3.9/physics/bullet_pitfalls.html),
[Hello Physics](https://wiki.jmonkeyengine.org/docs/3.9/tutorials/beginner/hello_physics.html),
[Minie tutorials](https://stephengold.github.io/Minie/minie/overview.html).

## 3. Getting the 3D models

### What Claude can generate

- **Procedural rocks in code:** an icosphere with each vertex pushed in or out by noise,
  then a flat-shaded stone material. A different random seed per rock gives endless variety
  with no asset files.
- **Simple `.glb` files from a script:** crates, coins, gems, pillars and low-poly rocks,
  written with Python (trimesh) or a headless Blender script and dropped into
  `assets/Models/`.

### What needs other sources

Detailed sculpted or textured art, and rigged, animated characters:

- **Free asset packs (CC0):** [Kenney](https://kenney.nl/assets),
  [Quaternius](https://quaternius.com) and [Poly Haven](https://polyhaven.com/models),
  all available in glTF.
- **AI generators:** [Meshy](https://www.meshy.ai), already used for the humanoid.
- **Blender:** export as glTF (`.glb`) with +Y up, apply scale, and keep 1 unit = 1 metre.
  See [Blender glTF export](https://wiki.jmonkeyengine.org/docs/3.9/tutorials/how-to/modeling/blender/blender_gltf.html).

### Workflow for any model

1. Get or make the `.glb`.
2. Check its scale and orientation in Blender.
3. Put it under `src/main/resources/assets/Models/<Category>/`.
4. Load it with `assetManager.loadModel("Models/<Category>/<name>.glb")`.
5. Give it a simple collision shape (box, sphere or hull) rather than its detailed mesh.
6. Check the shape fits using the physics debug view.

## 4. Suggested next step

On a feature branch: add Minie, split `Gamebase` into app states, scatter procedural rocks
and pushable crates, and add spinning collectible coins, with unit tests and
`CI=true mvn -B verify` passing before each commit.
