package org.project.r0kshan.interactables;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Spatial;
import com.jme3.scene.control.AbstractControl;
import java.util.function.Supplier;

/**
 * Makes an interactable a pickup: it spins and bobs in place, and disappears when the collector
 * comes within reach.
 */
public class CollectibleControl extends AbstractControl {

  // Half a turn per second
  private static final float SPIN_SPEED = FastMath.PI;
  private static final float BOB_HEIGHT = 0.1f;
  // Radians of the bobbing wave per second: one bob every three seconds or so
  private static final float BOB_SPEED = 2f;
  // The collector's origin is at its feet; measure reach from about its waist instead
  private static final float WAIST_HEIGHT = 1f;
  private static final float REACH = 1f;

  private final Supplier<Vector3f> collectorLocation;
  private final Runnable onCollected;
  private float restHeight;
  private float elapsed;

  /**
   * Creates the control.
   *
   * @param collectorLocation world location of whoever picks the item up, at its feet
   * @param onCollected called once, right after the item is picked up
   */
  public CollectibleControl(final Supplier<Vector3f> collectorLocation,
      final Runnable onCollected) {
    super();
    this.collectorLocation = collectorLocation;
    this.onCollected = onCollected;
  }

  @Override
  public void setSpatial(final Spatial newSpatial) {
    super.setSpatial(newSpatial);
    if (newSpatial != null) {
      restHeight = newSpatial.getLocalTranslation().y;
    }
  }

  @Override
  protected void controlUpdate(final float tpf) {
    elapsed += tpf;
    spatial.rotate(0, SPIN_SPEED * tpf, 0);
    final Vector3f location = spatial.getLocalTranslation().clone();
    spatial.setLocalTranslation(location.setY(restHeight + bobOffset(elapsed)));

    if (isWithinReach(spatial.getWorldTranslation(), collectorLocation.get())) {
      spatial.removeFromParent();
      onCollected.run();
    }
  }

  @Override
  protected void controlRender(final RenderManager renderManager, final ViewPort viewPort) {
    // Nothing to draw: the item is a regular model
  }

  /* default */ static float bobOffset(final float seconds) {
    return BOB_HEIGHT * FastMath.sin(seconds * BOB_SPEED);
  }

  /* default */ static boolean isWithinReach(final Vector3f item, final Vector3f collectorFeet) {
    return item.distance(collectorFeet.add(0, WAIST_HEIGHT, 0)) <= REACH;
  }
}
