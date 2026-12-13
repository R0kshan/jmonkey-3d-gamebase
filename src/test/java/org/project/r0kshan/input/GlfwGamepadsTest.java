package org.project.r0kshan.input;

import junit.framework.TestCase;

public class GlfwGamepadsTest extends TestCase {

  public void testAReadableControllerIsNamedWithItsGuid() {
    assertEquals("Controller connected: Xbox Controller (GUID 0300)",
        GlfwGamepads.connection("Xbox Controller", "0300", true));
  }

  public void testAnUnknownLayoutIsReportedAsIgnored() {
    assertTrue(GlfwGamepads.connection("Pad", "0300", false).contains("ignored"));
  }
}
