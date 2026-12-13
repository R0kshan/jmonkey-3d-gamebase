package org.project.r0kshan.input;

import junit.framework.TestCase;

public class GlfwGamepadsTest extends TestCase {

  public void testAReadableControllerIsLoggedWithItsNameAndGuid() {
    assertEquals("Controller connected: {} (GUID {})", GlfwGamepads.connection(true));
  }

  public void testAnUnknownLayoutIsLoggedAsIgnored() {
    assertTrue(GlfwGamepads.connection(false).contains("ignored"));
  }
}
