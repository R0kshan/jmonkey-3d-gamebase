# Climbing

The character climbs like in Tomb Raider: it grabs ledges it runs or jumps into, hangs,
shimmies along them and pulls itself up. Only props marked climbable have ledges; they have a
yellow top so players can see what to grab.

![Climbing in the game](images/climbing-in-game.png)

## Controls

| Situation | Key | What happens |
|-----------|-----|--------------|
| Running into a waist-high ledge (0.5 to 1.3 m) | movement | Climbs straight onto it |
| Running into a head-high ledge (1.3 to 2.3 m above the feet) | movement | Grabs it and hangs |
| Higher ledges | Space, then keep moving into the wall | Grabs it at the top of the jump |
| Hanging | A / D | Shimmies left or right; stops at the end of the ledge |
| Hanging | Space | Pulls up onto the ledge, if there is room to stand |
| Hanging | S | Lets go |

A jump reaches about 1.2 m, so the highest ledge the character can grab is about 3.5 m above
the ground.

## The climbing props

| Prop | Size (m) | Ledge height | Tests |
|------|----------|--------------|-------|
| `ClimbBlockLow` | 2 × 1.2 × 1.5 | 1.2 m | Climbing straight on |
| `ClimbBlock` | 2 × 2 × 2 | 2 m | Grabbing from the ground, hanging, pulling up |
| `LedgeWall` | 8 × 3.2 × 1 | 3.2 m | Jumping to grab, shimmying 8 m, walking along the top |
| `ClimbTower` | 4 × 6 × 4 | 2, 4 and 6 m | Climbing tier after tier; a gem waits on top |

They stand east of the start (x = 19 to 26), with a second gem on top of the ledge wall. Any
other prop can be made climbable by giving it the `CLIMBABLE` kind in `PropType`.

## How it works

- **`LedgeFinder`** probes with two physics rays, as action games do: one straight down just in
  front of the character finds a flat top within reach, then one forward just under that top
  finds the wall face and its direction. Both only count objects marked by `Climbable`.
- **`LedgeReach`** sorts a ledge by its height above the feet: a step, climb straight on, grab,
  or out of reach.
- **`ClimbControl`**, on the character after its `BetterCharacterControl`, runs the phases in
  `ClimbPhase`. On a grab it takes the character out of the physics simulation and moves the
  model itself: to the hanging position, along the ledge, then over the edge along `ClimbPath`
  (rising first, then forward, so the body never cuts through the ledge). On top, or when
  letting go, it hands the character back to physics.
- **Animations:** `Hang`, `Shimmy` and `ClimbUp` were added to the mannequin; `Motion` picks
  them from the climb phase, over any other clip.
- **Friction:** the character's friction is now zero except when standing still on the
  ground. With friction, running into a wall pinned the character to it and killed jumps up to
  ledges; the character control steers by velocity, so friction only matters for standing still
  on slopes.

`ClimbControlTest` climbs the real props in a physics space: grab and pull up, climb straight
onto the low block, jump to the ledge wall, shimmy to its end and let go, and check that an
ordinary wall is not climbable.

## Not done yet

- Climbing around corners, or from one ledge to another above it while hanging.
- Grabbing ledges while falling without holding a movement key.
- A ledge must have room to stand on top (1.8 m clear); otherwise the character can hang and
  shimmy but not pull up.
