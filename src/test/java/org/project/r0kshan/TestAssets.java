package org.project.r0kshan;

import com.jme3.asset.AssetManager;
import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.plugins.ClasspathLocator;

/**
 * Asset manager for tests, which run without a window.
 */
public final class TestAssets {

  // Maven puts src/main/resources on the classpath, so game assets sit under assets/
  private static final String ASSETS_ROOT = "assets";

  private TestAssets() {
    // Static factory only
  }

  /**
   * Creates an asset manager that loads the game's models the same way the game does.
   *
   * @return a new asset manager with the desktop loaders (glTF included)
   */
  public static AssetManager create() {
    final AssetManager assets = new DesktopAssetManager(true);
    assets.registerLocator(ASSETS_ROOT, ClasspathLocator.class);
    return assets;
  }
}
