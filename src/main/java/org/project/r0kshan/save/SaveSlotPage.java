package org.project.r0kshan.save;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.project.r0kshan.menu.MenuButton;
import org.project.r0kshan.menu.MenuItem;
import org.project.r0kshan.menu.MenuPage;

/** A menu page listing save slots of any kind, to pick one. */
public final class SaveSlotPage {
  /** How many slots fit on the page, the most recent ones. */
  public static final int MAX_SLOTS = 8;
  private static final DateTimeFormatter WHEN =
      DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH);

  private SaveSlotPage() {
  }

  /**
   * A page with a button per slot, in the given order, then Back. Each button shows the slot's
   * number on the left, and its progress and save time on the right.
   */
  public static <T> MenuPage listing(final String title, final List<SaveSlot<T>> slots,
      final Function<T, String> progress, final ZoneId zone,
      final Consumer<SaveSlot<T>> pick, final Runnable back) {
    final Stream<MenuItem> buttons = slots.stream().limit(MAX_SLOTS)
        .map(slot -> MenuButton.detailed("Save " + slot.number(),
            progress.apply(slot.game()) + "   " + WHEN.format(slot.savedAt().atZone(zone)),
            () -> pick.accept(slot)));
    return new MenuPage(title,
        Stream.concat(buttons, Stream.of(MenuButton.always("Back", back))).toList(), back);
  }
}
