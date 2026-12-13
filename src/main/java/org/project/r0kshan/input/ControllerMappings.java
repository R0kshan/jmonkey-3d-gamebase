package org.project.r0kshan.input;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import lombok.extern.log4j.Log4j2;

/**
 * Controller layouts in the SDL GameControllerDB format, one line per model and platform:
 * {@code guid,name,a:b0,...,platform:Linux,}. A GUID names the connection, maker, model and
 * firmware version, so a model on new firmware is matched to the same model on the closest one.
 * The game ships the community database, {@code input/gamecontrollerdb.txt} (zlib license).
 */
@Log4j2
public final class ControllerMappings {
  private static final String SHIPPED_FILE = "/input/gamecontrollerdb.txt";
  private static final int GUID_LENGTH = 32;
  private static final int MODEL_END = 20;
  private static final int VERSION_START = 24;
  private static final int VERSION_END = 28;
  private static final int HEX = 16;

  private final String layouts;
  private final List<String> lines;

  private ControllerMappings(final String layouts, final String platform) {
    this.layouts = layouts;
    final String field = ",platform:" + platform + ",";
    this.lines = layouts.lines().filter(line -> line.contains(field))
        .filter(line -> line.indexOf(',') == GUID_LENGTH).toList();
  }

  /** The layouts in this text that apply to this platform: Windows, Mac OS X or Linux. */
  public static ControllerMappings parse(final String text, final String platform) {
    return new ControllerMappings(text, platform);
  }

  /** The layouts shipped with the game that apply to this platform; none if they cannot be read. */
  public static ControllerMappings bundled(final String platform) {
    String text = "";
    try (InputStream stream = ControllerMappings.class.getResourceAsStream(SHIPPED_FILE)) {
      if (stream != null) {
        text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
      }
    } catch (IOException e) {
      log.warn("Using GLFW's own controller layouts only: {}", e.getMessage());
    }
    return parse(text, platform);
  }

  /** The platform name the layouts use for the computer the game runs on. */
  public static String currentPlatform() {
    final String system = System.getProperty("os.name").toLowerCase(Locale.ROOT);
    final String platform;
    if (system.startsWith("windows")) {
      platform = "Windows";
    } else if (system.startsWith("mac")) {
      platform = "Mac OS X";
    } else {
      platform = "Linux";
    }
    return platform;
  }

  /** All the layouts, every platform included, as GLFW reads them. */
  public String allLayouts() {
    return layouts;
  }

  /** How many layouts apply to this platform. */
  public int size() {
    return lines.size();
  }

  /**
   * The layout of the same model on the same connection, from the firmware version closest to
   * this controller's, given under this controller's GUID.
   */
  public Optional<String> closestTo(final String guid) {
    final Optional<String> layout;
    if (guid.length() == GUID_LENGTH) {
      layout = lines.stream().filter(line -> model(line).equals(model(guid)))
          .min(Comparator.comparingInt(line -> Math.abs(version(line) - version(guid))))
          .map(line -> guid + line.substring(GUID_LENGTH));
    } else {
      layout = Optional.empty();
    }
    return layout;
  }

  /** The connection, maker and model of a GUID: everything before its version but its CRC. */
  private static String model(final String guid) {
    return (guid.substring(0, 4) + guid.substring(8, MODEL_END)).toLowerCase(Locale.ROOT);
  }

  /** The firmware version of a GUID, stored as two little-endian bytes. */
  private static int version(final String guid) {
    final String bytes = guid.substring(VERSION_START, VERSION_END);
    return Integer.parseInt(bytes.substring(2) + bytes.substring(0, 2), HEX);
  }
}
