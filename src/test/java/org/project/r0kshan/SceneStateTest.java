package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.ColorRGBA;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.system.AppSettings;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.settings.Setting;

/** The shadow setting adds, swaps and removes the sun's shadows. */
public class SceneStateTest {
  private static final int OFF = 0;
  private static final int LOW = 1;
  private static final int HIGH = 2;

  private final AppSettings settings = Setting.defaults();
  private Headless<Headless.EmptyApp> game;
  private Headless.EmptyApp app;
  private SceneState scene;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    app = game.app();
    scene = new SceneState(settings);
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  private void showScene(final int shadows) {
    Setting.SHADOWS.select(settings, shadows);
    game.run(() -> app.getStateManager().attach(scene));
    game.frames(2);
  }

  private void choose(final int shadows) {
    game.run(() -> Setting.SHADOWS.select(settings, shadows));
    game.frames(2);
  }

  private List<DirectionalLightShadowRenderer> shadowRenderers() {
    return game.call(() -> app.getViewPort().getProcessors().stream()
        .filter(DirectionalLightShadowRenderer.class::isInstance)
        .map(DirectionalLightShadowRenderer.class::cast).toList());
  }

  @Test
  public void testShadowsOnAddOneShadowRenderer() {
    showScene(HIGH);
    assertEquals(1, shadowRenderers().size());
  }

  @Test
  public void testShadowsOffAddNone() {
    showScene(OFF);
    assertEquals(0, shadowRenderers().size());
  }

  @Test
  public void testTurningShadowsOffRemovesThem() {
    showScene(HIGH);
    choose(OFF);
    assertEquals(0, shadowRenderers().size());
  }

  @Test
  public void testTurningShadowsOnAddsThem() {
    showScene(OFF);
    choose(LOW);
    assertEquals(1, shadowRenderers().size());
  }

  @Test
  public void testChangingQualitySwapsTheRenderer() {
    showScene(HIGH);
    final DirectionalLightShadowRenderer high = shadowRenderers().get(0);
    choose(LOW);
    final List<DirectionalLightShadowRenderer> now = shadowRenderers();
    assertTrue(now.size() == 1 && now.get(0) != high);
  }

  @Test
  public void testWorldCastsShadowsUnderASky() {
    showScene(HIGH);
    assertEquals(RenderQueue.ShadowMode.CastAndReceive,
        game.call(() -> app.getRootNode().getShadowMode()));
    assertNotEquals(ColorRGBA.Black, game.call(() -> app.getViewPort().getBackgroundColor()));
  }

  @Test
  public void testLeavingTheSceneTakesTheSkyAway() {
    showScene(HIGH);
    leaveScene();
    assertEquals(ColorRGBA.Black, game.call(() -> app.getViewPort().getBackgroundColor()));
  }

  private void leaveScene() {
    game.run(() -> app.getStateManager().detach(scene));
    game.frames(2);
  }

  @Test
  public void testLeavingTheSceneRemovesTheShadows() {
    showScene(HIGH);
    leaveScene();
    assertEquals(0, shadowRenderers().size());
  }

  @Test
  public void testLeavingTheSceneStopsCastingShadows() {
    showScene(HIGH);
    leaveScene();
    assertEquals(RenderQueue.ShadowMode.Off,
        game.call(() -> app.getRootNode().getShadowMode()));
  }
}
