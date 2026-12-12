package org.project.r0kshan.interactables;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.font.BitmapText;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.interaction.InteractionControl;

/**
 * Places the interactables in the world and counts the collectibles picked up, shown in a corner of
 * the screen. Collectibles are known by their index in the layout.
 */
@Log4j2
public class InteractablesState extends BaseAppState {
  private static final String HUD_FONT = "Interface/Fonts/Default.fnt";
  private static final float HUD_MARGIN = 10f;
  private static final float PUSH_SPEED = 4f;
  private static final float PUSH_LIFT = 0.3f;

  private final List<Placement> layout;
  private final Supplier<Vector3f> collectorLocation;
  private final Runnable onCollected;
  private final Set<Integer> alreadyCollected;
  private final Set<Integer> collected = new TreeSet<>();
  private final Node node = new Node("Interactables");
  private BitmapText hud;
  private int collectibleCount;

  /** Creates the state, with the collectibles at these layout indices already picked up. */
  public InteractablesState(final List<Placement> layout,
      final Supplier<Vector3f> collectorLocation, final Runnable onCollected,
      final Set<Integer> alreadyCollected) {
    super();
    this.layout = List.copyOf(layout);
    this.collectorLocation = collectorLocation;
    this.onCollected = onCollected;
    this.alreadyCollected = Set.copyOf(alreadyCollected);
  }

  @Override
  protected void initialize(final Application app) {
    final AssetManager assets = app.getAssetManager();
    for (int index = 0; index < layout.size(); index++) {
      final Placement placement = layout.get(index);
      final boolean collectible = placement.type().getKind() == InteractableKind.COLLECTIBLE;
      if (collectible) {
        collectibleCount++;
      }
      if (collectible && alreadyCollected.contains(index)) {
        collected.add(index);
      } else {
        node.attachChild(createInteractable(assets, placement, index));
      }
    }
    hud = new BitmapText(assets.loadFont(HUD_FONT));
    updateHud();
    log.info("Placed {} interactables", layout.size());
  }

  private Spatial createInteractable(final AssetManager assets, final Placement placement,
      final int index) {
    final Spatial interactable = InteractableFactory.create(assets, placement);
    if (placement.type().getKind() == InteractableKind.COLLECTIBLE) {
      interactable.addControl(new CollectibleControl(collectorLocation,
          () -> countCollected(index)));
    } else if (placement.type().getKind() == InteractableKind.DYNAMIC) {
      final RigidBodyControl body = interactable.getControl(RigidBodyControl.class);
      interactable.addControl(new InteractionControl("Push", interaction -> body.applyImpulse(
          interaction.facing().addLocal(0, PUSH_LIFT, 0).multLocal(PUSH_SPEED * body.getMass()),
          Vector3f.ZERO)));
    }
    return interactable;
  }

  /** The layout indices of the collectibles picked up so far. */
  public Set<Integer> getCollected() {
    return Set.copyOf(collected);
  }

  @Override
  public void update(final float tpf) {
    hud.setLocalTranslation(HUD_MARGIN, getApplication().getCamera().getHeight() - HUD_MARGIN, 0);
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    final SimpleApplication app = (SimpleApplication) getApplication();
    app.getRootNode().attachChild(node);
    app.getGuiNode().attachChild(hud);
    physicsSpace().orElseThrow().addAll(node);
  }

  @Override
  protected void onDisable() {
    physicsSpace().ifPresent(space -> space.removeAll(node));
    node.removeFromParent();
    hud.removeFromParent();
  }

  /** The physics space, gone once the physics state has been detached. */
  private Optional<PhysicsSpace> physicsSpace() {
    return Optional.ofNullable(getState(BulletAppState.class))
        .map(BulletAppState::getPhysicsSpace);
  }

  private void countCollected(final int index) {
    collected.add(index);
    updateHud();
    log.info("Collected {} of {}", collected.size(), collectibleCount);
    onCollected.run();
  }

  private void updateHud() {
    hud.setText(hudText(collected.size(), collectibleCount));
  }

  /* default */ static String hudText(final int collected, final int total) {
    return "Collected: " + collected + " / " + total;
  }
}
