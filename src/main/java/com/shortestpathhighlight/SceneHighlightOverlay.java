package com.shortestpathhighlight;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Shape;
import javax.inject.Inject;
import net.runelite.api.NPC;
import net.runelite.api.TileObject;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Draws over each NPC, and each thing in your house, that takes you somewhere on Shortest Path's path. */
class SceneHighlightOverlay extends Overlay
{
	private static final BasicStroke OUTLINE = new BasicStroke(2);

	private final NpcHighlighter npcHighlighter;
	private final HouseHighlighter houseHighlighter;
	private final ShortestPathHighlightConfig config;

	@Inject
	SceneHighlightOverlay(NpcHighlighter npcHighlighter, HouseHighlighter houseHighlighter,
		ShortestPathHighlightConfig config)
	{
		this.npcHighlighter = npcHighlighter;
		this.houseHighlighter = houseHighlighter;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		for (NPC npc : npcHighlighter.getNpcs())
		{
			draw(graphics, npc.getConvexHull());
		}
		for (TileObject object : houseHighlighter.getVisible())
		{
			draw(graphics, object.getClickbox());
		}
		return null;
	}

	private void draw(Graphics2D graphics, Shape shape)
	{
		if (shape == null)
		{
			return;
		}
		final Color fill = config.fillColor();
		graphics.setColor(fill);
		graphics.fill(shape);
		if (config.outline())
		{
			graphics.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue()));
			graphics.setStroke(OUTLINE);
			graphics.draw(shape);
		}
	}
}
