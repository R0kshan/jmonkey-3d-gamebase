package org.project.r0kshan.interaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jme3.font.BitmapText;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.project.r0kshan.Headless;

/** Picking what the player can interact with, showing its prompt and doing it. */
public class InteractionStateTest {
  private final Vector3f feet = new Vector3f();
  private final Vector3f facing = new Vector3f(0, 0, 1);
  private final List<String> done = new ArrayList<>();
  private Headless<Headless.EmptyApp> game;
  private InteractionState interactions;

  @BeforeEach
  protected void setUp() {
    game = Headless.launch();
    interactions = new InteractionState(feet::clone, facing::clone, () -> "E");
    game.run(() -> game.app().getStateManager().attach(interactions));
    game.frames(2);
  }

  @AfterEach
  protected void tearDown() {
    game.close();
  }

  private void place(final String verb, final float x, final float z) {
    final Node thing = new Node(verb);
    thing.setLocalTranslation(x, 0.5f, z);
    thing.addControl(new InteractionControl(verb, interaction -> done.add(verb)));
    game.run(() -> game.app().getRootNode().attachChild(thing));
    game.frames(2);
  }

  private String target() {
    return game.call(() -> interactions.getTarget().map(InteractionControl::getVerb)
        .orElse("none"));
  }

  private String prompt() {
    final BitmapText text = game.call(() -> (BitmapText) game.app().getGuiNode()
        .getChild(InteractionState.PROMPT_NAME));
    return game.call(text::getText);
  }

  @Test
  public void testNothingNearMeansNoTarget() {
    assertEquals("none", target());
  }

  @Test
  public void testSomethingInFrontAndInReachIsTheTarget() {
    place("Open", 0f, 1.5f);
    assertEquals("Open", target());
  }

  @Test
  public void testSomethingBehindIsIgnored() {
    place("Open", 0f, -1.5f);
    assertEquals("none", target());
  }

  @Test
  public void testSomethingOutOfReachIsIgnored() {
    place("Open", 0f, InteractionState.REACH + 0.5f);
    assertEquals("none", target());
  }

  @Test
  public void testSomethingFarToTheSideIsIgnored() {
    place("Open", 1.5f, 0.3f);
    assertEquals("none", target());
  }

  @Test
  public void testTheNearestIsTheTarget() {
    place("Far", 0f, 2f);
    place("Near", 0.3f, 1f);
    assertEquals("Near", target());
  }

  @Test
  public void testPromptShowsTheKeyAndTheVerb() {
    place("Open", 0f, 1.5f);
    assertEquals("E   Open", prompt());
  }

  @Test
  public void testNoTargetNoPrompt() {
    assertEquals("", prompt());
  }

  @Test
  public void testInteractDoesTheTargetsAction() {
    place("Open", 0f, 1.5f);
    game.run(interactions::interact);
    assertEquals(List.of("Open"), done);
  }

  @Test
  public void testInteractWithNoTargetDoesNothing() {
    game.run(interactions::interact);
    assertTrue(done.isEmpty());
  }

  @Test
  public void testDisabledStateDoesNothing() {
    place("Open", 0f, 1.5f);
    game.run(() -> interactions.setEnabled(false));
    game.run(interactions::interact);
    assertTrue(done.isEmpty());
  }

  @Test
  public void testDisabledControlIsNoTarget() {
    place("Open", 0f, 1.5f);
    game.run(() -> game.app().getRootNode().getChild("Open")
        .getControl(InteractionControl.class).setEnabled(false));
    game.frames(2);
    assertEquals("none", target());
  }

  @Test
  public void testActionLearnsWhereThePlayerStandsAndFaces() {
    final List<Interaction> seen = new ArrayList<>();
    final Node thing = new Node("Look");
    thing.setLocalTranslation(0f, 0f, 1f);
    thing.addControl(new InteractionControl("Look", seen::add));
    game.run(() -> game.app().getRootNode().attachChild(thing));
    game.frames(2);
    game.run(interactions::interact);
    assertEquals(new Interaction(new Vector3f(), new Vector3f(0, 0, 1)), seen.get(0));
  }
}
