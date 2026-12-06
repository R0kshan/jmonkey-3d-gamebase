package org.project.r0kshan.interactables;

/**
 * How an interactable takes part in the world, which also decides where its model's origin sits.
 */
public enum InteractableKind {
  STATIC(false, true),
  DYNAMIC(true, true),
  COLLECTIBLE(true, false),
  CLIMBABLE(false, true),
  CLIMBING_WALL(false, true);

  private final boolean centred;
  private final boolean solid;

  InteractableKind(final boolean centred, final boolean solid) {
    this.centred = centred;
    this.solid = solid;
  }

  /**
   * Whether interactables of this kind get a rigid body that collides with the rest of the world.
   */
  public boolean isSolid() {
    return solid;
  }

  /** Whether the character can grab this interactable's ledges. */
  public boolean isClimbable() {
    return this == CLIMBABLE || this == CLIMBING_WALL;
  }

  /**
   * Height to give the model's origin so that the bottom of the interactable rests at the base
   * height.
   */
  public float originHeight(final float baseHeight, final float halfHeight) {
    return centred ? baseHeight + halfHeight : baseHeight;
  }
}
