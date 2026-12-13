package org.project.r0kshan.character;

import junit.framework.TestCase;

public class CharacterModelTest extends TestCase {
  private final CharacterModel model = CharacterModel.from("Models/Hero.glb");

  public void testClipsGoByTheirDefaultNames() {
    assertEquals("ClimbWallIdle", model.clipName(CharacterClip.CLIMB_WALL_IDLE));
  }

  public void testAClipCanBeRenamed() {
    assertEquals("hero_run",
        model.withClip(CharacterClip.RUN, "hero_run").clipName(CharacterClip.RUN));
  }

  public void testRenamingAClipKeepsTheOthers() {
    assertEquals("Idle",
        model.withClip(CharacterClip.RUN, "hero_run").clipName(CharacterClip.IDLE));
  }

  public void testTheUpperBodyStartsAtTheSpine() {
    assertEquals("Spine", model.upperBodyRoot());
  }

  public void testTheUpperBodyRootCanChange() {
    assertEquals("Chest", model.withUpperBodyRoot("Chest").upperBodyRoot());
  }
}
