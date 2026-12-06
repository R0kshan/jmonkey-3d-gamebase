package org.project.r0kshan.interactables;

import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.scene.Spatial;
import java.util.Optional;

/**
 * The physics test interactables in {@code Models/Interactables}, with how each one behaves in the
 * world.
 */
public enum InteractableType {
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

  InteractableType(final String modelName, final ShapeKind shape, final float mass,
      final Bounce bounce) {
    this(modelName, InteractableKind.DYNAMIC, shape, mass, bounce.restitution);
  }

  InteractableType(final String modelName, final InteractableKind kind) {
    this(modelName, kind, ShapeKind.MESH, 0f, Bounce.NONE.restitution);
  }

  InteractableType(final String modelName, final InteractableKind kind, final ShapeKind shape,
      final float mass, final float restitution) {
    this.modelName = modelName;
    this.kind = kind;
    this.shape = shape;
    this.mass = mass;
    this.restitution = restitution;
  }

  /** Path of the interactable's model for the asset manager. */
  public String getAssetPath() {
    return MODELS_FOLDER + modelName + MODEL_EXTENSION;
  }

  /** Name of the model file without folder or extension, also used as the spatial's name. */
  public String getModelName() {
    return modelName;
  }

  /** How the interactable takes part in the world. */
  public InteractableKind getKind() {
    return kind;
  }

  /** Builds the rigid body for a solid interactable, from its model. */
  public Optional<RigidBodyControl> createBody(final Spatial model) {
    Optional<RigidBodyControl> body = Optional.empty();
    if (kind.isSolid()) {
      final RigidBodyControl control = new RigidBodyControl(shape.create(model), mass);
      control.setRestitution(restitution);
      body = Optional.of(control);
    }
    return body;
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
