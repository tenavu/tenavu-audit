/*
 * The XML the README gives an application is the XML MUnit runs, so the page cannot drift from
 * what works.
 */
package com.tenavu.audit;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReadmeSnippetsTest {

  private static String squeezed(String path) throws IOException {
    return Files.readString(Path.of(path)).replaceAll("\\s+", " ");
  }

  @Test
  @DisplayName("The README shows the configuration and the element that MUnit runs")
  void snippets() throws IOException {
    String readme = squeezed("README.md");
    String run = squeezed("src/test/munit/audit-test-suite.xml");
    for (String shown : List.of("<tenavu-audit:config name=\"audit\"/>",
        "<tenavu-audit:audit config-ref=\"audit\" action=\"update\" resourceType=\"order\" outcome=\"success\" "
            + "resourceId=\"#[payload.id]\"/>")) {
      assertTrue(run.contains(shown), "MUnit does not run: " + shown);
      assertTrue(readme.contains(shown), "not in the README: " + shown);
    }
  }
}
