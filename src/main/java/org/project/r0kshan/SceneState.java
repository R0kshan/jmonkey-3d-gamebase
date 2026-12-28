package org.project.r0kshan;

import com.jme3.app.Application;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.light.Light;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.ViewPort;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Node;
import com.jme3.shadow.DirectionalLightShadowRenderer;
import com.jme3.shadow.EdgeFilteringMode;
import com.jme3.system.AppSettings;
import java.util.List;
import org.project.r0kshan.settings.Setting;
import org.project.r0kshan.state.GameAppState;

/** The sky, the lights, and the sun's shadows at the quality chosen in the settings. */
public class SceneState extends GameAppState {
  private static final ColorRGBA SKY = new ColorRGBA(0.55f, 0.75f, 0.95f, 1f);
  private static final float SUN_LEVEL = 1.2f;
  private static final float AMBIENT_LEVEL = 0.3f;
  private static final float PBR_FILL_LEVEL = 0.45f;
  private static final Vector3f SUN_FROM = new Vector3f(-0.5f, -1f, -0.5f);
  private static final Vector3f PBR_FILL_FROM = new Vector3f(0.5f, -0.6f, 0.5f);

  private static final int[] SHADOW_MAP_SIZES = {0, 1024, 2048};
  private static final int[] SHADOW_SPLITS = {0, 2, 3};

  private final AppSettings settings;
  private DirectionalLight sun;
  private List<Light> lights;
  private final DirectionalLightShadowRenderer[] shadowRenderers =
      new DirectionalLightShadowRenderer[SHADOW_MAP_SIZES.length];
  private int shadowQuality;

  /** Creates the state, following the shadow quality in these settings as it changes. */
  public SceneState(final AppSettings settings) {
    super();
    this.settings = settings;
  }

  @Override
  protected void initialize(final Application app) {
    sun = directional(SUN_FROM, SUN_LEVEL);
    lights = List.of(sun, new AmbientLight(ColorRGBA.White.mult(AMBIENT_LEVEL)),
        directional(PBR_FILL_FROM, PBR_FILL_LEVEL));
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
    final Node root = rootNode();
    lights.forEach(root::addLight);
    root.setShadowMode(RenderQueue.ShadowMode.CastAndReceive);
    getApplication().getViewPort().setBackgroundColor(SKY);
  }

  @Override
  protected void onDisable() {
    final Node root = rootNode();
    lights.forEach(root::removeLight);
    root.setShadowMode(RenderQueue.ShadowMode.Inherit);
    getApplication().getViewPort().setBackgroundColor(ColorRGBA.Black);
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
