package com.shortestpathhighlight;

import net.runelite.api.coords.WorldPoint;

/** One transport on Shortest Path's path, as its "result" message describes it. Any part may be null. */
final class RouteStep
{
	/** Where Shortest Path keeps every house, whichever town it's in: its corners, both inclusive. */
	private static final int HOUSE_MIN_X = 1856;
	private static final int HOUSE_MAX_X = 2047;
	private static final int HOUSE_MIN_Y = 7040;
	private static final int HOUSE_MAX_Y = 7111;

	/** The tile it's taken from: for a teleport, the tile the path casts it on. */
	final WorldPoint origin;
	final WorldPoint destination;
	/** What's clicked in the world, as in "Travel Renu 13350": a menu option, a name and an id. */
	final String objectInfo;
	/** What's picked in a menu, as in "K: Miscellania". */
	final String displayInfo;

	RouteStep(WorldPoint origin, WorldPoint destination, String objectInfo, String displayInfo)
	{
		this.origin = origin;
		this.destination = destination;
		this.objectInfo = objectInfo;
		this.displayInfo = displayInfo;
	}

	/**
	 * Whether it's taken from near here. Everywhere in a house counts as near, since every way out
	 * of one starts from the same tile on Shortest Path's map.
	 */
	boolean startsNear(WorldPoint here, int distance)
	{
		if (origin == null || here == null)
		{
			return false;
		}
		return isInHouse(origin) ? isInHouse(here) : origin.distanceTo2D(here) <= distance;
	}

	/** Whether a place, with instances turned back into what they copy, is in a player's house. */
	static boolean isInHouse(WorldPoint place)
	{
		return place != null && place.getX() >= HOUSE_MIN_X && place.getX() <= HOUSE_MAX_X
			&& place.getY() >= HOUSE_MIN_Y && place.getY() <= HOUSE_MAX_Y;
	}
}
