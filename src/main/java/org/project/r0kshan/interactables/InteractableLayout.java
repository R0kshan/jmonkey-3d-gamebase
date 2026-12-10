package org.project.r0kshan.interactables;

import static org.project.r0kshan.interactables.Placement.place;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Where the physics test interactables go. */
public final class InteractableLayout {
  private static final float CRATE_HEIGHT = 1f;
  private static final float BRICK_HEIGHT = 0.2f;
  private static final float STACK_GAP = 0.02f;
  private static final int CRATE_STACK = 3;
  private static final int BRICK_TOWER = 6;
  private static final float QUARTER_TURN = 90f;
  private static final int COIN_COUNT = 5;
  private static final float COIN_HOVER = 0.5f;

  private InteractableLayout() {
    // Intentionally empty
  }

  /** The indices, in this layout, of the collectibles: what saved games count. */
  public static Set<Integer> collectibleIndices(final List<Placement> layout) {
    return IntStream.range(0, layout.size())
        .filter(index -> layout.get(index).type().getKind() == InteractableKind.COLLECTIBLE)
        .boxed().collect(Collectors.toUnmodifiableSet());
  }

  /**
   * The test course: stacks to knock over, things to push and roll, slopes and steps to climb,
   * obstacles, and collectibles.
   */
  public static List<Placement> testArea() {
    return Stream.of(stacks(), rollingAndPushing(), slopesAndSteps(), obstacles(),
            climbing(), collectibles())
        .flatMap(List::stream)
        .toList();
  }

  private static List<Placement> stacks() {
    final List<Placement> stacks = new ArrayList<>();
    for (int level = 0; level < CRATE_STACK; level++) {
      stacks.add(place(InteractableType.CRATE, 5f, 8f)
          .raisedTo(level * (CRATE_HEIGHT + STACK_GAP)));
    }
    for (int level = 0; level < BRICK_TOWER; level++) {
      stacks.add(place(InteractableType.BRICK, -5f, 8f)
          .raisedTo(level * (BRICK_HEIGHT + STACK_GAP)));
    }
    return stacks;
  }

  private static List<Placement> rollingAndPushing() {
    return List.of(
        place(InteractableType.BOULDER, 10f, -1f).raisedTo(1.1f),
        place(InteractableType.BALL, 7f, 3f),
        place(InteractableType.BALL, 7.6f, 3f),
        place(InteractableType.BALL, 8.2f, 3f),
        place(InteractableType.BARREL, -8f, 2f),
        place(InteractableType.BARREL, -8.8f, 2f),
        place(InteractableType.BARREL, -8.4f, 2.7f),
        place(InteractableType.BRICK, 8f, -8f).turnedTo(QUARTER_TURN),
        place(InteractableType.PLANK, 8f, -8f).raisedTo(BRICK_HEIGHT + STACK_GAP));
  }

  private static List<Placement> slopesAndSteps() {
    return List.of(
        place(InteractableType.RAMP, 10f, 0f),
        place(InteractableType.RAMP_STEEP, 14f, 6f),
        place(InteractableType.STAIRS, -12f, -6f),
        place(InteractableType.STAIRS_TALL, -6f, -10f));
  }

  private static List<Placement> obstacles() {
    return List.of(
        place(InteractableType.WALL, 0f, -14f),
        place(InteractableType.PILLAR, 4f, -10f),
        place(InteractableType.PILLAR, -1f, -10f),
        place(InteractableType.ROCK_SMALL, -3f, 4f),
        place(InteractableType.ROCK_MEDIUM, 12f, 12f),
        place(InteractableType.ROCK_LARGE, -15f, 12f));
  }

  private static List<Placement> climbing() {
    return List.of(
        place(InteractableType.CLIMB_BLOCK_LOW, 19f, 0f),
        place(InteractableType.CLIMB_BLOCK, 19f, -4f),
        place(InteractableType.LEDGE_WALL, 26f, -2f).turnedTo(QUARTER_TURN),
        place(InteractableType.CLIMB_TOWER, 20f, -11f),
        place(InteractableType.ROCK_WALL, 30f, 6f).turnedTo(-QUARTER_TURN));
  }

  private static List<Placement> collectibles() {
    final List<Placement> collectibles = new ArrayList<>();
    for (int index = 0; index < COIN_COUNT; index++) {
      collectibles.add(place(InteractableType.COIN, 0f, 3f + index).raisedTo(COIN_HOVER));
    }
    collectibles.add(place(InteractableType.GEM, -15f, 12f).raisedTo(2.4f));
    collectibles.add(place(InteractableType.GEM, -12f, -6.7f).raisedTo(1.3f));
    collectibles.add(place(InteractableType.GEM, 4f, -8.5f).raisedTo(COIN_HOVER));
    collectibles.add(place(InteractableType.GEM, 20f, -12.35f).raisedTo(6.2f));
    collectibles.add(place(InteractableType.GEM, 26f, -2f).raisedTo(3.4f));
    collectibles.add(place(InteractableType.GEM, 30.2f, 6f).raisedTo(6.2f));
    return collectibles;
  }
}
