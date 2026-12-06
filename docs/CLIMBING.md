# Climbing

The character climbs like in Tomb Raider: it grabs ledges it runs or jumps into, hangs,
shimmies along them and pulls itself up, and it climbs rock walls freely, up, down and
sideways. Only interactables marked climbable can be climbed; ledges have a yellow top, and the rock
wall has orange holds, so players can see what to grab.

![Climbing ledges in the game](images/climbing-in-game.png)

![Climbing the rock wall in the game](images/wall-climbing-in-game.png)

## Controls

| Situation | Key | What happens |
|-----------|-----|--------------|
| Running into a waist-high ledge (0.5 to 1.3 m) | movement | Climbs straight onto it |
| Running into a head-high ledge (1.3 to 2.3 m above the feet) | movement | Grabs it and hangs |
| Higher ledges | Space, then keep moving into the wall | Grabs it at the top of the jump |
| Hanging | A / D | Shimmies left or right; stops at the end of the ledge |
| Hanging | Space | Pulls up onto the ledge, if there is room to stand |
| Hanging | S | Lets go |
| Running into the rock wall | movement | Holds on to the wall |
| On the rock wall | W / S | Climbs up or down; climbing down to the ground steps off |
| On the rock wall | A / D | Climbs sideways; stops at the wall's edge |
| On the rock wall, reaching the top | W | Pulls up onto the top |
| On the rock wall | Space | Lets go and drops |

A jump reaches about 1.2 m, so the highest ledge the character can grab is about 3.5 m above
the ground.

## The climbing interactables

| Interactable | Size (m) | Ledge height | Tests |
|------|----------|--------------|-------|
| `ClimbBlockLow` | 2 × 1.2 × 1.5 | 1.2 m | Climbing straight on |
| `ClimbBlock` | 2 × 2 × 2 | 2 m | Grabbing from the ground, hanging, pulling up |
| `LedgeWall` | 8 × 3.2 × 1 | 3.2 m | Jumping to grab, shimmying 8 m, walking along the top |
| `ClimbTower` | 4 × 6 × 4 | 2, 4 and 6 m | Climbing tier after tier; a gem waits on top |
| `RockWall` | 6 × 6 × 1.4 | 6 m | Free climbing up, down and sideways, then pulling up; a gem on top |

They stand east of the start (x = 19 to 30), with gems on top of the ledge wall, the tower
and the rock wall. Any other interactable can be made climbable with the `CLIMBABLE` kind in
`InteractableType` (ledges only) or `CLIMBING_WALL` (its whole face).

## How it works

- **`LedgeFinder`** probes with two physics rays, as action games do: one straight down just in
  front of the character finds a flat top within reach, then one forward just under that top
  finds the wall face and its direction. Both only count objects marked by `Climbable`.
- **`WallFinder`** probes a climbing wall with one ray forward at hand height: the hit gives
  where to hold on, 0.4 m out from the surface, and the direction to face. Climbing moves the
  character a step and probes again, so it follows the bumps of the rock; it turns smoothly to
  follow the surface. A ray down tells when the feet reach the ground.
- **`LedgeReach`** sorts a ledge by its height above the feet: a step, climb straight on, grab,
  or out of reach.
- **`ClimbControl`**, on the character after its `BetterCharacterControl`, runs the phases in
  `ClimbPhase`. On a grab it takes the character out of the physics simulation and moves the
  model itself: to the hanging position, along the ledge, then over the edge along `ClimbPath`
  (rising first, then forward, so the body never cuts through the ledge). On top, or when
  letting go, it hands the character back to physics.
- **Animations:** `Hang`, `Shimmy`, `ClimbUp`, `ClimbWallIdle`, `ClimbWallUp` and
  `ClimbWallDown` were added to the mannequin; `Motion` picks them from the climb phase, over
  any other clip. Wall climbing moves opposite limbs together, like real climbers; climbing
  down plays the same moves backwards.
- **Friction:** the character's friction is now zero except when standing still on the
  ground. With friction, running into a wall pinned the character to it and killed jumps up to
  ledges; the character control steers by velocity, so friction only matters for standing still
  on slopes.

`ClimbControlTest` climbs the real interactables in a physics space: grab and pull up, climb straight
onto the low block, jump to the ledge wall, shimmy to its end and let go, climb the rock wall
up and down, sideways to its edge and over its top, jump off it, and check that an ordinary
wall is not climbable.

## Not done yet

- Climbing around corners, or from one ledge to another above it while hanging.
- Moving from hanging on a ledge onto a climbing wall below it, or the other way round.
- Grabbing ledges while falling without holding a movement key.
- A ledge must have room to stand on top (1.8 m clear); otherwise the character can hang and
  shimmy but not pull up.
