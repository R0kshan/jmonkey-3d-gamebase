package org.project.r0kshan.audio;

/** A sound file the game plays, music or effect, by its path under the assets root. */
@FunctionalInterface
public interface AudioAsset {
  /** The asset path of the file, such as {@code Sounds/Jump.wav}. */
  String getAssetPath();
}
