# The mannequin character

A low-poly articulated mannequin in the same faceted, flat-colour style as the
[physics test interactables](INTERACTABLES.md). It replaces the previous humanoid as the player
character; the old model is still in `Models/Humanoid/`.

![Every animation, six frames each](images/mannequin.png)

In the game, from the side: idle, running while picking up a coin, sprinting, pushing the
crates, and jumping.

![The mannequin in the game](images/mannequin-in-game.png)

## The model

- `src/main/resources/assets/Models/Mannequin/Mannequin.glb`, 190 KB, 326 faces.
- 1.72 m tall, feet on the origin, facing +Z as jME characters do.
- 17 bones: `Hips`, `Spine`, `Chest`, `Neck`, `Head`, and `UpperArm`, `Forearm`, `Hand`,
  `Thigh`, `Shin`, `Foot` with `.L` and `.R` sides.
- Each body part is bound rigidly to one bone, like a wooden mannequin, so joints never stretch.
- Animations stay in place: the physics capsule moves the character, the clips only pose it.

## Animations

| Clip | Length | Loops | When the game plays it |
|------|--------|-------|------------------------|
| `Idle` | 3 s | yes | Standing still: breathing and a slow look around |
| `Run` | 0.7 s | yes | Moving |
| `Sprint` | 0.55 s | yes | Moving with Left Shift held |
| `Push` | 1.2 s | yes | Moving into a movable interactable (crate, barrel, ball, boulder...) |
| `Jump` | 1.0 s | no | Space, as long as the jump's time in the air |
| `Fall` | 0.8 s | yes | In the air for more than 0.25 s without jumping, such as off a ledge |
| `PickUp` | 0.8 s | no | Collecting a coin or gem, on the upper body only |
| `Hang` | 2 s | yes | Hanging from a ledge |
| `Shimmy` | 0.9 s | yes | Moving sideways along a ledge |
| `ClimbUp` | 1 s | no | Pulling up onto a ledge, or climbing straight onto a low one |
| `ClimbWallIdle` | 2 s | yes | Holding still on the rock wall |
| `ClimbWallUp` | 1.2 s | yes | Climbing the rock wall upwards or sideways |
| `ClimbWallDown` | 1.2 s | yes | Climbing the rock wall downwards (the climb-up moves reversed) |

`PickUp` plays on a separate animation layer that only moves the spine and everything above
it, so the legs keep running or standing while the arm reaches out.

## How the game chooses

- **`Motion`** is a snapshot of what the character is doing: moving, sprinting, pushing, and
  seconds in the air. `Motion.clip()` decides the full-body clip; `MotionTest` covers the rules.
- **`CharacterAnimationControl`**, on the character's model, reads a fresh `Motion` every frame
  and switches clips when needed. The game calls `playJump()` on Space and `playPickUp()` when
  `InteractablesState` reports a pickup.
- **Pushing** is detected by a short physics ray from the character's hands forward: it counts
  when the ray hits a moving (dynamic) body. Walls and rocks are static, so running into them
  keeps the run animation.

## Changing it

The mannequin is generated, not modelled by hand. Body parts, bones and every animation are in
`tools/blender/generate_mannequin.py`: each animation is a small function that returns bone
angles for a point in the loop, built from sine waves. Change one, then regenerate the model
and the preview from the repository root:

```bash
blender -b -P tools/blender/generate_mannequin.py
blender -b -P tools/blender/render_mannequin_preview.py
```

(or `python3` with Blender as a Python module, as in [INTERACTABLES.md](INTERACTABLES.md)).

To use another character, point `MODEL` in `PlayerState` at it and give its clips the names in
`CharacterClip`. Missing clips are skipped rather than failing, and pick-ups need a joint named
`Spine` for the upper-body layer. Free CC0 low-poly characters with matching animations exist,
for example the Quaternius packs; Mixamo animations can be retargeted in Blender.
