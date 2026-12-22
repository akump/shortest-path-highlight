package com.shortestpathhighlight;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Draws a box over each row of the open menu that is the next step of Shortest Path's path. */
class HighlightOverlay extends Overlay
{
	private final ShortestPathHighlightPlugin plugin;
	private final ShortestPathHighlightConfig config;

	@Inject
	HighlightOverlay(ShortestPathHighlightPlugin plugin, ShortestPathHighlightConfig config)
	{
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_HIGH);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		final List<String> steps = plugin.getRouteSteps();
		final List<Widget> rows = plugin.getRows();
		if (steps == null || steps.isEmpty() || rows.isEmpty())
		{
			return null;
		}

		final List<String> texts = new ArrayList<>(rows.size());
		for (Widget row : rows)
		{
			texts.add(row.isHidden() ? null : ShortestPathHighlightPlugin.label(row));
		}

		for (Widget target : toHighlight(rows, plugin.pick(steps, texts)))
		{
			final Rectangle box = visibleBounds(target);
			if (box == null)
			{
				continue;
			}
			draw(graphics, box, config);
		}
		return null;
	}

	static void draw(Graphics2D graphics, Rectangle box, ShortestPathHighlightConfig config)
	{
		final Color fill = config.fillColor();
		graphics.setColor(fill);
		graphics.fill(box);
		if (config.outline())
		{
			graphics.setColor(new Color(fill.getRed(), fill.getGreen(), fill.getBlue()));
			graphics.drawRect(box.x, box.y, box.width - 1, box.height - 1);
		}
	}

	/**
	 * What to draw over for the picked rows: only what can be clicked. On a map, a destination's
	 * label and its icon both match, and only the icon is clicked. A picked label that can't be
	 * clicked itself stands for the clickable row under it, as in a list whose text sits on a
	 * button, or for itself if there's none, as in the Portal Nexus list.
	 */
	static List<Widget> toHighlight(List<Widget> rows, List<Integer> picked)
	{
		final List<Widget> clickable = new ArrayList<>();
		final List<Widget> labels = new ArrayList<>();
		for (int index : picked)
		{
			final Widget row = rows.get(index);
			(ShortestPathHighlightPlugin.isClickable(row) ? clickable : labels).add(row);
		}
		if (!clickable.isEmpty())
		{
			return clickable;
		}
		final List<Widget> found = new ArrayList<>();
		for (Widget label : labels)
		{
			final Widget under = clickableUnder(rows, label);
			found.add(under != null ? under : label);
		}
		return found;
	}

	/** The smallest clickable, visible row whose box holds the middle of a label, or null. */
	private static Widget clickableUnder(List<Widget> rows, Widget label)
	{
		final Rectangle box = label.getBounds();
		if (box == null || box.isEmpty())
		{
			return null;
		}
		final double x = box.getCenterX();
		final double y = box.getCenterY();
		Widget best = null;
		long bestArea = Long.MAX_VALUE;
		for (Widget row : rows)
		{
			if (row == label || row.isHidden() || !ShortestPathHighlightPlugin.isClickable(row))
			{
				continue;
			}
			final Rectangle edges = row.getBounds();
			final long area = edges == null ? Long.MAX_VALUE : (long) edges.width * edges.height;
			if (edges != null && edges.contains(x, y) && area < bestArea)
			{
				best = row;
				bestArea = area;
			}
		}
		return best;
	}

	/**
	 * The part of a row that's on screen: rows scrolled out of a list are cut off by the list's edges.
	 * Only lists that scroll cut rows off, since on a map, icons often sit outside the layer holding them.
	 */
	static Rectangle visibleBounds(Widget row)
	{
		Rectangle box = row.getBounds();
		for (Widget parent = row.getParent(); parent != null && box != null; parent = parent.getParent())
		{
			if (parent.getScrollHeight() <= 0 && parent.getScrollWidth() <= 0)
			{
				continue;
			}
			final Rectangle edges = parent.getBounds();
			box = edges == null ? box : box.intersection(edges);
		}
		return box == null || box.isEmpty() ? null : box;
	}
}
