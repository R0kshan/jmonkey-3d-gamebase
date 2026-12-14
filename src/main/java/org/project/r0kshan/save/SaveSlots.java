package org.project.r0kshan.save;

import com.jme3.system.JmeSystem;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import lombok.extern.log4j.Log4j2;
import org.project.r0kshan.Gamebase;

/**
 * Any number of saved games, one properties file per numbered slot in a folder. Slots that cannot
 * be read are skipped, never overwritten.
 *
 * @param <T> the saved game
 */
@Log4j2
public class SaveSlots<T> {
  private static final Pattern SLOT_FILE = Pattern.compile("slot-(\\d+)\\.properties");
  private static final String SAVED_AT = "slot.savedAt";
  private static final Comparator<SaveSlot<?>> NEWEST_FIRST =
      Comparator.<SaveSlot<?>, Instant>comparing(SaveSlot::savedAt)
          .thenComparingInt(SaveSlot::number).reversed();

  private final Path folder;
  private final SaveFormat<T> format;
  private final Clock clock;

  /** Creates the slots kept in this folder, in this format, dated by this clock. */
  public SaveSlots(final Path folder, final SaveFormat<T> format, final Clock clock) {
    this.folder = folder;
    this.format = format;
    this.clock = clock;
  }

  /** The slots in the user's jME storage folder, under the game's name, for every run. */
  public static <T> SaveSlots<T> inUserStorage(final SaveFormat<T> format) {
    return new SaveSlots<>(JmeSystem.getStorageFolder().toPath()
        .resolve(Gamebase.NAME).resolve("saves"), format, Clock.systemDefaultZone());
  }

  /** Every readable slot, the most recently saved first. */
  public List<SaveSlot<T>> list() {
    return slotNumbers().stream().map(this::load).flatMap(Optional::stream)
        .sorted(NEWEST_FIRST).toList();
  }

  /** Whether there is at least one readable slot. */
  public boolean isEmpty() {
    return list().isEmpty();
  }

  /** The slot with this number, or empty when there is none or it cannot be read. */
  public Optional<SaveSlot<T>> load(final int number) {
    Optional<SaveSlot<T>> slot = Optional.empty();
    final Path file = fileOf(number);
    if (Files.isRegularFile(file)) {
      try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
        final Properties properties = new Properties();
        properties.load(reader);
        final Instant savedAt = Instant.parse(properties.getProperty(SAVED_AT, ""));
        slot = Optional.of(new SaveSlot<>(number, savedAt, format.read(properties)));
      } catch (IOException | IllegalArgumentException | DateTimeParseException e) {
        log.warn("Ignoring unreadable save {}: {}", file, e.getMessage());
      }
    }
    return slot;
  }

  /** Saves the game in a new slot, numbered after every existing one. */
  public SaveSlot<T> saveNew(final T game) throws IOException {
    final int number = slotNumbers().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
    return save(number, game);
  }

  /** Saves the game in this slot, replacing what it held. */
  public SaveSlot<T> save(final int number, final T game) throws IOException {
    final SaveSlot<T> slot = new SaveSlot<>(number, clock.instant(), game);
    final Properties properties = new Properties();
    format.write(game, properties);
    properties.setProperty(SAVED_AT, slot.savedAt().toString());
    Files.createDirectories(folder);
    final Path draft = Files.createTempFile(folder, "slot-", ".tmp");
    try (Writer writer = Files.newBufferedWriter(draft, StandardCharsets.UTF_8)) {
      properties.store(writer, "Gamebase save");
    }
    replaceAtOnce(draft, fileOf(number));
    return slot;
  }

  /** Swaps the new file in at once, so a crash while writing leaves the previous save intact. */
  private static void replaceAtOnce(final Path draft, final Path target) throws IOException {
    Files.move(draft, target, StandardCopyOption.REPLACE_EXISTING,
        StandardCopyOption.ATOMIC_MOVE);
  }

  /** Deletes this slot; returns whether there was one to delete. */
  public boolean delete(final int number) throws IOException {
    return Files.deleteIfExists(fileOf(number));
  }

  private Path fileOf(final int number) {
    return folder.resolve("slot-" + number + ".properties");
  }

  private List<Integer> slotNumbers() {
    List<Integer> numbers = List.of();
    if (Files.isDirectory(folder)) {
      try (Stream<Path> files = Files.list(folder)) {
        numbers = files.map(file -> SLOT_FILE.matcher(String.valueOf(file.getFileName())))
            .filter(Matcher::matches).map(match -> Integer.valueOf(match.group(1))).toList();
      } catch (IOException e) {
        log.warn("Cannot list the saves in {}: {}", folder, e.getMessage());
      }
    }
    return numbers;
  }
}
