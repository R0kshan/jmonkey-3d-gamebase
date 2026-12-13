package org.project.r0kshan.example;

import org.project.r0kshan.interactables.InteractableKind;
import org.project.r0kshan.interactables.InteractableType;
import org.project.r0kshan.interactables.ShapeKind;

/**
 * The example's test interactables in {@code Models/Interactables}, with how each one behaves in
 * the world.
 */
@SuppressWarnings("PMD.DataClass") // A catalogue of models: data is all it holds
public enum CourseModel implements InteractableType {
  BALL("Ball", ShapeKind.SPHERE, 0.5f, Bounce.HIGH),
  BARREL("Barrel", ShapeKind.CYLINDER, 30f, Bounce.NONE),
  BOULDER("Boulder", ShapeKind.HULL, 200f, Bounce.NONE),
  BRICK("Brick", ShapeKind.BOX, 2f, Bounce.NONE),
  CRATE("Crate", ShapeKind.BOX, 20f, Bounce.NONE),
  PLANK("Plank", ShapeKind.BOX, 10f, Bounce.NONE),
  COIN("Coin", InteractableKind.COLLECTIBLE),
  GEM("Gem", InteractableKind.COLLECTIBLE),
  PILLAR("Pillar", InteractableKind.STATIC),
  RAMP("Ramp", InteractableKind.STATIC),
  RAMP_STEEP("RampSteep", InteractableKind.STATIC),
  ROCK_SMALL("RockSmall", InteractableKind.STATIC),
  ROCK_MEDIUM("RockMedium", InteractableKind.STATIC),
  ROCK_LARGE("RockLarge", InteractableKind.STATIC),
  STAIRS("Stairs", InteractableKind.STATIC),
  STAIRS_TALL("StairsTall", InteractableKind.STATIC),
  WALL("Wall", InteractableKind.STATIC),
  CLIMB_BLOCK_LOW("ClimbBlockLow", InteractableKind.CLIMBABLE),
  CLIMB_BLOCK("ClimbBlock", InteractableKind.CLIMBABLE),
  LEDGE_WALL("LedgeWall", InteractableKind.CLIMBABLE),
  CLIMB_TOWER("ClimbTower", InteractableKind.CLIMBABLE),
  ROCK_WALL("RockWall", InteractableKind.CLIMBING_WALL);

  private static final String MODELS_FOLDER = "Models/Interactables/";
  private static final String MODEL_EXTENSION = ".glb";

  private final String modelName;
  private final InteractableKind kind;
  private final ShapeKind shape;
  private final float mass;
  private final float restitution;

  CourseModel(final String modelName, final ShapeKind shape, final float mass,
      final Bounce bounce) {
    this(modelName, InteractableKind.DYNAMIC, shape, mass, bounce.restitution);
  }

  CourseModel(final String modelName, final InteractableKind kind) {
    this(modelName, kind, ShapeKind.MESH, 0f, Bounce.NONE.restitution);
  }

  CourseModel(final String modelName, final InteractableKind kind, final ShapeKind shape,
      final float mass, final float restitution) {
    this.modelName = modelName;
    this.kind = kind;
    this.shape = shape;
    this.mass = mass;
    this.restitution = restitution;
  }

  @Override
  public String getAssetPath() {
    return MODELS_FOLDER + modelName + MODEL_EXTENSION;
  }

  @Override
  public String getModelName() {
    return modelName;
  }

  @Override
  public InteractableKind getKind() {
    return kind;
  }

  @Override
  public ShapeKind getShape() {
    return shape;
  }

  @Override
  public float getMass() {
    return mass;
  }

  @Override
  public float getRestitution() {
    return restitution;
  }

  private enum Bounce {
    NONE(0f),
    HIGH(0.8f);

    private final float restitution;

    Bounce(final float restitution) {
      this.restitution = restitution;
    }
  }
}
