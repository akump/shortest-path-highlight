package com.shortestpathhighlight;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.coords.WorldPoint;

/**
 * Something clicked in the world to take a transport on Shortest Path's path. Shortest Path
 * describes it as "Travel Renu 13350": a menu option, a name and an id. It doesn't say whether that
 * is an NPC or an object, and their ids overlap, so an NPC has to match by name as well.
 */
final class NpcTransport
{
	private static final Pattern INFO = Pattern.compile("^(.+?)\\s+(\\d+)$");
	/** How far from where the path uses it an NPC can be, in tiles, since some wander. */
	private static final int MAX_DISTANCE = 15;

	private final WorldPoint origin;
	/** The menu option and name, as in "Travel Renu". */
	private final String optionAndName;
	private final int id;

	private NpcTransport(WorldPoint origin, String optionAndName, int id)
	{
		this.origin = origin;
		this.optionAndName = optionAndName;
		this.id = id;
	}

	/** Null for a transport that isn't clicked in the world, such as a spell. */
	static NpcTransport parse(Object origin, Object objectInfo)
	{
		if (!(origin instanceof WorldPoint) || !(objectInfo instanceof String))
		{
			return null;
		}
		final Matcher m = INFO.matcher(((String) objectInfo).trim());
		if (!m.matches())
		{
			return null;
		}
		try
		{
			return new NpcTransport((WorldPoint) origin, m.group(1), Integer.parseInt(m.group(2)));
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	/**
	 * Whether an NPC is this one: it's near, has the name, and has either the id or the menu option.
	 * The id alone would miss charter ship crews, who have several ids but are listed under one.
	 *
	 * @param name    the NPC's name, without formatting
	 * @param actions its menu options, some of which may be null
	 */
	boolean matches(int npcId, String name, String[] actions, WorldPoint location)
	{
		if (name == null || name.isEmpty() || location == null || origin.distanceTo2D(location) > MAX_DISTANCE)
		{
			return false;
		}
		final String ending = " " + name;
		if (!optionAndName.regionMatches(true, optionAndName.length() - ending.length(), ending, 0, ending.length()))
		{
			return false;
		}
		if (npcId == id)
		{
			return true;
		}
		final String option = optionAndName.substring(0, optionAndName.length() - ending.length());
		if (actions != null)
		{
			for (String action : actions)
			{
				if (option.equalsIgnoreCase(action))
				{
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public String toString()
	{
		return optionAndName + " " + id + " at " + origin;
	}
}
