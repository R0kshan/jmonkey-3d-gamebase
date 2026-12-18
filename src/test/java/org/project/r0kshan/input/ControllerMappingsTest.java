package org.project.r0kshan.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

public class ControllerMappingsTest {
  private static final String LAYOUTS = String.join("\n",
      "# Linux",
      "030000005e040000120b000001050000,Old Pad,a:b0,dpup:h0.4,platform:Linux,",
      "030000005e040000120b000009050000,New Pad,a:b0,dpup:h0.1,platform:Linux,",
      "050000005e040000120b000011050000,Bluetooth Pad,a:b1,platform:Linux,",
      "030000005e040000120b000010050000,Other Platform Pad,a:b2,platform:Windows,");
  private final ControllerMappings linux = ControllerMappings.parse(LAYOUTS, "Linux");

  @Test
  public void testOnlyThisPlatformsLayoutsCount() {
    assertEquals(3, linux.size());
  }

  @Test
  public void testUnknownFirmwareGetsTheClosestFirmwaresLayout() {
    assertEquals(Optional.of("030000005e040000120b00000a050000,New Pad,a:b0,dpup:h0.1,"
        + "platform:Linux,"), linux.closestTo("030000005e040000120b00000a050000"));
  }

  @Test
  public void testFirmwareVersionsCompareAsNumbers() {
    assertEquals("Old Pad", name(linux.closestTo("030000005e040000120b000004050000")));
  }

  @Test
  public void testAnotherConnectionIsAnotherModel() {
    assertEquals("Bluetooth Pad", name(linux.closestTo("050000005e040000120b000001050000")));
  }

  @Test
  public void testAnUnknownModelHasNoLayout() {
    assertEquals(Optional.empty(), linux.closestTo("030000005e040000ff0b000001050000"));
  }

  @Test
  public void testAMalformedGuidHasNoLayout() {
    assertEquals(Optional.empty(), linux.closestTo("0300"));
  }

  @Test
  public void testTheShippedLayoutsFitAnXboxSeriesControllerOnNewFirmware() {
    final ControllerMappings shipped = ControllerMappings.bundled("Linux");
    assertTrue(name(shipped.closestTo("030000005e040000120b00001b050000")).contains("Xbox"));
  }

  @Test
  public void testThePlatformIsOneGlfwKnows() {
    assertTrue(java.util.List.of("Windows", "Mac OS X", "Linux")
        .contains(ControllerMappings.currentPlatform()));
  }

  private static String name(final Optional<String> layout) {
    return layout.orElseThrow().split(",")[1];
  }
}
