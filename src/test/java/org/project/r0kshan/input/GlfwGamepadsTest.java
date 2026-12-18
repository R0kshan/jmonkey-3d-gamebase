package org.project.r0kshan.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class GlfwGamepadsTest {

  @Test
  public void testAReadableControllerIsLoggedWithItsNameAndGuid() {
    assertEquals("Controller connected: {} (GUID {})", GlfwGamepads.connection(true));
  }

  @Test
  public void testAnUnknownLayoutIsLoggedAsIgnored() {
    assertTrue(GlfwGamepads.connection(false).contains("ignored"));
  }
}
