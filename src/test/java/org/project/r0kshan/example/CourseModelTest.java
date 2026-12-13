package org.project.r0kshan.example;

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
import org.project.r0kshan.interactables.InteractableKind;

/** Checks that every interactable type gets the right kind of body from its model. */
public class CourseModelTest extends TestCase {
  private AssetManager assets;

  @Override
  protected void setUp() {
    NativeLibraryLoader.loadNativeLibrary("bulletjme", true);
    assets = TestAssets.create();
  }

  private Optional<RigidBodyControl> bodyOf(final CourseModel type) {
    final Spatial model = assets.loadModel(type.getAssetPath());
    model.updateGeometricState();
    return type.createBody(model);
  }

  public void testDynamicPropsGetAMovingBodyWithoutMeshShape() {
    for (final CourseModel type : CourseModel.values()) {
      if (type.getKind() == InteractableKind.DYNAMIC) {
        final RigidBodyControl body = bodyOf(type).orElseThrow();
        assertTrue(type + " moves", body.isDynamic());
        final CollisionShape shape = body.getCollisionShape();
        assertFalse(type + " shape " + shape, shape instanceof MeshCollisionShape
            || shape instanceof CompoundCollisionShape);
      }
    }
  }

  public void testStaticPropsGetAStaticBody() {
    for (final CourseModel type : CourseModel.values()) {
      final InteractableKind kind = type.getKind();
      if (kind != InteractableKind.DYNAMIC && kind != InteractableKind.COLLECTIBLE) {
        assertTrue(type + " is static", bodyOf(type).orElseThrow().isStatic());
      }
    }
  }

  public void testCollectiblesHaveNoBody() {
    assertTrue(bodyOf(CourseModel.COIN).isEmpty());
    assertTrue(bodyOf(CourseModel.GEM).isEmpty());
  }

  public void testOnlyTheBallBounces() {
    for (final CourseModel type : CourseModel.values()) {
      bodyOf(type).ifPresent(body ->
          assertEquals(type + " bounces", type == CourseModel.BALL,
              body.getRestitution() > 0));
    }
  }

  public void testStaticOriginSitsAtTheBaseAndOthersAtTheCentre() {
    assertEquals(2f, InteractableKind.STATIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, InteractableKind.DYNAMIC.originHeight(2f, 0.5f), 0f);
    assertEquals(2.5f, InteractableKind.COLLECTIBLE.originHeight(2f, 0.5f), 0f);
  }
}
