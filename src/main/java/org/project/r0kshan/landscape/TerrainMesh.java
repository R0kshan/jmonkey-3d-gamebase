package org.project.r0kshan.landscape;

import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.scene.Mesh;
import com.jme3.scene.VertexBuffer;
import com.jme3.util.BufferUtils;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * The mesh of a square patch of the land: two triangles per cell of the heightmap, split along the
 * same diagonal as {@link Heightmap#heightAt}, with smooth normals and painted in flat colours:
 * grass and rock in patches of lighter and darker shades, rock where the land gets steep, snow up
 * high. Colours are picked in sRGB and stored linear, as the gamma corrected renderer expects.
 */
public final class TerrainMesh {
  private static final float ROCKY_SLOPE = 22f;
  private static final float BARE_SLOPE = 34f;
  private static final float SNOW_START = 60f;
  private static final float SNOW_FULL = 80f;
  private static final float PATCH_METRES = 18f;
  private static final ColorRGBA LUSH_GRASS = new ColorRGBA(0.2f, 0.42f, 0.1f, 1f);
  private static final ColorRGBA DRY_GRASS = new ColorRGBA(0.42f, 0.52f, 0.16f, 1f);
  private static final ColorRGBA ROCK = new ColorRGBA(0.5f, 0.47f, 0.43f, 1f);
  private static final ColorRGBA DARK_ROCK = new ColorRGBA(0.34f, 0.33f, 0.32f, 1f);
  private static final ColorRGBA SNOW = new ColorRGBA(0.92f, 0.94f, 0.97f, 1f);
  private static final Noise PATCHES = new Noise(0);
  private static final float HALF = 0.5f;
  private static final int COLOUR_PARTS = 4;
  private static final int CELL_TRIANGLES = 2;
  private static final int CORNERS = 3;

  private TerrainMesh() {
    // Intentionally empty
  }

  /** The mesh of the cells from a corner sample, so many cells along each side. */
  public static Mesh patch(final Heightmap map, final int firstColumn, final int firstRow,
      final int cells) {
    final int lastColumn = Math.min(firstColumn + cells, map.getSamples() - 1);
    final int lastRow = Math.min(firstRow + cells, map.getSamples() - 1);
    final int across = lastColumn - firstColumn + 1;
    final int down = lastRow - firstRow + 1;
    final FloatBuffer positions = BufferUtils.createVector3Buffer(across * down);
    final FloatBuffer normals = BufferUtils.createVector3Buffer(across * down);
    final FloatBuffer colours = BufferUtils.createFloatBuffer(across * down * COLOUR_PARTS);
    for (int row = firstRow; row <= lastRow; row++) {
      for (int column = firstColumn; column <= lastColumn; column++) {
        final float east = map.eastOf(column);
        final float south = map.southOf(row);
        final float height = map.sample(column, row);
        positions.put(east).put(height).put(south);
        final Vector3f normal = normal(map, column, row);
        normals.put(normal.x).put(normal.y).put(normal.z);
        final float patch = PATCHES.fractal(east / PATCH_METRES, south / PATCH_METRES, 2);
        final ColorRGBA colour = colour(height, FastMath.acos(normal.y) * FastMath.RAD_TO_DEG,
            patch);
        final ColorRGBA linear = new ColorRGBA().setAsSrgb(colour.r, colour.g, colour.b, colour.a);
        colours.put(linear.r).put(linear.g).put(linear.b).put(linear.a);
      }
    }
    final Mesh mesh = new Mesh();
    mesh.setBuffer(VertexBuffer.Type.Position, CORNERS, positions);
    mesh.setBuffer(VertexBuffer.Type.Normal, CORNERS, normals);
    mesh.setBuffer(VertexBuffer.Type.Color, COLOUR_PARTS, colours);
    mesh.setBuffer(VertexBuffer.Type.Index, CORNERS, triangles(across, down));
    mesh.updateBound();
    return mesh;
  }

  private static IntBuffer triangles(final int across, final int down) {
    final IntBuffer indices = BufferUtils.createIntBuffer(
        (across - 1) * (down - 1) * CELL_TRIANGLES * CORNERS);
    for (int row = 0; row < down - 1; row++) {
      for (int column = 0; column < across - 1; column++) {
        final int topLeft = row * across + column;
        final int topRight = topLeft + 1;
        final int bottomLeft = topLeft + across;
        final int bottomRight = bottomLeft + 1;
        indices.put(topLeft).put(bottomRight).put(topRight);
        indices.put(topLeft).put(bottomLeft).put(bottomRight);
      }
    }
    return indices;
  }

  private static Vector3f normal(final Heightmap map, final int column, final int row) {
    final float eastward = map.sample(column + 1, row) - map.sample(column - 1, row);
    final float southward = map.sample(column, row + 1) - map.sample(column, row - 1);
    return new Vector3f(-eastward, 2 * map.getCellSize(), -southward).normalizeLocal();
  }

  /* default */ static ColorRGBA colour(final float height, final float slope,
      final float patch) {
    final float rocky = Heightmap.smoothStep((slope - ROCKY_SLOPE) / (BARE_SLOPE - ROCKY_SLOPE));
    final float snowy = Heightmap.smoothStep((height - SNOW_START) / (SNOW_FULL - SNOW_START));
    final ColorRGBA grass =
        new ColorRGBA().interpolateLocal(LUSH_GRASS, DRY_GRASS, Heightmap.smoothStep(patch + HALF));
    final ColorRGBA rock =
        new ColorRGBA().interpolateLocal(ROCK, DARK_ROCK, Heightmap.smoothStep(patch + HALF));
    return grass.interpolateLocal(rock, rocky).interpolateLocal(SNOW, snowy * (1 - rocky));
  }
}
