package com.shortestpathhighlight;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(ShortestPathHighlightConfig.GROUP)
public interface ShortestPathHighlightConfig extends Config
{
	String GROUP = "shortestpathhighlight";

	@Alpha
	@ConfigItem(
		keyName = "fillColor",
		name = "Fill colour",
		description = "The colour drawn over whatever there is to click. Make it see-through to keep the text readable",
		position = 1
	)
	default Color fillColor()
	{
		// Quest Helper's cyan, but more see-through: #2300FFFF
		return new Color(0, 255, 255, 0x23);
	}

	@ConfigItem(
		keyName = "outline",
		name = "Outline",
		description = "Draw a solid border around it as well, in the fill colour",
		position = 2
	)
	default boolean outline()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightNpcs",
		name = "Highlight NPCs",
		description = "Highlight NPCs that are part of the path, such as Renu, ship captains and gnome glider pilots",
		position = 3
	)
	default boolean highlightNpcs()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightHouse",
		name = "Highlight house teleports",
		description = "Highlight what to click in a player-owned house: its portals, portal nexus, jewellery box, mounted items, fairy ring and spirit tree",
		position = 4
	)
	default boolean highlightHouse()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightDialogue",
		name = "Highlight chat options",
		description = "Highlight the chat option to pick when a teleport or an NPC on the path asks where to go",
		position = 5
	)
	default boolean highlightDialogue()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightMinigames",
		name = "Highlight minigame teleports",
		description = "When the path starts with a minigame teleport, highlight each click to it: the Grouping tab, the minigame and the Teleport button",
		position = 6
	)
	default boolean highlightMinigames()
	{
		return true;
	}
}
