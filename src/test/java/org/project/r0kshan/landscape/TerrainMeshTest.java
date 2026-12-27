package org.project.r0kshan.landscape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.math.ColorRGBA;
import com.jme3.math.Triangle;
import com.jme3.scene.Mesh;
import org.junit.jupiter.api.Test;

/** The terrain mesh follows the heightmap, faces up, and is painted by slope and height. */
public class TerrainMeshTest {
  private static final int CELLS = 8;

  private final Heightmap map =
      Heightmap.generate(LandscapeShape.defaults(3L).withSize(400f, 2f));
  private final Mesh mesh = TerrainMesh.patch(map, 140, 20, CELLS);

  @Test
  public void testThePatchHasTwoTrianglesPerCell() {
    assertEquals(CELLS * CELLS * 2, mesh.getTriangleCount());
  }

  @Test
  public void testEveryTriangleFacesUpAndLiesOnTheLand() {
    final Triangle triangle = new Triangle();
    for (int index = 0; index < mesh.getTriangleCount(); index++) {
      mesh.getTriangle(index, triangle);
      assertTrue(triangle.getNormal().y > 0);
      final var centre = triangle.getCenter();
      assertEquals(map.heightAt(centre.x, centre.z), centre.y, 1e-3f);
    }
  }

  @Test
  public void testSteepGroundIsRockAndHighGroundIsSnow() {
    final ColorRGBA meadow = TerrainMesh.colour(5f, 0f, 0f);
    final ColorRGBA cliff = TerrainMesh.colour(5f, 50f, 0f);
    final ColorRGBA peak = TerrainMesh.colour(120f, 0f, 0f);
    assertTrue(meadow.g > meadow.r && meadow.g > meadow.b);
    assertEquals(cliff.r, cliff.g, 0.05f);
    assertTrue(peak.b > 0.9f && peak.r > 0.85f);
  }
}
