package org.project.r0kshan.menu;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.InputManager;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.MouseButtonTrigger;
import com.jme3.scene.Node;
import java.util.ArrayDeque;
import java.util.Deque;
import org.project.r0kshan.audio.Sound;
import org.project.r0kshan.audio.SoundState;

/**
 * Shows menu pages over the game and lets the mouse use them. Pages open on top of each other;
 * {@link #back()} returns to the one underneath.
 */
public class MenuScreen extends BaseAppState implements ActionListener {
  private static final String FORWARD_CLICK = "MenuClick";
  private static final String BACK_CLICK = "MenuBackClick";
  private static final int ONE_PAGE = 1;

  private final Deque<MenuPage> pages = new ArrayDeque<>();
  private MenuView view;
  private Node shown = new Node();
  private int hovered = -1;
  private MenuLayout drawnLayout;

  /** Creates the menu; it draws nothing until a page is shown. */
  public MenuScreen() {
    super();
    // Everything is built in initialize, once the asset manager is ready
  }

  @Override
  protected void initialize(final Application app) {
    view = new MenuView(app.getAssetManager());
    final InputManager input = app.getInputManager();
    input.addMapping(FORWARD_CLICK, new MouseButtonTrigger(MouseInput.BUTTON_LEFT));
    input.addMapping(BACK_CLICK, new MouseButtonTrigger(MouseInput.BUTTON_RIGHT));
    input.addListener(this, FORWARD_CLICK, BACK_CLICK);
  }

  @Override
  protected void cleanup(final Application app) {
    final InputManager input = app.getInputManager();
    input.removeListener(this);
    input.deleteMapping(FORWARD_CLICK);
    input.deleteMapping(BACK_CLICK);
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
    hovered = -1;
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

  /** Returns to the page underneath, or runs the Escape action of the first page. */
  public void back() {
    if (pages.size() > ONE_PAGE) {
      pages.pop();
      redraw();
    } else if (!pages.isEmpty()) {
      pages.peek().onEscape().run();
    }
  }

  @Override
  public void update(final float tpf) {
    final MenuLayout layout = MenuLayout.forPage(getApplication().getCamera(), pages.peek());
    final int row = layout.rowAt(getApplication().getInputManager().getCursorPosition());
    if (row != hovered || !layout.equals(drawnLayout)) {
      hovered = row;
      redraw();
    }
  }

  @Override
  public void onAction(final String name, final boolean isPressed, final float tpf) {
    final int row = isEnabled() && isPressed
        ? MenuLayout.forPage(getApplication().getCamera(), pages.peek())
            .rowAt(getApplication().getInputManager().getCursorPosition())
        : -1;
    if (row >= 0) {
      final MenuItem item = pages.getFirst().items().get(row);
      if (item.isEnabled()) {
        SoundState.play(getStateManager(), Sound.CLICK);
      }
      item.press(FORWARD_CLICK.equals(name));
      redraw();
    }
  }

  private void redraw() {
    shown.removeFromParent();
    if (isInitialized() && isEnabled() && !pages.isEmpty()) {
      drawnLayout = MenuLayout.forPage(getApplication().getCamera(), pages.peek());
      shown = view.draw(pages.getFirst(), drawnLayout, hovered);
      ((SimpleApplication) getApplication()).getGuiNode().attachChild(shown);
    }
  }

}
