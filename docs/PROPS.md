# Physics test props

Low-poly models for testing physics, collision and character movement. They live in
`src/main/resources/assets/Models/Props/` and the game places them around the starting point
when it starts.

![All props](images/props.png)

Each thumbnail is framed on its own prop, so they are not to scale. Real sizes are in the table.

## Conventions

- **1 unit = 1 metre**, Y up, as everywhere else in jME.
- **Dynamic props** (meant to move) are centred on their origin. Bullet uses the origin as the
  centre of mass, so an off-centre origin makes objects tip and roll unrealistically.
- **Static props** have their origin at the centre of their base: placed at `y = 0`, they sit on
  the ground.
- Every node is unrotated and unscaled; the geometry itself has the right size and orientation.
- Materials are flat colours. jME loads glTF materials as PBR (`PBRLighting.j3md`), which looks
  darker and flatter without a `LightProbe` in the scene. Add one, or swap in `Lighting.j3md`
  materials, if they look too dark.

`PropAssetsTest` loads every prop through jME's asset manager and checks these rules and the
sizes below, so a bad re-export fails the build.

## The props

Size is x × y (up) × z, in metres. Shape and mass are set in `PropType`; the character weighs
80 kg, so it pushes crates easily and boulders barely.

| Prop | Size | Body | Shape | Mass (kg) | What it tests |
|------|------|------|-------|-----------|---------------|
| `Ball` | 0.5 × 0.5 × 0.5 | dynamic | sphere | 0.5 | Bouncing (restitution 0.8), rolling |
| `Barrel` | 0.64 × 0.9 × 0.64 | dynamic | cylinder | 30 | Toppling, rolling on its side |
| `Boulder` | ≈ 1.2 × 1.1 × 1.2 | dynamic | convex hull | 200 | Heavy rock; starts at the top of the ramp and rolls down |
| `Brick` | 0.4 × 0.2 × 0.2 | dynamic | box | 2 | Stacking towers and knocking them over |
| `Crate` | 1 × 1 × 1 | dynamic | box | 20 | Pushing, stacking, climbing onto |
| `Plank` | 2 × 0.08 × 0.3 | dynamic | box | 10 | Seesaw balanced on a brick |
| `Coin` | 0.4 × 0.4 × 0.04 | collectible | none | none | Pickup: spins, bobs, disappears when reached |
| `Gem` | 0.3 × 0.35 × 0.26 | collectible | none | none | Pickup placed where you must climb |
| `RockSmall` | ≈ 0.8 × 0.5 × 0.6 | static | mesh | 0 | Small irregular obstacle |
| `RockMedium` | ≈ 2.3 × 1.4 × 1.7 | static | mesh | 0 | Obstacle to walk around |
| `RockLarge` | ≈ 4.5 × 2.2 × 3.3 | static | mesh | 0 | Large irregular surface, a gem on top |
| `Pillar` | 0.9 × 3 × 0.9 | static | mesh | 0 | Collision against a round obstacle, camera occlusion |
| `Ramp` | 2 × 1 × 3 | static | mesh | 0 | Walkable slope, about 18° |
| `RampSteep` | 2 × 1.5 × 1.5 | static | mesh | 0 | 45° slope (see below) |
| `Stairs` | 2 × 1 × 1.75 | static | mesh | 0 | 5 steps of 0.2 m: the character climbs them |
| `StairsTall` | 2 × 2 × 2 | static | mesh | 0 | 4 steps of 0.5 m: the character is blocked |
| `Wall` | 4 × 2 × 0.3 | static | mesh | 0 | Sliding along walls, camera collision |
| `ClimbBlockLow` | 2 × 1.2 × 1.5 | climbable | mesh | 0 | Climbing straight onto a waist-high ledge |
| `ClimbBlock` | 2 × 2 × 2 | climbable | mesh | 0 | Grabbing a ledge, hanging, pulling up |
| `LedgeWall` | 8 × 3.2 × 1 | climbable | mesh | 0 | Jumping to grab, shimmying along |
| `ClimbTower` | 4 × 6 × 4 | climbable | mesh | 0 | Three 2 m tiers to climb, a gem on top |
| `RockWall` | 6 × 6 × 1.4 | climbing wall | mesh | 0 | Free climbing on a rock face with holds |

Climbable props are static, with a yellow top marking the ledge; see
[CLIMBING.md](CLIMBING.md).

Static props use their exact triangles (`CollisionShapeFactory.createMeshShape`). Moving props
use a primitive sized from the model's bounding box, or a convex hull for the boulder: Bullet
does not support triangle meshes on moving bodies. Primitives are centred on the body, which is
why moving props must be centred on their origin.

Collectibles have no physics body. `CollectibleControl` checks every frame whether the
character's waist (1 m above its feet) is within 1 m of the item.

**Known behaviour:** `BetterCharacterControl` has no slope limit, so the character runs straight
up the 45° `RampSteep` and launches off the top. The ramp is there to show it, and to test a slope
limit once one is added. Steps are climbed by the capsule's round bottom: 0.2 m steps work,
0.5 m steps block.

## In the game

`PropsState` places the course from `PropLayout.testArea()` when the game starts, a few metres
around the character, grouped by what each part tests:

- **Stacks:** three crates and a six-brick tower to run into.
- **Rolling and pushing:** the boulder on the ramp, three balls, three barrels, and a plank
  balanced on a brick as a seesaw.
- **Slopes and steps:** both ramps and both staircases.
- **Obstacles:** the wall, two pillars and the three rocks.
- **Climbing:** the five climbable props, east of the start.
- **Collectibles:** a line of five coins in front of the start, and five gems: on the large rock,
  at the top of the stairs, beside a pillar, and on top of the ledge wall, the climbing tower
  and the rock wall. A counter in the top-left corner shows how many
  have been picked up.

Press **F7** to draw every collision shape as a wireframe, which shows at a glance whether a
shape matches its model.

To move props or add more, edit `PropLayout`: each prop is one `place(type, x, z)` line, with
`.raisedTo(height)` to stack it and `.turnedTo(degrees)` to rotate it. `PropLayoutTest` checks
that every prop type is used, that everything stays on the ground and that the start point stays
clear; `PropPhysicsTest` runs the course in a real physics space for four seconds and checks that
nothing sinks through the floor, the stacks still stand and the boulder rolls down the ramp.

## Regenerating the models

The props are generated by a script rather than modelled by hand, so they can be tweaked and
re-exported consistently. With Blender 5 installed, from the repository root:

```bash
blender -b -P tools/blender/generate_props.py     # writes Models/Props/*.glb
blender -b -P tools/blender/render_preview.py     # rewrites docs/images/props.png (needs Pillow)
```

Or with Blender as a Python module (`pip install bpy Pillow`, Python 3.13):

```bash
python3 tools/blender/generate_props.py
python3 tools/blender/render_preview.py
```

Each prop is one function in `generate_props.py`; to add one, write a function that returns the
object and add it to the `PROPS` list. Then add it to `PropType` (with its shape and mass), to
`PropAssetsTest`, to the table above and, to see it in game, to `PropLayout`.
