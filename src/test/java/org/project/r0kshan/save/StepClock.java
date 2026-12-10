package org.project.r0kshan.save;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock that moves forward one minute every time it is read, so each save is newer. */
public class StepClock extends Clock {
  private Instant now = Instant.parse("2026-12-09T10:00:00Z");

  @Override
  public ZoneId getZone() {
    return ZoneOffset.UTC;
  }

  @Override
  public Clock withZone(final ZoneId zone) {
    return this;
  }

  @Override
  public Instant instant() {
    now = now.plus(Duration.ofMinutes(1));
    return now;
  }
}
