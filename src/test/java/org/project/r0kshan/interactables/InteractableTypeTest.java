package org.project.r0kshan.interactables;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.collision.shapes.CompoundCollisionShape;
import com.jme3.bullet.collision.shapes.MeshCollisionShape;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.scene.Spatial;
import com.jme3.system.NativeLibraryLoader;
import java.util.Optional;
import junit.framework.TestCase;
import org.project.r0kshan.TestAssets;

/**
 * Checks that every interactable type points at a real model and gets the right kind of body.
 */
public class InteractableTypeTest extends TestCase {

  private AssetManager assets;

  @Override
  protected void setUp() {
    // Rigid bodies live in the native physics library; the game window loads it on start
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    assets = TestAssets.create();
  }

  private Optional<RigidBodyControl> bodyOf(final InteractableType type) {
    final Spatial model = assets.loadModel(type.getAssetPath());
    model.updateGeometricState();
    return type.createBody(model);
  }

  public void testEveryTypeHasItsModelOnTheClasspath() {
    for (final InteractableType type : InteractableType.values()) {
      assertNotNull(type + " model " + type.getAssetPath(),
          getClass().getResource("/assets/" + type.getAssetPath()));
    }
  }

  public void testDynamicPropsGetAMovingBodyWithoutMeshShape() {
    for (final InteractableType type : InteractableType.values()) {
      if (type.getKind() == InteractableKind.DYNAMIC) {
        final RigidBodyControl body = bodyOf(type).orElseThrow();
        assertTrue(type + " moves", body.isDynamic());
        // Bullet does not support triangle-mesh shapes on moving bodies
        final CollisionShape shape = body.getCollisionShape();
        assertFalse(type + " shape " + shape, shape instanceof MeshCollisionShape
            || shape instanceof CompoundCollisionShape);
      }
    }
  }

  public void testStaticPropsGetAStaticBody() {
    for (final InteractableType type : InteractableType.values()) {
      final InteractableKind kind = type.getKind();
      if (kind != InteractableKind.DYNAMIC && kind != InteractableKind.COLLECTIBLE) {
        assertTrue(type + " is static", bodyOf(type).orElseThrow().isStatic());
      }
    }
  }

  public void testCollectiblesHaveNoBody() {
    assertTrue(bodyOf(InteractableType.COIN).isEmpty());
    assertTrue(bodyOf(InteractableType.GEM).isEmpty());
  }

  public void testOnlyTheBallBounces() {
    for (final InteractableType type : InteractableType.values()) {
      bodyOf(type).ifPresent(body ->
          assertEquals(type + " bounces", type == InteractableType.BALL,
              body.getRestitution() > 0));
    }
  }

  public void testStaticOriginSitsAtTheBaseAndOthersAtTheCentre() {
    assertEquals(2f, InteractableKind.STATIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, InteractableKind.DYNAMIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, InteractableKind.COLLECTIBLE.originHeight(2f, 0.5f), 0f);
  }
}
