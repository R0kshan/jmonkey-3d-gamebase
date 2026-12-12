package org.project.r0kshan.interaction;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.font.BitmapText;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Spatial;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Finds the nearest thing the player can interact with, within reach and in front of them, shows
 * a prompt for it, and runs it on {@link #interact()}. Works with any spatial that carries an
 * {@link InteractionControl}.
 */
public class InteractionState extends BaseAppState {
  /** How far, level with the ground, the player reaches. */
  public static final float REACH = 2.2f;
  private static final float MIN_FACING = FastMath.cos(50f * FastMath.DEG_TO_RAD);
  private static final String FONT = "Interface/Fonts/Default.fnt";
  private static final float PROMPT_SCALE = 1.4f;
  private static final float PROMPT_HEIGHT = 0.22f;
  /** The name of the prompt in the GUI node. */
  public static final String PROMPT_NAME = "InteractionPrompt";

  private final Supplier<Vector3f> feet;
  private final Supplier<Vector3f> facing;
  private final Supplier<String> keyLabel;
  private BitmapText prompt;
  private InteractionControl target;

  /**
   * Creates the state for a player standing at these feet, facing that way, whose Interact key
   * is shown as this label.
   */
  public InteractionState(final Supplier<Vector3f> feet, final Supplier<Vector3f> facing,
      final Supplier<String> keyLabel) {
    super();
    this.feet = feet;
    this.facing = facing;
    this.keyLabel = keyLabel;
  }

  /** What the player would interact with now, if anything. */
  public Optional<InteractionControl> getTarget() {
    return Optional.ofNullable(target);
  }

  /** Interacts with the current target, if there is one and the state is enabled. */
  public void interact() {
    if (isEnabled() && target != null) {
      target.interact(new Interaction(feet.get(), level(facing.get()).normalizeLocal()));
    }
  }

  @Override
  protected void initialize(final Application app) {
    prompt = new BitmapText(app.getAssetManager().loadFont(FONT));
    prompt.setName(PROMPT_NAME);
    prompt.setSize(prompt.getFont().getCharSet().getRenderedSize() * PROMPT_SCALE);
  }

  @Override
  protected void cleanup(final Application app) {
    // The prompt goes with onDisable
  }

  @Override
  protected void onEnable() {
    ((SimpleApplication) getApplication()).getGuiNode().attachChild(prompt);
  }

  @Override
  protected void onDisable() {
    prompt.removeFromParent();
  }

  @Override
  public void update(final float tpf) {
    target = nearestInFront();
    prompt.setText(target == null ? "" : keyLabel.get() + "   " + target.getVerb());
    prompt.setLocalTranslation(
        (getApplication().getCamera().getWidth() - prompt.getLineWidth()) / 2,
        getApplication().getCamera().getHeight() * PROMPT_HEIGHT, 0);
  }

  private InteractionControl nearestInFront() {
    final Vector3f from = feet.get();
    final Vector3f ahead = level(facing.get()).normalizeLocal();
    final List<InteractionControl> found = new ArrayList<>();
    ((SimpleApplication) getApplication()).getRootNode().depthFirstTraversal(spatial -> {
      final InteractionControl control = spatial.getControl(InteractionControl.class);
      if (control != null && control.isEnabled() && isInFront(from, ahead, spatial)) {
        found.add(control);
      }
    });
    return found.stream().min(Comparator.comparingDouble(control ->
        level(control.getSpatial().getWorldTranslation().subtract(from)).length()))
        .orElse(null);
  }

  /* default */ static boolean isInFront(final Vector3f from, final Vector3f ahead,
      final Spatial spatial) {
    final Vector3f toward = level(spatial.getWorldTranslation().subtract(from));
    final float distance = toward.length();
    return distance <= REACH
        && (distance < FastMath.ZERO_TOLERANCE || toward.divide(distance).dot(ahead) >= MIN_FACING);
  }

  private static Vector3f level(final Vector3f vector) {
    return new Vector3f(vector.x, 0, vector.z);
  }
}
