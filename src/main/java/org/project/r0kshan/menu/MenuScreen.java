package org.project.r0kshan.menu;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector2f;
import com.jme3.scene.Node;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import org.project.r0kshan.audio.AudioAsset;
import org.project.r0kshan.audio.SoundState;

/**
 * Shows menu pages over the game. The mouse highlights the row under it; {@link #navigate} moves
 * the highlight and presses rows, whatever the key, button or click. Pages open on top of each
 * other; {@link #back()} returns to the one underneath.
 */
public class MenuScreen extends BaseAppState {
  private static final int ONE_PAGE = 1;

  private final Deque<MenuPage> pages = new ArrayDeque<>();
  private final Vector2f lastCursor = new Vector2f(Float.NaN, Float.NaN);
  private MenuView view;
  private Node shown = new Node();
  private int focus = -1;
  private MenuLayout drawnLayout;
  private List<String> drawnRows = List.of();
  private final Optional<AudioAsset> click;

  /** Creates a silent menu; it draws nothing until a page is shown. */
  public MenuScreen() {
    this(Optional.empty());
  }

  /** Creates a menu that plays this sound when a row is pressed. */
  public MenuScreen(final AudioAsset click) {
    this(Optional.of(click));
  }

  private MenuScreen(final Optional<AudioAsset> click) {
    super();
    this.click = click;
  }

  @Override
  protected void initialize(final Application app) {
    view = new MenuView(app.getAssetManager());
  }

  @Override
  protected void cleanup(final Application app) {
    // Nothing to release: the drawn page goes with onDisable
  }

  @Override
  protected void onEnable() {
    getApplication().getInputManager().setCursorVisible(true);
    redraw();
  }

  @Override
  protected void onDisable() {
    shown.removeFromParent();
  }

  /** Shows this page alone; {@link #back()} from it runs its Escape action. */
  public void show(final MenuPage page) {
    pages.clear();
    open(page);
  }

  /** Shows this page over the current one. */
  public void open(final MenuPage page) {
    pages.push(page);
    focus = -1;
    if (isEnabled()) {
      redraw();
    } else {
      setEnabled(true);
    }
  }

  /** The page on top, or null before any page is shown. */
  public MenuPage getPage() {
    return pages.peek();
  }

  /** The highlighted row of the page on top, or -1 for none. */
  public int getFocus() {
    return focus;
  }

  /** Returns to the page underneath, or runs the Escape action of the first page. */
  public void back() {
    if (pages.size() > ONE_PAGE) {
      pages.pop();
      focus = -1;
      redraw();
    } else if (!pages.isEmpty()) {
      pages.peek().onEscape().run();
    }
  }

  /** Does what the player asked of the page on top; nothing while the menu is hidden. */
  public void navigate(final MenuCommand command) {
    final MenuPage page = pages.peek();
    if (isEnabled() && page != null) {
      focus = command.refocus(page, focus, MenuLayout.forPage(getApplication().getCamera(), page)
          .rowAt(getApplication().getInputManager().getCursorPosition()));
      final Optional<MenuItem> pressed = Optional.of(focus).filter(row -> row >= 0)
          .map(page.items()::get).filter(command::presses);
      pressed.filter(MenuItem::isEnabled).flatMap(item -> click)
          .ifPresent(sound -> SoundState.play(getStateManager(), sound));
      pressed.ifPresent(item -> item.press(command.isForward()));
      redraw();
    }
  }

  @Override
  public void update(final float tpf) {
    final MenuLayout layout = MenuLayout.forPage(getApplication().getCamera(), pages.peek());
    final Vector2f cursor = getApplication().getInputManager().getCursorPosition();
    final boolean changed = !layout.equals(drawnLayout)
        || pages.peek() != null && !pages.peek().snapshot().equals(drawnRows);
    if (cursor.equals(lastCursor)) {
      if (changed) {
        redraw();
      }
    } else {
      lastCursor.set(cursor);
      focus = layout.rowAt(cursor);
      redraw();
    }
  }

  private void redraw() {
    shown.removeFromParent();
    if (isInitialized() && isEnabled() && !pages.isEmpty()) {
      drawnLayout = MenuLayout.forPage(getApplication().getCamera(), pages.peek());
      drawnRows = pages.getFirst().snapshot();
      shown = view.draw(pages.getFirst(), drawnLayout, focus);
      ((SimpleApplication) getApplication()).getGuiNode().attachChild(shown);
    }
  }
}
