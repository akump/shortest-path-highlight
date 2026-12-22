package com.shortestpathhighlight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Works out which rows of an open teleport menu are the next step of Shortest Path's path.
 *
 * <p>Shortest Path names each step the way the menu does, plus some extra: "1: Lookout",
 * "Max cape: Other Teleports: Farming Guild", "Achievement diary cape: 1. Two-pints",
 * "Annakarl Portal". The menu rows have a hotkey in front, which Better Teleport Menu may have
 * changed, and maybe an alternate name: "Demonic Ruins (Annakarl)". Both sides are cut into the
 * names they could mean, and a row is picked when it shares one with the step.
 */
final class RouteMatch
{
	private static final Pattern TAG = Pattern.compile("<[^>]*>");
	/** The hotkey is in its own color. Better Teleport Menu allows combinations, like "Ctrl+F" or "A B". */
	private static final Pattern COLORED_KEY =
		Pattern.compile("^\\s*<col=[0-9a-fA-F]+>([^<]+?)\\s*:?\\s*</col>\\s*:?\\s*(.+)$");
	private static final Pattern PLAIN_KEY = Pattern.compile("^\\S{1,3}\\s*:\\s*(.+)$");
	/** A numbered entry, as in "1. Two-pints". */
	private static final Pattern LIST_NUMBER = Pattern.compile("^[A-Za-z0-9]{1,2}[.)]\\s+");
	/** A leading owner's name, as in "Xeric's Glade", which Shortest Path calls "Glade". */
	private static final Pattern OWNER = Pattern.compile("^\\S+'s\\s+");
	private static final Pattern PORTAL = Pattern.compile("\\s+Portal$", Pattern.CASE_INSENSITIVE);
	private static final Pattern BRACKETED = Pattern.compile("^(.*?)\\s*\\(([^)]*)\\)\\s*$");
	/** Shorter names than this aren't used to match, so single hotkeys like "I" are never mistaken for names. */
	private static final int MIN_KEY_LENGTH = 3;
	/**
	 * Destinations the game names differently from Shortest Path. Xeric's talisman now opens a map
	 * that says "2. Hosidius" where Shortest Path still says "Xeric's Glade" (or "2: Glade" for the
	 * one in the house).
	 */
	private static final Map<String, String> RENAMED = Map.of(
		"glade", "hosidius",
		"inferno", "lovakengj",
		"heart", "kourendcastle",
		"honour", "quidamortem",
		// The quetzal map's name for it
		"camtorum", "camtorumentrance");

	private RouteMatch()
	{
	}

	/**
	 * The rows to highlight: those matching the first step of the path that matches any row.
	 *
	 * @param steps    what Shortest Path shows for each transport on the path, in order
	 * @param rowTexts the text of each row as the menu shows it, or null for a row that's hidden
	 * @return indexes into {@code rowTexts}
	 */
	static List<Integer> pick(List<String> steps, List<String> rowTexts)
	{
		final List<Set<String>> rowKeys = new ArrayList<>(rowTexts.size());
		for (String text : rowTexts)
		{
			rowKeys.add(rowKeys(text));
		}

		for (String step : steps)
		{
			final List<Set<String>> tiers = stepKeys(step);
			int best = Integer.MAX_VALUE;
			List<Integer> found = new ArrayList<>();
			for (int row = 0; row < rowKeys.size(); row++)
			{
				final int tier = firstSharedTier(tiers, rowKeys.get(row));
				if (tier < best)
				{
					best = tier;
					found = new ArrayList<>();
				}
				if (tier == best && tier != Integer.MAX_VALUE)
				{
					found.add(row);
				}
			}
			if (!found.isEmpty())
			{
				return found;
			}
		}
		return Collections.emptyList();
	}

	private static int firstSharedTier(List<Set<String>> tiers, Set<String> keys)
	{
		if (keys.isEmpty())
		{
			return Integer.MAX_VALUE;
		}
		for (int tier = 0; tier < tiers.size(); tier++)
		{
			if (!Collections.disjoint(tiers.get(tier), keys))
			{
				return tier;
			}
		}
		return Integer.MAX_VALUE;
	}

	/**
	 * The names a step could mean, most specific first: the whole step, then each part between
	 * colons. When rows match different parts, the earliest wins, so that for
	 * "I: Respawn Portal: Lumbridge" the Respawn row is picked over the Lumbridge one.
	 */
	static List<Set<String>> stepKeys(String step)
	{
		final List<Set<String>> tiers = new ArrayList<>();
		final String text = removeTags(step).trim();
		final Matcher keyed = PLAIN_KEY.matcher(text);
		tiers.add(withRenames(variants(keyed.matches() ? keyed.group(1) : text)));
		for (String part : text.split(":"))
		{
			tiers.add(withRenames(variants(part)));
		}
		return tiers;
	}

	/** The names a row could mean, or none if it's blank or hidden. */
	static Set<String> rowKeys(String rowText)
	{
		final String name = rowName(rowText);
		return name == null ? Collections.emptySet() : variants(name);
	}

	/** A row's destination, without its hotkey and formatting, or null if it's blank. */
	static String rowName(String rowText)
	{
		if (rowText == null)
		{
			return null;
		}
		String name;
		Matcher m = COLORED_KEY.matcher(rowText);
		if (m.matches())
		{
			name = removeTags(m.group(2));
		}
		else
		{
			name = removeTags(rowText).trim();
			m = PLAIN_KEY.matcher(name);
			if (m.matches())
			{
				name = m.group(1);
			}
		}
		name = name.trim();
		return name.isEmpty() ? null : name;
	}

	/** A name, and the shorter names it could stand for, normalized with {@link #normalize}. */
	private static Set<String> variants(String name)
	{
		final Set<String> found = new LinkedHashSet<>();
		final String trimmed = name.trim();
		add(found, trimmed);

		final String unnumbered = LIST_NUMBER.matcher(trimmed).replaceFirst("");
		add(found, unnumbered);
		add(found, PORTAL.matcher(unnumbered).replaceFirst(""));
		add(found, OWNER.matcher(unnumbered).replaceFirst(""));

		// "Demonic Ruins (Annakarl)", "Fairy Ring - AIQ (Mudskipper Point)"
		final Matcher bracketed = BRACKETED.matcher(unnumbered);
		if (bracketed.matches())
		{
			add(found, bracketed.group(1));
			add(found, PORTAL.matcher(bracketed.group(1)).replaceFirst(""));
			add(found, bracketed.group(2));
		}
		for (String side : unnumbered.split(" - "))
		{
			add(found, side);
		}
		return found;
	}

	private static Set<String> withRenames(Set<String> keys)
	{
		for (String key : new ArrayList<>(keys))
		{
			final String renamed = RENAMED.get(key);
			if (renamed != null)
			{
				keys.add(renamed);
			}
		}
		return keys;
	}

	private static void add(Set<String> keys, String name)
	{
		final String key = normalize(name);
		if (key.length() >= MIN_KEY_LENGTH)
		{
			keys.add(key);
		}
	}

	/** Lower case letters and digits only, so "Champions' Guild" and "Champions Guild" are the same. */
	static String normalize(String name)
	{
		final StringBuilder sb = new StringBuilder();
		for (char c : removeTags(name).toLowerCase(Locale.ROOT).toCharArray())
		{
			if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9'))
			{
				sb.append(c);
			}
		}
		return sb.toString();
	}

	private static String removeTags(String text)
	{
		return TAG.matcher(text).replaceAll("");
	}
}
