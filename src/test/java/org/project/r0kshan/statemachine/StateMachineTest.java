package org.project.r0kshan.statemachine;

import java.util.ArrayList;
import java.util.List;
import junit.framework.TestCase;

public class StateMachineTest extends TestCase {
  private final List<String> events = new ArrayList<>();
  private final Step last = new Step("last", null);
  private final Step first = new Step("first", last);
  private final StateMachine<Step> machine = new StateMachine<>(first);

  private final class Step implements State<Step> {
    private final String name;
    private final Step following;

    private Step(final String name, final Step following) {
      this.name = name;
      this.following = following;
    }

    @Override
    public Step update(final float tpf) {
      events.add("update " + name);
      return following == null ? this : following;
    }

    @Override
    public void enter() {
      events.add("enter " + name);
    }

    @Override
    public void exit() {
      events.add("exit " + name);
    }
  }

  public void testStartsInTheInitialStateWithoutEnteringIt() {
    assertTrue(events.isEmpty() && machine.getCurrent() == first);
  }

  public void testSwitchesToTheStateAnUpdateReturns() {
    machine.update(1f);
    assertSame(last, machine.getCurrent());
  }

  public void testLeavesTheOldStateBeforeEnteringTheNewOne() {
    machine.update(1f);
    assertEquals(List.of("update first", "exit first", "enter last"), events);
  }

  public void testStayingInAStateNeitherLeavesNorEntersIt() {
    machine.switchTo(last);
    events.clear();
    machine.update(1f);
    assertEquals(List.of("update last"), events);
  }

  public void testSwitchingToTheCurrentStateDoesNothing() {
    machine.switchTo(first);
    assertTrue(events.isEmpty());
  }
}
