package org.project.r0kshan.landscape;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The kinds of scenery spread over the land: their models from Quaternius's Stylized Nature
 * MegaKit (CC0, in Models/Nature, copied by tools/assets/import_nature_kit.py), the scale that
 * brings the kit to the character's size, how they are spread, where they stand and what they
 * block.
 */
public enum Scenery {
  BROADLEAF_TREES(numbered("CommonTree", 5), 0.85f, new Spread(12f, 0.45f, 0.7f, 0.2f),
      new Footing(24f, 0f, 45f), Obstacle.TRUNK, 0.35f),
  PINES(numbered("Pine", 5), 0.85f, new Spread(11f, 0.4f, 0.6f, 0.2f),
      new Footing(30f, 12f, 90f), Obstacle.TRUNK, 0.3f),
  TWISTED_TREES(numbered("TwistedTree", 5), 0.6f, new Spread(45f, 0.3f, 0f, 0.15f),
      new Footing(15f, 0f, 30f), Obstacle.TRUNK, 0.7f),
  DEAD_TREES(numbered("DeadTree", 5), 0.55f, new Spread(50f, 0.3f, 0f, 0.15f),
      Footing.upTo(30f), Obstacle.TRUNK, 0.35f),
  BOULDERS(numbered("Rock_Medium", 3), 0.8f, new Spread(16f, 0.3f, 0.4f, 0.6f),
      Footing.upTo(40f), Obstacle.ROCK, 0f),
  PEBBLES(join(numbered("Pebble_Round", 5), numbered("Pebble_Square", 6)), 1.5f,
      new Spread(7f, 0.3f, 0.5f, 0.5f), Footing.upTo(40f), Obstacle.NONE, 0f),
  BUSHES(List.of("Bush_Common", "Bush_Common_Flowers"), 0.7f, new Spread(7f, 0.25f, 0.8f, 0.3f),
      Footing.upTo(26f), Obstacle.NONE, 0f),
  FERNS(List.of("Fern_1", "Plant_1_Big"), 0.35f, new Spread(8f, 0.25f, 0.8f, 0.3f),
      Footing.upTo(26f), Obstacle.NONE, 0f),
  PLANTS(List.of("Plant_1", "Plant_7", "Plant_7_Big", "Clover_1", "Clover_2"), 0.55f,
      new Spread(5f, 0.25f, 0.6f, 0.3f), Footing.upTo(28f), Obstacle.NONE, 0f),
  FLOWERS(List.of("Flower_3_Group", "Flower_4_Group"), 0.4f, new Spread(6f, 0.25f, 0.9f, 0.3f),
      new Footing(20f, 0f, 40f), Obstacle.NONE, 0f),
  GRASS(List.of("Grass_Common_Short", "Grass_Common_Tall", "Grass_Wispy_Short",
      "Grass_Wispy_Tall"), 0.6f, new Spread(2.5f, 0.75f, 0.15f, 0.35f), new Footing(26f, 0f, 55f),
      Obstacle.NONE, 0f, true),
  MUSHROOMS(List.of("Mushroom_Common", "Mushroom_Laetiporus"), 0.7f,
      new Spread(14f, 0.2f, 0.8f, 0.3f), new Footing(20f, 0f, 40f), Obstacle.NONE, 0f);

  private static final String FOLDER = "Models/Nature/";
  private static final String FORMAT = ".gltf";

  private final List<String> models;
  private final float modelScale;
  private final Spread spread;
  private final Footing footing;
  private final Obstacle obstacle;
  private final float trunkRadius;
  private final boolean inClearing;

  Scenery(final List<String> names, final float modelScale, final Spread spread,
      final Footing footing, final Obstacle obstacle, final float trunkRadius) {
    this(names, modelScale, spread, footing, obstacle, trunkRadius, false);
  }

  Scenery(final List<String> names, final float modelScale, final Spread spread,
      final Footing footing, final Obstacle obstacle, final float trunkRadius,
      final boolean inClearing) {
    this.models = names.stream().map(name -> FOLDER + name + FORMAT).toList();
    this.modelScale = modelScale;
    this.spread = spread;
    this.footing = footing;
    this.obstacle = obstacle;
    this.trunkRadius = trunkRadius;
    this.inClearing = inClearing;
  }

  /** One of its models, picked by a number between 0 included and 1 excluded. */
  public String model(final float pick) {
    return models.get((int) (pick * models.size()));
  }

  /** All of its models. */
  public List<String> getModels() {
    return List.copyOf(models);
  }

  /** The scale of one of its models, varied by a number between 0 included and 1 excluded. */
  public float scale(final float variation) {
    return modelScale * (1 + spread.sizeVariation() * (2 * variation - 1));
  }

  /** How it is spread over the land. */
  public Spread getSpread() {
    return spread;
  }

  /** Whether it can stand on ground this high and this steep, in degrees. */
  public boolean canStandOn(final float height, final float slope) {
    return footing.suits(height, slope);
  }

  /** What it blocks the player with. */
  public Obstacle getObstacle() {
    return obstacle;
  }

  /** Whether it stands in the clearing around the start too, where nothing else does. */
  public boolean fillsClearing() {
    return inClearing;
  }

  /** The radius of its trunk at its model's size, for trees. */
  public float getTrunkRadius() {
    return trunkRadius;
  }

  private static List<String> numbered(final String name, final int count) {
    return IntStream.rangeClosed(1, count).mapToObj(index -> name + "_" + index).toList();
  }

  private static List<String> join(final List<String> first, final List<String> second) {
    return Stream.concat(first.stream(), second.stream()).toList();
  }
}
