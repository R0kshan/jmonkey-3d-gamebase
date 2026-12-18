package org.project.r0kshan.interactables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.asset.AssetManager;
import com.jme3.bullet.collision.shapes.CollisionShape;
import com.jme3.bullet.collision.shapes.CompoundCollisionShape;
import com.jme3.bullet.collision.shapes.MeshCollisionShape;
import com.jme3.bullet.control.RigidBodyControl;
import com.jme3.scene.Spatial;
import com.jme3.system.NativeLibraryLoader;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.TestAssets;

/** Checks that every interactable type gets the right kind of body from its model. */
public class InteractableTypeTest {
  private AssetManager assets;

  @BeforeEach
  protected void setUp() {
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    assets = TestAssets.create();
  }

  private Optional<RigidBodyControl> bodyOf(final InteractableType type) {
    final Spatial model = assets.loadModel(type.getAssetPath());
    model.updateGeometricState();
    return type.createBody(model);
  }

  @Test
  public void testDynamicPropsGetAMovingBodyWithoutMeshShape() {
    for (final InteractableType type : InteractableType.values()) {
      if (type.getKind() == InteractableKind.DYNAMIC) {
        final RigidBodyControl body = bodyOf(type).orElseThrow();
        assertTrue(body.isDynamic(), type + " moves");
        final CollisionShape shape = body.getCollisionShape();
        assertFalse(shape instanceof MeshCollisionShape
            || shape instanceof CompoundCollisionShape, type + " shape " + shape);
      }
    }
  }

  @Test
  public void testStaticPropsGetAStaticBody() {
    for (final InteractableType type : InteractableType.values()) {
      final InteractableKind kind = type.getKind();
      if (kind != InteractableKind.DYNAMIC && kind != InteractableKind.COLLECTIBLE) {
        assertTrue(bodyOf(type).orElseThrow().isStatic(), type + " is static");
      }
    }
  }

  @Test
  public void testCollectiblesHaveNoBody() {
    assertTrue(bodyOf(InteractableType.COIN).isEmpty());
    assertTrue(bodyOf(InteractableType.GEM).isEmpty());
  }

  @Test
  public void testOnlyTheBallBounces() {
    for (final InteractableType type : InteractableType.values()) {
      bodyOf(type).ifPresent(body ->
          assertEquals(type == InteractableType.BALL, body.getRestitution() > 0,
              type + " bounces"));
    }
  }

  @Test
  public void testStaticOriginSitsAtTheBaseAndOthersAtTheCentre() {
    assertEquals(2f, InteractableKind.STATIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, InteractableKind.DYNAMIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, InteractableKind.COLLECTIBLE.originHeight(2f, 0.5f), 0f);
  }
}
