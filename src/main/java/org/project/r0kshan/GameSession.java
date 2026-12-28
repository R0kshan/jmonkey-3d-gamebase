package org.project.r0kshan;

import com.jme3.anim.SkinningControl;
import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.control.PhysicsControl;
import com.jme3.math.Vector3f;
import com.jme3.scene.control.AbstractControl;
import com.jme3.system.AppSettings;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.project.r0kshan.audio.Sound;
import org.project.r0kshan.audio.SoundState;
import org.project.r0kshan.input.Subscription;
import org.project.r0kshan.interactables.InteractableLayout;
import org.project.r0kshan.interactables.InteractablesState;
import org.project.r0kshan.interaction.InteractionState;
import org.project.r0kshan.landscape.LandscapeShape;
import org.project.r0kshan.landscape.LandscapeState;
import org.project.r0kshan.player.PlayerState;
import org.project.r0kshan.save.SaveGame;
import org.project.r0kshan.state.GameAppState;

/**
 * One game being played: the world and its landscape, the player, the interactables and what the
 * player can interact with. Needs the game's controls. Disabling it pauses the game where it
 * stands; detaching it ends the game.
 */
public final class GameSession extends GameAppState {
  private static final SecureRandom WORLDS = new SecureRandom();

  private final AppSettings settings;
  private final Vector3f startFeet;
  private final Vector3f startFacing;
  private final Set<Integer> startCollected;
  private final long world;
  private final List<AbstractControl> frozen = new ArrayList<>();
  private List<AppState> parts = List.of();
  private BulletAppState physics;
  private PlayerState player;
  private InteractablesState interactables;
  private InteractionState interactions;
  private Subscription interacting;

  private GameSession(final AppSettings settings, final SaveGame start) {
    super();
    this.settings = settings;
    this.startFeet = start.feet();
    this.startFacing = start.facing();
    this.startCollected = start.collected();
    this.world = start.world();
  }

  /** A game from the beginning, in a new world. */
  public static GameSession newGame(final AppSettings settings) {
    return newGame(settings, WORLDS.nextLong());
  }

  /** A game from the beginning, in the world of this seed. */
  public static GameSession newGame(final AppSettings settings, final long world) {
    return new GameSession(settings,
        SaveGame.from(Vector3f.ZERO, Vector3f.UNIT_Z, Set.of(), world));
  }

  /** A game carrying on from a save. */
  public static GameSession fromSave(final AppSettings settings, final SaveGame save) {
    return new GameSession(settings, save);
  }

  /** The game as it stands, to save. */
  public SaveGame snapshot() {
    return SaveGame.from(player.getFeet(), player.getFacing(), interactables.getCollected(),
        world);
  }

  @Override
  protected void initialize(final Application app) {
    physics = new BulletAppState();
    player = new PlayerState(settings, startFeet, startFacing);
    interactables = new InteractablesState(InteractableLayout.testArea(), player::getFeet,
        this::pickedUp, startCollected);
    final GameControls controls = getState(GameControls.class, true);
    interactions = new InteractionState(player::getFeet, player::getFacing,
        () -> controls.getBindings().describe(GameAction.INTERACT,
            app.getInputManager()::getKeyName));
    interacting = controls.onPress(GameAction.INTERACT, interactions::interact);
    parts = List.of(physics, new PhysicsWorldState(),
        new LandscapeState(LandscapeShape.defaults(world), settings, startFeet),
        new SceneState(settings),
        player,
        interactables, interactions);
    parts.forEach(getStateManager()::attach);
  }

  private void pickedUp() {
    player.playPickUp();
    SoundState.play(getStateManager(), Sound.PICKUP);
  }

  @Override
  protected void cleanup(final Application app) {
    interacting.cancel();
    for (int index = parts.size() - 1; index >= 0; index--) {
      getStateManager().detach(parts.get(index));
    }
  }

  @Override
  protected void onEnable() {
    frozen.forEach(control -> control.setEnabled(true));
    frozen.clear();
    physics.setEnabled(true);
    player.setEnabled(true);
    interactions.setEnabled(true);
  }

  @Override
  protected void onDisable() {
    interactions.setEnabled(false);
    player.setEnabled(false);
    physics.setEnabled(false);
    rootNode().depthFirstTraversal(spatial -> {
      for (int index = 0; index < spatial.getNumControls(); index++) {
        if (spatial.getControl(index) instanceof AbstractControl control && control.isEnabled()
            && !(control instanceof PhysicsControl) && !(control instanceof SkinningControl)) {
          control.setEnabled(false);
          frozen.add(control);
        }
      }
    });
  }
}
