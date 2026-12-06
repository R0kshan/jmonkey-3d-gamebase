package org.project.r0kshan.props;

import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.scene.Spatial;
import java.util.Optional;

/**
 * The physics test props in {@code Models/Props}, with how each one behaves in the world.
 *
 * <p>Masses are in kilograms and only matter relative to each other and to the character
 * (80 kg): a crate can be pushed, a boulder barely. See docs/PROPS.md for sizes.
 */
public enum PropType {
  BALL("Ball", ShapeKind.SPHERE, 0.5f, Bounce.HIGH),
  BARREL("Barrel", ShapeKind.CYLINDER, 30f, Bounce.NONE),
  BOULDER("Boulder", ShapeKind.HULL, 200f, Bounce.NONE),
  BRICK("Brick", ShapeKind.BOX, 2f, Bounce.NONE),
  CRATE("Crate", ShapeKind.BOX, 20f, Bounce.NONE),
  PLANK("Plank", ShapeKind.BOX, 10f, Bounce.NONE),
  COIN("Coin", PropKind.COLLECTIBLE),
  GEM("Gem", PropKind.COLLECTIBLE),
  PILLAR("Pillar", PropKind.STATIC),
  RAMP("Ramp", PropKind.STATIC),
  RAMP_STEEP("RampSteep", PropKind.STATIC),
  ROCK_SMALL("RockSmall", PropKind.STATIC),
  ROCK_MEDIUM("RockMedium", PropKind.STATIC),
  ROCK_LARGE("RockLarge", PropKind.STATIC),
  STAIRS("Stairs", PropKind.STATIC),
  STAIRS_TALL("StairsTall", PropKind.STATIC),
  WALL("Wall", PropKind.STATIC),
  // Climbable, by ledge height: climbed straight onto, grabbed standing, grabbed by jumping
  CLIMB_BLOCK_LOW("ClimbBlockLow", PropKind.CLIMBABLE),
  CLIMB_BLOCK("ClimbBlock", PropKind.CLIMBABLE),
  LEDGE_WALL("LedgeWall", PropKind.CLIMBABLE),
  CLIMB_TOWER("ClimbTower", PropKind.CLIMBABLE),
  /** A rock face with holds, climbed anywhere on its face. */
  ROCK_WALL("RockWall", PropKind.CLIMBING_WALL);

  private static final String PROPS_FOLDER = "Models/Props/";
  private static final String MODEL_EXTENSION = ".glb";

  private final String modelName;
  private final PropKind kind;
  private final ShapeKind shape;
  private final float mass;
  private final float restitution;

  /** A prop that moves: it needs a primitive or hull shape and a mass. */
  PropType(final String modelName, final ShapeKind shape, final float mass,
      final Bounce bounce) {
    this(modelName, PropKind.DYNAMIC, shape, mass, bounce.restitution);
  }

  /** A static or climbable prop (exact mesh shape), or a collectible (no body). */
  PropType(final String modelName, final PropKind kind) {
    this(modelName, kind, ShapeKind.MESH, 0f, Bounce.NONE.restitution);
  }

  PropType(final String modelName, final PropKind kind, final ShapeKind shape, final float mass,
      final float restitution) {
    this.modelName = modelName;
    this.kind = kind;
    this.shape = shape;
    this.mass = mass;
    this.restitution = restitution;
  }

  /**
   * Path of the prop's model for the asset manager.
   *
   * @return the asset path, such as {@code Models/Props/Crate.glb}
   */
  public String getAssetPath() {
    return PROPS_FOLDER + modelName + MODEL_EXTENSION;
  }

  /**
   * Name of the model file without folder or extension, also used as the spatial's name.
   *
   * @return the model name, such as {@code Crate}
   */
  public String getModelName() {
    return modelName;
  }

  /**
   * How the prop takes part in the world.
   *
   * @return the prop's kind
   */
  public PropKind getKind() {
    return kind;
  }

  /**
   * Builds the rigid body for a solid prop, from its model.
   *
   * @param model the prop's model, not yet moved, rotated or scaled, with up-to-date bounds
   * @return the body, or empty for props without one (collectibles)
   */
  public Optional<RigidBodyControl> createBody(final Spatial model) {
    Optional<RigidBodyControl> body = Optional.empty();
    if (kind.isSolid()) {
      final RigidBodyControl control = new RigidBodyControl(shape.create(model), mass);
      control.setRestitution(restitution);
      body = Optional.of(control);
    }
    return body;
  }

  /** Named restitution values, so the table above stays readable. */
  private enum Bounce {
    NONE(0f),
    HIGH(0.8f);

    private final float restitution;

    Bounce(final float restitution) {
      this.restitution = restitution;
    }
  }
}
