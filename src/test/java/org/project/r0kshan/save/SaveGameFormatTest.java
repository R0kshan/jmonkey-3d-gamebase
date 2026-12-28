package org.project.r0kshan.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

import com.jme3.math.Vector3f;
import java.io.IOException;
import java.io.StringReader;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;

public class SaveGameFormatTest {
  private final SaveGameFormat format = new SaveGameFormat();

  private static Properties properties(final String text) throws IOException {
    final Properties properties = new Properties();
    properties.load(new StringReader(text));
    return properties;
  }

  private void assertRejected(final String text) throws IOException {
    final Properties properties = properties(text);
    try {
      format.read(properties);
      fail("accepted " + text);
    } catch (IllegalArgumentException expected) {
      assertNotNull(expected.getMessage());
    }
  }

  @Test
  public void testGameReadsBackWhatWasWritten() {
    final SaveGame game = SaveGame.from(new Vector3f(1.5f, 2f, -3f), new Vector3f(0, 0, -1),
        Set.of(4, 33), -1234567890123L);
    final Properties properties = new Properties();
    format.write(game, properties);
    assertEquals(game, format.read(properties));
  }

  @Test
  public void testNothingCollectedReadsBack() {
    final SaveGame game = SaveGame.from(Vector3f.ZERO, Vector3f.UNIT_Z, Set.of(), 0L);
    final Properties properties = new Properties();
    format.write(game, properties);
    assertEquals(Set.of(), format.read(properties).collected());
  }

  @Test
  public void testGarbageIsRejected() throws IOException {
    assertRejected("feet=a,b,c\nfacing=0,1\n");
  }

  @Test
  public void testMissingPositionIsRejected() throws IOException {
    assertRejected("facing=0,1\n");
  }

  @Test
  public void testWrongNumberOfAxesIsRejected() throws IOException {
    assertRejected("feet=1,2\nfacing=0,1\n");
  }

  @Test
  public void testInfinitePositionIsRejected() throws IOException {
    assertRejected("feet=1,Infinity,0\nfacing=0,1\n");
  }

  @Test
  public void testNegativeCollectibleIsRejected() throws IOException {
    assertRejected("feet=0,0,0\nfacing=0,1\ncollected=-1\n");
  }

  @Test
  public void testSaveFromBeforeLandscapesIsInTheFirstWorld() throws IOException {
    assertEquals(0L, format.read(properties("feet=0,0,0\nfacing=0,1\n")).world());
  }

  @Test
  public void testGarbageWorldIsRejected() throws IOException {
    assertRejected("feet=0,0,0\nfacing=0,1\nworld=hills\n");
  }

  @Test
  public void testFacingIsLevel() {
    assertEquals(0f, SaveGame.from(Vector3f.ZERO, new Vector3f(0, 1, 1), Set.of(), 0L).facing().y,
        0f);
  }
}
