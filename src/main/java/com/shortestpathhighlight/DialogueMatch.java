package com.shortestpathhighlight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Works out which option in the chatbox takes the next step of Shortest Path's path.
 *
 * <p>An option can be worded more loosely than a menu's row: "Wintertodt Camp" for Shortest Path's
 * "Games necklace: Wintertodt", or "Yes" to "Teleport to Burthorpe?". So when no option has the step's
 * own name, one that contains it is looked for, and then a "Yes" to a question that does.
 */
final class DialogueMatch
{
	/** Shorter option texts than this, like "Yes" and "No", are never taken for part of a destination. */
	private static final int MIN_OPTION_LENGTH = 4;
	/** Destinations that say nothing about where they lead, as in "Crafting cape: Teleport". */
	private static final Set<String> VAGUE = Set.of("teleport", "yes", "no", "okay");

	private DialogueMatch()
	{
	}

	/**
	 * @param steps what Shortest Path shows for each step that starts near the player, in order
	 * @param texts the chatbox's lines: the question, then its options. Any may be null
	 * @return indexes into {@code texts}
	 */
	static List<Integer> pick(List<String> steps, List<String> texts)
	{
		if (texts.isEmpty())
		{
			return Collections.emptyList();
		}
		final List<String> options = new ArrayList<>(texts);
		// The question isn't an option
		options.set(0, null);

		for (String step : steps)
		{
			final List<Integer> exact = RouteMatch.pick(List.of(step), options);
			if (!exact.isEmpty())
			{
				return exact;
			}
			final String destination = destination(step);
			if (destination.isEmpty() || VAGUE.contains(destination))
			{
				continue;
			}
			final List<Integer> loose = new ArrayList<>();
			final List<Integer> yes = new ArrayList<>();
			for (int i = 1; i < options.size(); i++)
			{
				final String option = words(options.get(i));
				if (contains(option, destination)
					|| (option.length() >= MIN_OPTION_LENGTH && !VAGUE.contains(option) && contains(destination, option)))
				{
					loose.add(i);
				}
				if (contains(option, "yes") && option.startsWith("yes"))
				{
					yes.add(i);
				}
			}
			// With more than one it's a guess, so none is better
			if (loose.size() == 1)
			{
				return loose;
			}
			if (loose.isEmpty() && yes.size() == 1 && contains(words(texts.get(0)), destination))
			{
				return yes;
			}
		}
		return Collections.emptyList();
	}

	/** The last part of a step, which is where it leads: "Wintertodt" for "Games necklace: Wintertodt". */
	private static String destination(String step)
	{
		final List<String> parts = Arrays.asList(step.split(":"));
		return parts.isEmpty() ? "" : words(parts.get(parts.size() - 1).trim().replaceFirst("^[A-Za-z0-9][.)]\\s+", ""));
	}

	/** Lower case words with single spaces between them, without formatting, punctuation or a leading "the". */
	private static String words(String text)
	{
		if (text == null)
		{
			return "";
		}
		return text.replaceAll("<[^>]*>", "").toLowerCase(Locale.ROOT)
			.replaceAll("['\u2019]", "").replaceAll("[^a-z0-9]+", " ").trim().replaceFirst("^the ", "");
	}

	/** Whether whole words of one text are in another. */
	private static boolean contains(String text, String part)
	{
		return !part.isEmpty() && (" " + text + " ").contains(" " + part + " ");
	}
}
