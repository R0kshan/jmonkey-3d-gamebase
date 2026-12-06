package org.project.r0kshan;

import com.jme3.asset.AssetManager;
import com.jme3.asset.DesktopAssetManager;
import com.jme3.asset.plugins.ClasspathLocator;

/** Asset manager for tests, which run without a window. */
public final class TestAssets {
  private static final String ASSETS_ROOT = "assets";

  private TestAssets() {
    // Intentionally empty
  }

  /** Creates an asset manager that loads the game's models the same way the game does. */
  public static AssetManager create() {
    final AssetManager assets = new DesktopAssetManager(true);
    assets.registerLocator(ASSETS_ROOT, ClasspathLocator.class);
    return assets;
  }
}
