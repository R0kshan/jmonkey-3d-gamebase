package org.project.r0kshan.climb;

import org.project.r0kshan.interactables.InteractableKind;
import org.project.r0kshan.interactables.InteractableType;

/** The example's climbing models, and a plain wall, to climb in tests. */
public enum ClimbTestModel implements InteractableType {
  CLIMB_BLOCK_LOW("ClimbBlockLow", InteractableKind.CLIMBABLE),
  CLIMB_BLOCK("ClimbBlock", InteractableKind.CLIMBABLE),
  LEDGE_WALL("LedgeWall", InteractableKind.CLIMBABLE),
  ROCK_WALL("RockWall", InteractableKind.CLIMBING_WALL),
  WALL("Wall", InteractableKind.STATIC);

  private final String modelName;
  private final InteractableKind kind;

  ClimbTestModel(final String modelName, final InteractableKind kind) {
    this.modelName = modelName;
    this.kind = kind;
  }

  @Override
  public String getModelName() {
    return modelName;
  }

  @Override
  public String getAssetPath() {
    return "Models/Interactables/" + modelName + ".glb";
  }

  @Override
  public InteractableKind getKind() {
    return kind;
  }
}
