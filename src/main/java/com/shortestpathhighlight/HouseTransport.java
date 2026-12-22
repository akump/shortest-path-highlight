package com.shortestpathhighlight;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Something clicked in a player's house to take the next step of Shortest Path's path. Every house is
 * the same tile to Shortest Path, so where a thing stands says nothing: it's matched by id or name.
 */
final class HouseTransport
{
	private static final Pattern INFO = Pattern.compile("^(.+?)\\s+(\\d+)$");
	private static final String NEXUS = "portal nexus";
	/** The way out of the house, which Shortest Path names after the portal outside. */
	private static final String EXIT_INFO = "home portal";
	private static final String EXIT_NAME = "portal";
	private static final String JEWELLERY_BOX = " jewellery box";
	/** A fairy ring and a spirit tree in one. */
	private static final String SPIRIT_RING = "spiritual fairy tree";

	/** How well a thing in the house fits the step. */
	enum Fit
	{
		NONE,
		/** The portal nexus, which can stand in for a portal the house doesn't have. */
		NEXUS,
		EXACT
	}

	/** The menu option and name in lower case, as in "enter annakarl portal". */
	private final String optionAndName;
	private final int id;

	private HouseTransport(String optionAndName, int id)
	{
		this.optionAndName = optionAndName;
		this.id = id;
	}

	static HouseTransport parse(String objectInfo)
	{
		final Matcher m = INFO.matcher(objectInfo == null ? "" : objectInfo.trim());
		if (!m.matches())
		{
			return null;
		}
		try
		{
			return new HouseTransport(m.group(1).toLowerCase(Locale.ROOT), Integer.parseInt(m.group(2)));
		}
		catch (NumberFormatException e)
		{
			return null;
		}
	}

	/**
	 * What could be clicked for the first step of the path that leaves from inside a house, or none.
	 * There can be several: a portal is listed once for each kind of frame it can be in.
	 */
	static List<HouseTransport> next(List<RouteStep> steps)
	{
		final List<HouseTransport> found = new ArrayList<>();
		RouteStep first = null;
		for (RouteStep step : steps)
		{
			if (!RouteStep.isInHouse(step.origin))
			{
				continue;
			}
			if (first == null)
			{
				first = step;
			}
			final HouseTransport parsed = parse(step.objectInfo);
			if (parsed != null && Objects.equals(first.destination, step.destination))
			{
				found.add(parsed);
			}
		}
		return found;
	}

	static Fit best(Collection<HouseTransport> transports, int objectId, int shownId, String name)
	{
		Fit best = Fit.NONE;
		for (HouseTransport transport : transports)
		{
			final Fit fit = transport.fit(objectId, shownId, name);
			best = fit.compareTo(best) > 0 ? fit : best;
		}
		return best;
	}

	/**
	 * @param objectId the object's id
	 * @param shownId  the id of what it currently looks like, which is the same for most objects
	 * @param name     its name, without formatting
	 */
	Fit fit(int objectId, int shownId, String name)
	{
		if (objectId == id || shownId == id)
		{
			return Fit.EXACT;
		}
		final String lower = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
		if (lower.isEmpty())
		{
			return Fit.NONE;
		}
		if (lower.equals(EXIT_NAME) || optionAndName.equals(EXIT_INFO))
		{
			// Every portal's name ends in "Portal", but only the way out is called just that
			return lower.equals(EXIT_NAME) && optionAndName.equals(EXIT_INFO) ? Fit.EXACT : Fit.NONE;
		}
		if (optionAndName.endsWith(" " + lower))
		{
			return Fit.EXACT;
		}
		if (optionAndName.endsWith(JEWELLERY_BOX) && lower.endsWith(JEWELLERY_BOX))
		{
			// Shortest Path lists a teleport under the most basic box that has it
			return Fit.EXACT;
		}
		if (lower.equals(SPIRIT_RING) && (optionAndName.endsWith(" fairy ring") || optionAndName.endsWith(" spirit tree")))
		{
			return Fit.EXACT;
		}
		return lower.equals(NEXUS) && optionAndName.endsWith(" portal") ? Fit.NEXUS : Fit.NONE;
	}

	@Override
	public String toString()
	{
		return optionAndName + " " + id;
	}
}
