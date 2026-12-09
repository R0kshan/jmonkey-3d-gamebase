package org.project.r0kshan.save;

import java.io.IOException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;
import org.project.r0kshan.menu.MenuScreen;

/**
 * The menu pages for save slots of any kind of game: the list of saves, then for one save, Load
 * or Delete. Deleting asks first, then returns to the list, or to the home page when no save is
 * left.
 *
 * @param <T> the saved game
 */
@Log4j2
public class SaveSlotMenu<T> {
  /** How many saves fit on the list, the most recent ones. */
  public static final int MAX_SLOTS = 8;
  private static final DateTimeFormatter WHEN =
      DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH);

  private final MenuScreen menu;
  private final SaveSlots<T> slots;
  private final Function<T, String> progress;
  private final ZoneId zone;
  private final Consumer<SaveSlot<T>> load;
  private final Supplier<MenuPage> home;

  /**
   * Creates the pages for these slots. Each save is described by its progress and save time in
   * this zone; loading one runs the load action, and the home page is where deleting the last
   * save returns to.
   */
  public SaveSlotMenu(final MenuScreen menu, final SaveSlots<T> slots,
      final Function<T, String> progress, final ZoneId zone, final Consumer<SaveSlot<T>> load,
      final Supplier<MenuPage> home) {
    this.menu = menu;
    this.slots = slots;
    this.progress = progress;
    this.zone = zone;
    this.load = load;
    this.home = home;
  }

  /** The most recent saves, newest first, then Back. */
  public MenuPage listPage() {
    final Stream<MenuItem> saves = slots.list().stream().limit(MAX_SLOTS)
        .map(slot -> MenuButton.detailed(name(slot), describe(slot),
            () -> menu.open(slotPage(slot))));
    return new MenuPage("Load game",
        Stream.concat(saves, Stream.of(MenuButton.always("Back", menu::back))).toList(),
        menu::back);
  }

  /** One save: Load it, Delete it, or go Back to the list. */
  public MenuPage slotPage(final SaveSlot<T> slot) {
    return new MenuPage(name(slot), List.of(
        MenuButton.detailed("Load", describe(slot), () -> load.accept(slot)),
        MenuButton.always("Delete", () -> menu.open(deletePage(slot))),
        MenuButton.always("Back", menu::back)), menu::back);
  }

  /** Asks before deleting a save; Cancel and Escape keep it. */
  public MenuPage deletePage(final SaveSlot<T> slot) {
    return new MenuPage("Delete " + name(slot).toLowerCase(Locale.ENGLISH) + "?", List.of(
        MenuButton.detailed("Delete", describe(slot), () -> delete(slot)),
        MenuButton.always("Cancel", menu::back)), menu::back);
  }

  private void delete(final SaveSlot<T> slot) {
    try {
      slots.delete(slot.number());
      menu.show(home.get());
      if (!slots.isEmpty()) {
        menu.open(listPage());
      }
    } catch (IOException e) {
      log.error("Could not delete save {}: {}", slot.number(), e.getMessage());
    }
  }

  private static String name(final SaveSlot<?> slot) {
    return "Save " + slot.number();
  }

  private String describe(final SaveSlot<T> slot) {
    return progress.apply(slot.game()) + "   " + WHEN.format(slot.savedAt().atZone(zone));
  }
}
