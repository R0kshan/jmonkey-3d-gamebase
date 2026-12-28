package org.project.r0kshan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.bullet.BulletAppState;
import com.jme3.font.BitmapText;
import com.jme3.input.KeyInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.interactables.CollectibleControl;
import org.project.r0kshan.interactables.InteractableKind;
import org.project.r0kshan.interactables.InteractableLayout;
import org.project.r0kshan.interactables.InteractableType;
import org.project.r0kshan.interactables.Placement;
import org.project.r0kshan.interaction.InteractionControl;
import org.project.r0kshan.player.PlayerState;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.save.TempSaves;
import org.project.r0kshan.settings.Setting;

/** Plays real games without a window: what a save records, and what loading one restores. */
public class GameSessionTest {
  private static final float STANDING_STILL = 0.01f;
  private static final int SETTLE_FRAMES = 5;
  private static final float CLOSE = 0.05f;
  private static final SaveGame SAVED = new SaveGame(3f, 0f, -2f, -1f, 0f, Set.of(), 7L);

  private Headless<Headless.EmptyApp> game;
  private Headless.EmptyApp app;
  private GameSession session;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    app = game.app();
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  private void play(final GameSession started) {
    session = started;
    game.run(() -> app.getStateManager().attach(started));
    game.frames(SETTLE_FRAMES);
  }

  private SaveGame snapshot() {
    return game.call(session::snapshot);
  }

  private static List<Integer> collectibleIndices() {
    final List<Placement> layout = InteractableLayout.testArea();
    return IntStream.range(0, layout.size())
        .filter(index -> layout.get(index).type().getKind() == InteractableKind.COLLECTIBLE)
        .boxed().toList();
  }

  private SaveGame savedWithCollected(final Set<Integer> collected) {
    return new SaveGame(SAVED.feetX(), SAVED.feetY(), SAVED.feetZ(), SAVED.facingX(),
        SAVED.facingZ(), collected, SAVED.world());
  }

  private List<CollectibleControl> collectiblesInWorld() {
    return game.call(() -> {
      final List<CollectibleControl> found = new ArrayList<>();
      app.getRootNode().depthFirstTraversal(spatial -> {
        final CollectibleControl control = spatial.getControl(CollectibleControl.class);
        if (control != null) {
          found.add(control);
        }
      });
      return found;
    });
  }

  private String hud() {
    return game.call(() -> app.getGuiNode().getChildren().stream()
        .filter(BitmapText.class::isInstance).map(text -> ((BitmapText) text).getText())
        .filter(text -> text.startsWith("Collected")).findFirst().orElse(""));
  }

  private static void assertClose(final Vector3f expected, final Vector3f actual) {
    assertTrue(expected.distance(actual) < CLOSE, "expected " + expected + " but was " + actual);
  }

  @Test
  public void testNewGameStartsAtTheOrigin() {
    play(GameSession.newGame(Setting.defaults()));
    assertClose(Vector3f.ZERO, snapshot().feet());
  }

  @Test
  public void testNewGameFacesForward() {
    play(GameSession.newGame(Setting.defaults()));
    assertClose(Vector3f.UNIT_Z, snapshot().facing());
  }

  @Test
  public void testNewGameHasNothingCollected() {
    play(GameSession.newGame(Setting.defaults()));
    assertEquals(Set.of(), snapshot().collected());
  }

  @Test
  public void testLoadingPutsThePlayerWhereTheySaved() {
    play(GameSession.fromSave(Setting.defaults(), SAVED));
    assertClose(SAVED.feet(), snapshot().feet());
  }

  @Test
  public void testLoadingTurnsThePlayerTheWayTheyFaced() {
    play(GameSession.fromSave(Setting.defaults(), SAVED));
    assertClose(SAVED.facing(), snapshot().facing());
  }

  @Test
  public void testLoadingKeepsTheCollectedItems() {
    final Set<Integer> collected = Set.copyOf(collectibleIndices().subList(0, 2));
    play(GameSession.fromSave(Setting.defaults(), savedWithCollected(collected)));
    assertEquals(collected, snapshot().collected());
  }

  @Test
  public void testCollectedItemsAreNotPlacedAgain() {
    final List<Integer> collectibles = collectibleIndices();
    play(GameSession.fromSave(Setting.defaults(),
        savedWithCollected(Set.copyOf(collectibles.subList(0, 2)))));
    assertEquals(collectibles.size() - 2, collectiblesInWorld().size());
  }

  @Test
  public void testCounterResumesFromTheSave() {
    final List<Integer> collectibles = collectibleIndices();
    play(GameSession.fromSave(Setting.defaults(),
        savedWithCollected(Set.copyOf(collectibles.subList(0, 3)))));
    assertEquals("Collected: 3 / " + collectibles.size(), hud());
  }

  @Test
  public void testSaveWithUnknownItemsKeepsOnlyRealCollectibles() {
    final int notCollectible = IntStream.range(0, InteractableLayout.testArea().size())
        .filter(index -> !collectibleIndices().contains(index)).findFirst().orElseThrow();
    play(GameSession.fromSave(Setting.defaults(),
        savedWithCollected(Set.of(notCollectible, 9999))));
    assertEquals(Set.of(), snapshot().collected());
  }

  @Test
  public void testSavedFileLoadsBackTheSameGame() throws IOException {
    final TempSaves temp = new TempSaves();
    try {
      final Set<Integer> collected = collectibleIndices().stream().limit(4)
          .collect(Collectors.toSet());
      play(GameSession.fromSave(Setting.defaults(), savedWithCollected(collected)));
      final int slot = temp.slots().saveNew(snapshot()).number();
      final SaveGame loaded = temp.slots().load(slot).orElseThrow().game();
      game.run(() -> app.getStateManager().detach(session));
      play(GameSession.fromSave(Setting.defaults(), loaded));
      assertSameGame(loaded, snapshot());
    } finally {
      temp.delete();
    }
  }

  @Test
  public void testPausingStopsPhysicsAndThePlayer() {
    play(GameSession.newGame(Setting.defaults()));
    game.run(() -> session.setEnabled(false));
    assertFalse(game.call(() -> app.getStateManager().getState(BulletAppState.class).isEnabled()
        || app.getStateManager().getState(PlayerState.class).isEnabled()));
  }

  @Test
  public void testPausingFreezesTheCollectibles() {
    play(GameSession.newGame(Setting.defaults()));
    game.run(() -> session.setEnabled(false));
    final Spatial coin = collectiblesInWorld().get(0).getSpatial();
    final float before = game.call(() -> coin.getLocalTranslation().y);
    game.frames(SETTLE_FRAMES);
    assertEquals(before, game.call(() -> coin.getLocalTranslation().y), 0f);
  }

  @Test
  public void testResumingRestartsPhysicsAndThePlayer() {
    play(GameSession.newGame(Setting.defaults()));
    game.run(() -> session.setEnabled(false));
    game.run(() -> session.setEnabled(true));
    assertTrue(game.call(() -> app.getStateManager().getState(BulletAppState.class).isEnabled()
        && app.getStateManager().getState(PlayerState.class).isEnabled()));
  }

  @Test
  public void testResumingRestartsTheCollectibles() {
    play(GameSession.newGame(Setting.defaults()));
    game.run(() -> session.setEnabled(false));
    game.run(() -> session.setEnabled(true));
    final List<CollectibleControl> collectibles = collectiblesInWorld();
    assertTrue(game.call(() -> collectibles.stream().allMatch(CollectibleControl::isEnabled)));
  }

  private static Placement ballAt(final float x, final float z) {
    return InteractableLayout.testArea().stream()
        .filter(placement -> placement.type() == InteractableType.BALL
            && placement.positionX() == x && placement.positionZ() == z)
        .findFirst().orElseThrow();
  }

  private Spatial spatialAt(final Placement placement) {
    return game.call(() -> {
      final List<Spatial> found = new ArrayList<>();
      app.getRootNode().depthFirstTraversal(spatial -> {
        if (spatial.getControl(InteractionControl.class) != null
            && spatial.getWorldTranslation().distance(new Vector3f(placement.positionX(),
                spatial.getWorldTranslation().y, placement.positionZ())) < 0.05f) {
          found.add(spatial);
        }
      });
      return found.get(0);
    });
  }

  private void standInFrontOfTheBall() {
    final Placement ball = ballAt(8.2f, 3f);
    play(GameSession.fromSave(Setting.defaults(),
        new SaveGame(ball.positionX(), 0f, ball.positionZ() - 1.6f, 0f, 1f, Set.of(),
            SAVED.world())));
  }

  @Test
  public void testFacingABallPromptsToPushIt() {
    standInFrontOfTheBall();
    assertEquals("E  /  X   Push", game.call(() -> app.getGuiNode().getChildren().stream()
        .filter(BitmapText.class::isInstance).map(text -> ((BitmapText) text).getText())
        .filter(text -> text.endsWith("Push")).findFirst().orElse("")));
  }

  @Test
  public void testInteractPushesTheBallAway() {
    standInFrontOfTheBall();
    final Spatial ball = spatialAt(ballAt(8.2f, 3f));
    final float before = game.call(() -> ball.getWorldTranslation().z);
    game.run(() -> app.controls().getRawInput().onKeyEvent(
        new KeyInputEvent(KeyInput.KEY_E, 'e', true, false)));
    game.run(() -> app.controls().getRawInput().onKeyEvent(
        new KeyInputEvent(KeyInput.KEY_E, 'e', false, false)));
    game.frames(30);
    assertTrue(game.call(() -> ball.getWorldTranslation().z) > before + 0.3f);
  }

  @Test
  public void testPausedGameIgnoresInteract() {
    standInFrontOfTheBall();
    final Spatial ball = spatialAt(ballAt(8.2f, 3f));
    final float before = game.call(() -> ball.getWorldTranslation().z);
    game.run(() -> session.setEnabled(false));
    game.run(() -> app.controls().getRawInput().onKeyEvent(
        new KeyInputEvent(KeyInput.KEY_E, 'e', true, false)));
    game.frames(30);
    assertEquals(before, game.call(() -> ball.getWorldTranslation().z), 1e-4f);
  }

  @Test
  public void testJumpButtonLiftsThePlayer() {
    play(GameSession.newGame(Setting.defaults()));
    game.frames(20);
    final float ground = snapshot().feetY();
    game.run(() -> app.controls().getRawInput().onKeyEvent(
        new KeyInputEvent(KeyInput.KEY_SPACE, ' ', true, false)));
    game.frames(10);
    assertTrue(snapshot().feetY() > ground + 0.2f);
  }

  @Test
  public void testPausedGameIgnoresJump() {
    play(GameSession.newGame(Setting.defaults()));
    game.frames(20);
    final float ground = snapshot().feetY();
    game.run(() -> session.setEnabled(false));
    game.run(() -> app.controls().getRawInput().onKeyEvent(
        new KeyInputEvent(KeyInput.KEY_SPACE, ' ', true, false)));
    game.frames(10);
    assertEquals(ground, snapshot().feetY(), 1e-3f);
  }

  @Test
  public void testEndingTheGameEmptiesTheWorld() {
    play(GameSession.newGame(Setting.defaults()));
    game.run(() -> app.getStateManager().detach(session));
    game.frames(SETTLE_FRAMES);
    assertEquals(0, (int) game.call(() -> app.getRootNode().getQuantity()));
  }

  private static void assertSameGame(final SaveGame expected, final SaveGame actual) {
    assertEquals(expected.world(), actual.world());
    assertEquals(expected.collected(), actual.collected());
    assertEquals(expected.facing(), actual.facing());
    assertTrue(expected.feet().distance(actual.feet()) < STANDING_STILL, actual.toString());
  }
}
