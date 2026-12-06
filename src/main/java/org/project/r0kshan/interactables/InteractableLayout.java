package org.project.r0kshan.interactables;

import static org.project.r0kshan.interactables.Placement.place;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Where the physics test interactables go. The character starts at the origin; every interactable
 * sits a few metres away, grouped by what it tests, all inside the 100 m grass ground.
 *
 * <p>Ramps and stairs are modelled rising towards -Z, so they climb away from the camera's
 * starting side.
 */
public final class InteractableLayout {

  private static final float CRATE_HEIGHT = 1f;
  private static final float BRICK_HEIGHT = 0.2f;
  // Stacked interactables start this far apart, so they settle instead of starting interpenetrated
  private static final float STACK_GAP = 0.02f;
  private static final int CRATE_STACK = 3;
  private static final int BRICK_TOWER = 6;
  private static final float QUARTER_TURN = 90f;
  private static final int COIN_COUNT = 5;
  private static final float COIN_HOVER = 0.5f;

  private InteractableLayout() {
    // Constants and static factories only
  }

  /**
   * The test course: stacks to knock over, things to push and roll, slopes and steps to climb,
   * obstacles, and collectibles.
   *
   * @return every placement, in no particular order
   */
  public static List<Placement> testArea() {
    return Stream.of(stacks(), rollingAndPushing(), slopesAndSteps(), obstacles(),
            climbing(), collectibles())
        .flatMap(List::stream)
        .toList();
  }

  /** Crates and bricks stacked up, to topple by running into them. */
  private static List<Placement> stacks() {
    final List<Placement> stacks = new ArrayList<>();
    for (int level = 0; level < CRATE_STACK; level++) {
      stacks.add(place(InteractableType.CRATE, 5f, 8f)
          .raisedTo(level * (CRATE_HEIGHT + STACK_GAP)));
    }
    for (int level = 0; level < BRICK_TOWER; level++) {
      // All bricks the same way round: crossed bricks rest on a small square and slide off
      stacks.add(place(InteractableType.BRICK, -5f, 8f)
          .raisedTo(level * (BRICK_HEIGHT + STACK_GAP)));
    }
    return stacks;
  }

  /** Bodies with different shapes and masses, and a seesaw. */
  private static List<Placement> rollingAndPushing() {
    return List.of(
        // Starts at the top of the ramp and rolls down it
        place(InteractableType.BOULDER, 10f, -1f).raisedTo(1.1f),
        place(InteractableType.BALL, 7f, 3f),
        place(InteractableType.BALL, 7.6f, 3f),
        place(InteractableType.BALL, 8.2f, 3f),
        place(InteractableType.BARREL, -8f, 2f),
        place(InteractableType.BARREL, -8.8f, 2f),
        place(InteractableType.BARREL, -8.4f, 2.7f),
        // A plank balanced across a brick on its narrow side
        place(InteractableType.BRICK, 8f, -8f).turnedTo(QUARTER_TURN),
        place(InteractableType.PLANK, 8f, -8f).raisedTo(BRICK_HEIGHT + STACK_GAP));
  }

  /** Slopes the character should and should not climb, and steps of two heights. */
  private static List<Placement> slopesAndSteps() {
    return List.of(
        place(InteractableType.RAMP, 10f, 0f),
        place(InteractableType.RAMP_STEEP, 14f, 6f),
        place(InteractableType.STAIRS, -12f, -6f),
        place(InteractableType.STAIRS_TALL, -6f, -10f));
  }

  /** Obstacles to walk into and around, and for the camera to get behind. */
  private static List<Placement> obstacles() {
    return List.of(
        place(InteractableType.WALL, 0f, -14f),
        place(InteractableType.PILLAR, 4f, -10f),
        place(InteractableType.PILLAR, -1f, -10f),
        place(InteractableType.ROCK_SMALL, -3f, 4f),
        place(InteractableType.ROCK_MEDIUM, 12f, 12f),
        place(InteractableType.ROCK_LARGE, -15f, 12f));
  }

  /**
   * Blocks to climb, east of the start: one to climb straight onto, one to grab, a long wall
   * to jump to and shimmy along, and a three-tier tower.
   */
  private static List<Placement> climbing() {
    return List.of(
        place(InteractableType.CLIMB_BLOCK_LOW, 19f, 0f),
        place(InteractableType.CLIMB_BLOCK, 19f, -4f),
        // Turned so it runs north-south, facing the start
        place(InteractableType.LEDGE_WALL, 26f, -2f).turnedTo(QUARTER_TURN),
        // Its tiers face +Z, towards the other blocks
        place(InteractableType.CLIMB_TOWER, 20f, -11f),
        // Its holds face west, towards the start
        place(InteractableType.ROCK_WALL, 30f, 6f).turnedTo(-QUARTER_TURN));
  }

  /** A line of coins to run through, and gems to reach by climbing. */
  private static List<Placement> collectibles() {
    final List<Placement> collectibles = new ArrayList<>();
    for (int index = 0; index < COIN_COUNT; index++) {
      collectibles.add(place(InteractableType.COIN, 0f, 3f + index).raisedTo(COIN_HOVER));
    }
    // On top of the large rock, at the top of the stairs, and beside a pillar
    collectibles.add(place(InteractableType.GEM, -15f, 12f).raisedTo(2.4f));
    collectibles.add(place(InteractableType.GEM, -12f, -6.7f).raisedTo(1.3f));
    collectibles.add(place(InteractableType.GEM, 4f, -8.5f).raisedTo(COIN_HOVER));
    // On top of the climbing tower and of the ledge wall
    collectibles.add(place(InteractableType.GEM, 20f, -12.35f).raisedTo(6.2f));
    collectibles.add(place(InteractableType.GEM, 26f, -2f).raisedTo(3.4f));
    // On top of the rock wall
    collectibles.add(place(InteractableType.GEM, 30.2f, 6f).raisedTo(6.2f));
    return collectibles;
  }
}
