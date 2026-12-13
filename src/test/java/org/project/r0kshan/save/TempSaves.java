package org.project.r0kshan.save;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;
import org.project.r0kshan.example.SaveGame;
import org.project.r0kshan.example.SaveGameFormat;

/** Save slots of the game in a temporary folder, deleted by {@link #delete()}. */
public final class TempSaves {
  private final Path folder;
  private final SaveSlots<SaveGame> slots;

  /** Creates an empty temporary folder of save slots. */
  public TempSaves() throws IOException {
    folder = Files.createTempDirectory("saves");
    slots = new SaveSlots<>(folder.resolve("saves"), new SaveGameFormat(), new StepClock());
  }

  /** The save slots. */
  public SaveSlots<SaveGame> slots() {
    return slots;
  }

  /** Deletes the folder and every save in it. */
  public void delete() throws IOException {
    try (Stream<Path> paths = Files.walk(folder)) {
      for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }
}
