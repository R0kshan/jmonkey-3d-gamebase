package org.project.r0kshan.menu;

import com.jme3.asset.AssetManager;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.material.Material;
import com.jme3.material.RenderState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Quad;

/** Draws a menu page as flat panels and text for the GUI node. */
public class MenuView {
  private static final String FONT_PATH = "Interface/Fonts/Default.fnt";
  private static final String UNSHADED = "Common/MatDefs/Misc/Unshaded.j3md";
  private static final ColorRGBA SHADE = new ColorRGBA(0.02f, 0.03f, 0.05f, 0.8f);
  private static final ColorRGBA ROW = new ColorRGBA(0.14f, 0.17f, 0.21f, 0.92f);
  private static final ColorRGBA HOVERED_ROW = new ColorRGBA(0.27f, 0.42f, 0.58f, 0.95f);
  private static final ColorRGBA DISABLED_ROW = new ColorRGBA(0.1f, 0.11f, 0.12f, 0.8f);
  private static final ColorRGBA DISABLED_TEXT = new ColorRGBA(0.42f, 0.44f, 0.46f, 1f);
  private static final float TITLE_SCALE = 2f;
  private static final float TEXT_INSET = 18f;
  private static final float PANEL_DEPTH = 1f;
  private static final float TEXT_DEPTH = 2f;

  private final AssetManager assets;
  private final BitmapFont font;

  /** Creates a view drawing with jME's default font. */
  public MenuView(final AssetManager assets) {
    this.assets = assets;
    this.font = assets.loadFont(FONT_PATH);
  }

  /** The page behind a dimmed screen, with the hovered row (or -1) highlighted. */
  public Node draw(final MenuPage page, final MenuLayout layout, final int hovered) {
    final Node node = new Node("MenuPage");
    node.attachChild(panel("Shade", layout.screenWidth(), layout.screenHeight(), SHADE));
    final BitmapText title = text(page.title(), ColorRGBA.White, TITLE_SCALE * layout.scale());
    title.setLocalTranslation((layout.screenWidth() - title.getLineWidth()) / 2, layout.top(),
        TEXT_DEPTH);
    node.attachChild(title);
    for (int row = 0; row < page.items().size(); row++) {
      node.attachChild(drawRow(page.items().get(row), layout, row, row == hovered));
    }
    return node;
  }

  private Node drawRow(final MenuItem item, final MenuLayout layout, final int row,
      final boolean hovered) {
    final boolean enabled = item.isEnabled();
    final ColorRGBA color = enabled ? hoverColor(hovered) : DISABLED_ROW;
    final Node node = new Node("MenuRow" + row);
    node.attachChild(panel("Row", layout.rowWidth(), layout.rowHeight(), color));
    final ColorRGBA textColor = enabled ? ColorRGBA.White : DISABLED_TEXT;
    final BitmapText label = text(item.label(), textColor, layout.scale());
    final BitmapText value = text(item.value(), textColor, layout.scale());
    final float baseline = (layout.rowHeight() + label.getLineHeight()) / 2;
    final float labelLeft = item.value().isEmpty()
        ? (layout.rowWidth() - label.getLineWidth()) / 2 : TEXT_INSET;
    label.setLocalTranslation(labelLeft, baseline, TEXT_DEPTH);
    value.setLocalTranslation(layout.rowWidth() - TEXT_INSET - value.getLineWidth(), baseline,
        TEXT_DEPTH);
    node.attachChild(label);
    node.attachChild(value);
    node.setLocalTranslation(layout.rowLeft(), layout.rowBottom(row), PANEL_DEPTH);
    return node;
  }

  private static ColorRGBA hoverColor(final boolean hovered) {
    return hovered ? HOVERED_ROW : ROW;
  }

  private Geometry panel(final String name, final float width, final float height,
      final ColorRGBA color) {
    final Material material = new Material(assets, UNSHADED);
    material.setColor("Color", color);
    material.getAdditionalRenderState().setBlendMode(RenderState.BlendMode.Alpha);
    final Geometry panel = new Geometry(name, new Quad(width, height));
    panel.setMaterial(material);
    return panel;
  }

  private BitmapText text(final String content, final ColorRGBA color, final float scale) {
    final BitmapText text = new BitmapText(font);
    text.setSize(font.getCharSet().getRenderedSize() * scale);
    text.setText(content);
    text.setColor(color);
    return text;
  }
}
