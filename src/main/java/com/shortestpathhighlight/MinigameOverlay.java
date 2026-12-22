package com.shortestpathhighlight;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Draws over the next click to a minigame teleport on Shortest Path's path: the chat channels' side
 * panel, its Grouping tab, the list of minigames, the minigame, then the Teleport button.
 */
@Singleton
class MinigameOverlay extends Overlay
{
	private static final Logger log = LoggerFactory.getLogger(MinigameOverlay.class);

	/** "Rat Pits Minigame Teleport: 1. Ardougne" */
	private static final Pattern STEP = Pattern.compile("^(.+?)\\s+Minigame Teleport\\b.*$", Pattern.CASE_INSENSITIVE);
	/** How near the player has to be to where the path uses the teleport, so it's the next thing to do. */
	private static final int MAX_DISTANCE = 15;

	/** The chat channels' number among the side panels, and Grouping's among its tabs. */
	private static final int CHANNELS_PANEL = 7;
	private static final int GROUPING_TAB = 3;
	/** The button that opens the chat channels, for each layout of the game's window. */
	private static final int[] CHANNELS_BUTTONS = {
		InterfaceID.Toplevel.STONE7, InterfaceID.ToplevelOsrsStretch.STONE7, InterfaceID.ToplevelPreEoc.STONE7};
	/** The Grouping tab, without and with a tab for a group ironman's group. */
	private static final int[] GROUPING_TABS = {InterfaceID.SideChannels.TAB_3, InterfaceID.SideChannelsLarge.TAB_3};

	private final Client client;
	private final ShownRoute route;
	private final ShortestPathHighlightConfig config;

	/** The minigame to teleport to, or null. */
	private String minigame;
	/** Whether the open list was scrolled to the minigame already, so the player can scroll away. */
	private boolean scrolled;

	@Inject
	MinigameOverlay(Client client, ShownRoute route, ShortestPathHighlightConfig config)
	{
		this.client = client;
		this.route = route;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
		setPriority(PRIORITY_HIGH);
	}

	void forget()
	{
		minigame = null;
		scrolled = false;
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final Player player = client.getLocalPlayer();
		final String before = minigame;
		minigame = !config.highlightMinigames() || player == null ? null
			: minigame(route.getTransports(), WorldPoint.fromLocalInstance(client, player.getLocalLocation()));
		if (!Objects.equals(before, minigame))
		{
			log.debug("Minigame to teleport to: {}", minigame);
		}
	}

	/** The minigame the path teleports to from about here, or null. */
	static String minigame(List<RouteStep> steps, WorldPoint here)
	{
		for (RouteStep step : steps)
		{
			final Matcher m = STEP.matcher(step.displayInfo == null ? "" : step.displayInfo.trim());
			if (m.matches() && step.startsNear(here, MAX_DISTANCE))
			{
				return m.group(1);
			}
		}
		return null;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (minigame == null)
		{
			return null;
		}
		final Widget next = next();
		final Rectangle box = next == null ? null : HighlightOverlay.visibleBounds(next);
		if (box != null)
		{
			HighlightOverlay.draw(graphics, box, config);
		}
		return null;
	}

	private Widget next()
	{
		if (client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL) != CHANNELS_PANEL)
		{
			scrolled = false;
			return firstVisible(CHANNELS_BUTTONS);
		}
		if (client.getVarbitValue(VarbitID.SIDE_CHANNELS_TAB_SELECTED) != GROUPING_TAB)
		{
			scrolled = false;
			return firstVisible(GROUPING_TABS);
		}
		final Widget selected = client.getWidget(InterfaceID.Grouping.CURRENTGAME);
		if (selected != null && isMinigame(selected.getText()))
		{
			scrolled = false;
			return firstVisible(InterfaceID.Grouping.TELEPORT);
		}
		final Widget list = firstVisible(InterfaceID.Grouping.DROPDOWN_CONTENTS);
		if (list == null)
		{
			scrolled = false;
			return firstVisible(InterfaceID.Grouping.DROPDOWN_TOP);
		}
		final Widget[] entries = list.getDynamicChildren();
		if (entries != null)
		{
			for (Widget entry : entries)
			{
				if (entry != null && isMinigame(entry.getText()))
				{
					scrollTo(list, entry);
					return entry;
				}
			}
		}
		return null;
	}

	private boolean isMinigame(String text)
	{
		return text != null && RouteMatch.normalize(text).equals(RouteMatch.normalize(minigame));
	}

	private Widget firstVisible(int... components)
	{
		for (int component : components)
		{
			final Widget widget = client.getWidget(component);
			if (widget != null && !widget.isHidden())
			{
				return widget;
			}
		}
		return null;
	}

	/** Scrolls the list so the minigame is in the middle, once each time it's opened. */
	private void scrollTo(Widget list, Widget entry)
	{
		if (scrolled)
		{
			return;
		}
		scrolled = true;
		final int most = Math.max(0, list.getScrollHeight() - list.getHeight());
		final int y = Math.max(0, Math.min(most, entry.getRelativeY() - (list.getHeight() - entry.getHeight()) / 2));
		if (y != list.getScrollY())
		{
			list.setScrollY(y);
			list.revalidateScroll();
			client.runScript(ScriptID.UPDATE_SCROLLBAR, InterfaceID.Grouping.DROPDOWN_SCROLLBAR, list.getId(), y);
		}
	}
}
