package org.project.r0kshan.props;

/**
 * How a prop takes part in the world, which also decides where its model's origin sits.
 */
public enum PropKind {
  /** Never moves; other bodies collide with it. Origin at the centre of its base. */
  STATIC(false, true),
  /** Moved by gravity, collisions and the character. Origin at its centre of mass. */
  DYNAMIC(true, true),
  /** Picked up by walking into it; no physics body. Origin at its centre. */
  COLLECTIBLE(true, false),
  /** Static, and the character can grab its top edges and climb onto it. */
  CLIMBABLE(false, true),
  /** Static, and the character can climb its whole face as well as its top edges. */
  CLIMBING_WALL(false, true);

  private final boolean centred;
  private final boolean solid;

  PropKind(final boolean centred, final boolean solid) {
    this.centred = centred;
    this.solid = solid;
  }

  /**
   * Whether props of this kind get a rigid body that collides with the rest of the world.
   *
   * @return true for static and dynamic props
   */
  public boolean isSolid() {
    return solid;
  }

  /**
   * Whether the character can grab this prop's ledges.
   *
   * @return true for climbable props and climbing walls
   */
  public boolean isClimbable() {
    return this == CLIMBABLE || this == CLIMBING_WALL;
  }

  /**
   * Height to give the model's origin so that the bottom of the prop rests at the base height.
   *
   * @param baseHeight height of the bottom of the prop
   * @param halfHeight half of the model's height
   * @return the height of the model's origin
   */
  public float originHeight(final float baseHeight, final float halfHeight) {
    return centred ? baseHeight + halfHeight : baseHeight;
  }
}
