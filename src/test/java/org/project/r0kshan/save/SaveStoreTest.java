package org.project.r0kshan.save;

import com.jme3.math.Vector3f;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Stream;
import junit.framework.TestCase;

public class SaveStoreTest extends TestCase {
  private Path folder;
  private Path file;
  private SaveStore store;

  @Override
  protected void setUp() throws IOException {
    folder = Files.createTempDirectory("saves");
    file = folder.resolve("nested").resolve("save.properties");
    store = new SaveStore(file);
  }

  @Override
  protected void tearDown() throws IOException {
    try (Stream<Path> paths = Files.walk(folder)) {
      for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
        Files.delete(path);
      }
    }
  }

  private void write(final String content) throws IOException {
    Files.createDirectories(file.getParent());
    Files.writeString(file, content, StandardCharsets.UTF_8);
  }

  public void testNoFileMeansNoSave() {
    assertTrue(store.load().isEmpty());
  }

  public void testSavedGameLoadsBack() throws IOException {
    final SaveGame game = SaveGame.from(new Vector3f(1.5f, 2f, -3f), new Vector3f(0, 0, -1),
        Set.of(4, 33));
    store.save(game);
    assertEquals(game, store.load().orElseThrow());
  }

  public void testNothingCollectedLoadsBack() throws IOException {
    store.save(SaveGame.from(Vector3f.ZERO, Vector3f.UNIT_Z, Set.of()));
    assertEquals(Set.of(), store.load().orElseThrow().collected());
  }

  public void testGarbageIsIgnored() throws IOException {
    write("feet=a,b,c\nfacing=0,1\n");
    assertTrue(store.load().isEmpty());
  }

  public void testMissingPositionIsIgnored() throws IOException {
    write("facing=0,1\n");
    assertTrue(store.load().isEmpty());
  }

  public void testInfinitePositionIsIgnored() throws IOException {
    write("feet=1,Infinity,0\nfacing=0,1\n");
    assertTrue(store.load().isEmpty());
  }

  public void testNegativeCollectibleIsIgnored() throws IOException {
    write("feet=0,0,0\nfacing=0,1\ncollected=-1\n");
    assertTrue(store.load().isEmpty());
  }

  public void testFacingIsLevel() {
    assertEquals(0f, SaveGame.from(Vector3f.ZERO, new Vector3f(0, 1, 1), Set.of()).facing().y,
        0f);
  }
}
