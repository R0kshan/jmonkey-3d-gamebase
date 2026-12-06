package org.project.r0kshan;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.light.Light;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.texture.Texture;
import java.util.List;

/** The grass ground and the lights. */
public class SceneState extends BaseAppState {
  private static final float GROUND_SIZE = 100f;
  private static final float GRASS_REPEATS = 10f;
  private static final String GRASS_MATERIAL = "Materials/GrassGround.j3m";
  private static final float SUN_LEVEL = 1.2f;
  private static final float AMBIENT_LEVEL = 0.3f;
  private static final float PBR_FILL_LEVEL = 0.45f;
  private static final Vector3f SUN_FROM = new Vector3f(-0.5f, -1f, -0.5f);
  private static final Vector3f PBR_FILL_FROM = new Vector3f(0.5f, -0.6f, 0.5f);

  private Geometry ground;
  private List<Light> lights;

  /** Creates the state. */
  public SceneState() {
    super();
    // Everything is built in initialize, once the asset manager is ready
  }

  @Override
  protected void initialize(final Application app) {
    ground = createGround(app);
    lights = List.of(
        directional(SUN_FROM, SUN_LEVEL),
        new AmbientLight(ColorRGBA.White.mult(AMBIENT_LEVEL)),
        directional(PBR_FILL_FROM, PBR_FILL_LEVEL));
  }

  private static Geometry createGround(final Application app) {
    final Quad quad = new Quad(GROUND_SIZE, GROUND_SIZE);
    quad.scaleTextureCoordinates(new Vector2f(GRASS_REPEATS, GRASS_REPEATS));
    final Material grass = app.getAssetManager().loadMaterial(GRASS_MATERIAL);
    grass.getTextureParam("DiffuseMap").getTextureValue().setWrap(Texture.WrapMode.Repeat);
    final Geometry geometry = new Geometry("GrassGround", quad);
    geometry.setMaterial(grass);
    geometry.rotate(-FastMath.HALF_PI, 0, 0);
    geometry.setLocalTranslation(-GROUND_SIZE / 2, 0, GROUND_SIZE / 2);
    return geometry;
  }

  private static DirectionalLight directional(final Vector3f direction, final float brightness) {
    return new DirectionalLight(direction.normalize(), ColorRGBA.White.mult(brightness));
  }

  @Override
  protected void cleanup(final Application app) {
    // Intentionally empty
  }

  @Override
  protected void onEnable() {
    final Node root = ((SimpleApplication) getApplication()).getRootNode();
    root.attachChild(ground);
    lights.forEach(root::addLight);
  }

  @Override
  protected void onDisable() {
    final Node root = ((SimpleApplication) getApplication()).getRootNode();
    ground.removeFromParent();
    lights.forEach(root::removeLight);
  }
}
