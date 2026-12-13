package org.project.r0kshan.scene;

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
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.shadow.EdgeFilteringMode;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture;
import java.util.List;
import org.project.r0kshan.settings.Setting;

/** A textured ground, the lights, and the sun's shadows at the quality chosen in the settings. */
public class SceneState extends BaseAppState {
  private static final float GROUND_SIZE = 100f;
  private static final float TEXTURE_REPEATS = 10f;
  private static final float SUN_LEVEL = 1.2f;
  private static final float AMBIENT_LEVEL = 0.3f;
  private static final float PBR_FILL_LEVEL = 0.45f;
  private static final Vector3f SUN_FROM = new Vector3f(-0.5f, -1f, -0.5f);
  private static final Vector3f PBR_FILL_FROM = new Vector3f(0.5f, -0.6f, 0.5f);

  private static final int[] SHADOW_MAP_SIZES = {0, 1024, 2048};
  private static final int[] SHADOW_SPLITS = {0, 2, 3};

  private final AppSettings settings;
  private final String groundMaterial;
  private Geometry ground;
  private DirectionalLight sun;
  private List<Light> lights;
  private final DirectionalLightShadowRenderer[] shadowRenderers =
      new DirectionalLightShadowRenderer[SHADOW_MAP_SIZES.length];
  private int shadowQuality;

  /**
   * Creates the scene with a ground of this material, its diffuse map tiled, following the shadow
   * quality in these settings as it changes.
   */
  public SceneState(final AppSettings settings, final String groundMaterial) {
    super();
    this.settings = settings;
    this.groundMaterial = groundMaterial;
  }

  @Override
  protected void initialize(final Application app) {
    ground = createGround(app, groundMaterial);
    ground.setShadowMode(RenderQueue.ShadowMode.Receive);
    sun = directional(SUN_FROM, SUN_LEVEL);
    lights = List.of(sun, new AmbientLight(ColorRGBA.White.mult(AMBIENT_LEVEL)),
        directional(PBR_FILL_FROM, PBR_FILL_LEVEL));
  }

  private static Geometry createGround(final Application app,
      final String groundMaterial) {
    final Quad quad = new Quad(GROUND_SIZE, GROUND_SIZE);
    quad.scaleTextureCoordinates(new Vector2f(TEXTURE_REPEATS, TEXTURE_REPEATS));
    final Material material = app.getAssetManager().loadMaterial(groundMaterial);
    material.getTextureParam("DiffuseMap").getTextureValue().setWrap(Texture.WrapMode.Repeat);
    final Geometry geometry = new Geometry("Ground", quad);
    geometry.setMaterial(material);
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
    root.setShadowMode(RenderQueue.ShadowMode.CastAndReceive);
  }

  @Override
  protected void onDisable() {
    final Node root = ((SimpleApplication) getApplication()).getRootNode();
    ground.removeFromParent();
    lights.forEach(root::removeLight);
    root.setShadowMode(RenderQueue.ShadowMode.Inherit);
    useShadows(0);
  }

  @Override
  public void update(final float tpf) {
    final int wanted = Setting.SHADOWS.selected(settings);
    if (wanted != shadowQuality) {
      useShadows(wanted);
    }
  }

  private void useShadows(final int quality) {
    final ViewPort view = getApplication().getViewPort();
    if (shadowQuality > 0) {
      view.removeProcessor(shadowRenderers[shadowQuality]);
    }
    if (quality > 0) {
      view.addProcessor(shadowRenderer(quality));
    }
    shadowQuality = quality;
  }

  private DirectionalLightShadowRenderer shadowRenderer(final int quality) {
    if (shadowRenderers[quality] == null) {
      final DirectionalLightShadowRenderer renderer = new DirectionalLightShadowRenderer(
          getApplication().getAssetManager(), SHADOW_MAP_SIZES[quality], SHADOW_SPLITS[quality]);
      renderer.setLight(sun);
      renderer.setEdgeFilteringMode(EdgeFilteringMode.PCF4);
      shadowRenderers[quality] = renderer;
    }
    return shadowRenderers[quality];
  }
}
