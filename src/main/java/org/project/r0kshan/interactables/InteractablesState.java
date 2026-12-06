package org.project.r0kshan.interactables;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.bullet.BulletAppState;
import com.jme3.bullet.PhysicsSpace;
import com.jme3.font.BitmapText;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import java.util.List;
import java.util.function.Supplier;
import lombok.extern.log4j.Log4j2;

/**
 * Places the interactables in the world and counts the collectibles picked up, shown in a corner of
 * the screen. Needs a {@link BulletAppState} attached before it.
 */
@Log4j2
public class InteractablesState extends BaseAppState {

  private static final String HUD_FONT = "Interface/Fonts/Default.fnt";
  private static final float HUD_MARGIN = 10f;

  private final List<Placement> layout;
  private final Supplier<Vector3f> collectorLocation;
  private final Runnable onCollected;
  private final Node propsNode = new Node("Interactables");
  private BitmapText hud;
  private int collected;
  private int collectibleCount;

  /**
   * Creates the state.
   *
   * @param layout the interactables to place
   * @param collectorLocation world location of the character that picks up collectibles, at
   *     its feet
   * @param onCollected called each time the character picks something up
   */
  public InteractablesState(final List<Placement> layout,
      final Supplier<Vector3f> collectorLocation, final Runnable onCollected) {
    super();
    this.layout = List.copyOf(layout);
    this.collectorLocation = collectorLocation;
    this.onCollected = onCollected;
  }

  @Override
  protected void initialize(final Application app) {
    final AssetManager assets = app.getAssetManager();
    for (final Placement placement : layout) {
      propsNode.attachChild(createProp(assets, placement));
    }
    hud = new BitmapText(assets.loadFont(HUD_FONT));
    hud.setLocalTranslation(HUD_MARGIN, app.getCamera().getHeight() - HUD_MARGIN, 0);
    updateHud();
    log.info("Placed {} interactables", layout.size());
  }

  private Spatial createProp(final AssetManager assets, final Placement placement) {
    final Spatial interactable = InteractableFactory.create(assets, placement);
    if (placement.type().getKind() == InteractableKind.COLLECTIBLE) {
      collectibleCount++;
      interactable.addControl(new CollectibleControl(collectorLocation, this::countCollected));
    }
    return interactable;
  }

  @Override
  protected void cleanup(final Application app) {
    // Nothing to release: onDisable already took the interactables out of the scene and physics
  }

  @Override
  protected void onEnable() {
    final SimpleApplication app = (SimpleApplication) getApplication();
    app.getRootNode().attachChild(propsNode);
    app.getGuiNode().attachChild(hud);
    physicsSpace().addAll(propsNode);
  }

  @Override
  protected void onDisable() {
    // On shutdown the physics state may be cleaned up first and its space already gone
    final PhysicsSpace space = physicsSpace();
    if (space != null) {
      space.removeAll(propsNode);
    }
    propsNode.removeFromParent();
    hud.removeFromParent();
  }

  private PhysicsSpace physicsSpace() {
    return getState(BulletAppState.class, true).getPhysicsSpace();
  }

  private void countCollected() {
    collected++;
    updateHud();
    log.info("Collected {} of {}", collected, collectibleCount);
    onCollected.run();
  }

  private void updateHud() {
    hud.setText(hudText(collected, collectibleCount));
  }

  /* default */ static String hudText(final int collected, final int total) {
    return "Collected: " + collected + " / " + total;
  }
}
