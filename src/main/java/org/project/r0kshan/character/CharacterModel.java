package org.project.r0kshan.character;

import java.util.EnumMap;
import java.util.Map;

/**
 * The character's model, by its asset path, and the names of its animation clips: those named in
 * clipNames, the others by their default name. Pick-ups play on the upper body: the bones from
 * the upper body root up.
 */
public record CharacterModel(String assetPath, String upperBodyRoot,
    Map<CharacterClip, String> clipNames) {
  private static final String SPINE = "Spine";

  /** Copies the names so the model cannot change afterwards. */
  public CharacterModel {
    clipNames = Map.copyOf(clipNames);
  }

  /** A model whose clips go by their default names, with its upper body from the spine up. */
  public static CharacterModel from(final String assetPath) {
    return new CharacterModel(assetPath, SPINE, Map.of());
  }

  /** The same model, with this clip under another name. */
  public CharacterModel withClip(final CharacterClip clip, final String name) {
    final Map<CharacterClip, String> names = new EnumMap<>(CharacterClip.class);
    names.putAll(clipNames);
    names.put(clip, name);
    return new CharacterModel(assetPath, upperBodyRoot, names);
  }

  /** The same model, with its upper body from this bone up. */
  public CharacterModel withUpperBodyRoot(final String bone) {
    return new CharacterModel(assetPath, bone, clipNames);
  }

  /** The name of this clip in the model. */
  public String clipName(final CharacterClip clip) {
    return clipNames.getOrDefault(clip, clip.getDefaultName());
  }
}
