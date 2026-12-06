package org.project.r0kshan.props;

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
 * Checks that every prop type points at a real model and gets the right kind of body.
 */
public class PropTypeTest extends TestCase {

  private AssetManager assets;

  @Override
  protected void setUp() {
    // Rigid bodies live in the native physics library; the game window loads it on start
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    assets = TestAssets.create();
  }

  private Optional<RigidBodyControl> bodyOf(final PropType type) {
    final Spatial model = assets.loadModel(type.getAssetPath());
    model.updateGeometricState();
    return type.createBody(model);
  }

  public void testEveryTypeHasItsModelOnTheClasspath() {
    for (final PropType type : PropType.values()) {
      assertNotNull(type + " model " + type.getAssetPath(),
          getClass().getResource("/assets/" + type.getAssetPath()));
    }
  }

  public void testDynamicPropsGetAMovingBodyWithoutMeshShape() {
    for (final PropType type : PropType.values()) {
      if (type.getKind() == PropKind.DYNAMIC) {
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
    for (final PropType type : PropType.values()) {
      if (type.getKind() != PropKind.DYNAMIC && type.getKind() != PropKind.COLLECTIBLE) {
        assertTrue(type + " is static", bodyOf(type).orElseThrow().isStatic());
      }
    }
  }

  public void testCollectiblesHaveNoBody() {
    assertTrue(bodyOf(PropType.COIN).isEmpty());
    assertTrue(bodyOf(PropType.GEM).isEmpty());
  }

  public void testOnlyTheBallBounces() {
    for (final PropType type : PropType.values()) {
      bodyOf(type).ifPresent(body ->
          assertEquals(type + " bounces", type == PropType.BALL, body.getRestitution() > 0));
    }
  }

  public void testStaticOriginSitsAtTheBaseAndOthersAtTheCentre() {
    assertEquals(2f, PropKind.STATIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, PropKind.DYNAMIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, PropKind.COLLECTIBLE.originHeight(2f, 0.5f), 0f);
  }
}
