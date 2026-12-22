package com.shortestpathhighlight;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class DialogueMatchTest
{
	private static void check(String step, int expected, String... texts)
	{
		assertEquals(expected < 0 ? List.of() : List.of(expected),
			DialogueMatch.pick(List.of(step), Arrays.asList(texts)));
	}

	@Test
	public void namesTheDestination()
	{
		check("Amulet of glory: Edgeville", 1, "Where would you like to teleport to?",
			"Edgeville", "Karamja", "Draynor Village", "Al Kharid", "Nowhere");
		check("Rat Pits Minigame Teleport: 3. Keldagrim", 3, "Select an option",
			"Ardougne", "Varrock", "Keldagrim", "Port Sarim");
	}

	@Test
	public void givesTheOptionItself()
	{
		check("2: Travel into the chasm.", 2, "Select an option",
			"Travel across the chasm.", "Travel into the chasm.", "Cancel");
		check("Yes.", 1, "Select an option", "Yes.", "No.");
	}

	@Test
	public void looserWording()
	{
		check("Games necklace: Wintertodt", 4, "Where would you like to teleport to?",
			"Burthorpe", "Barbarian Outpost", "Corporeal Beast", "Wintertodt Camp", "More...");
		check("Ring of wealth: Falador Park", 3, "Where would you like to teleport to?",
			"Miscellania", "Grand Exchange", "Falador", "Dondakan");
		check("Slayer ring: Fremennik", 2, "Select an option", "Teleport to the Slayer Tower",
			"Teleport to the Fremennik Slayer Dungeon");
	}

	@Test
	public void confirmsOnlyTheDestination()
	{
		check("Games necklace: Burthorpe", 1, "Teleport to Burthorpe?", "Yes", "No");
		check("Games necklace: Burthorpe", -1, "Drop your necklace?", "Yes", "No");
		check("Crafting cape: Teleport", -1, "Teleport into the Wilderness?", "Yes, teleport me", "No");
	}

	@Test
	public void neverGuesses()
	{
		check("Varrock Teleport", -1, "Varrock Teleport", "Tell me more", "Goodbye");
		check("Slayer ring: Stronghold", -1, "Select an option", "Gnome Stronghold", "Stronghold of Security");
		check("Edgeville", -1);
		check("Edgeville", -1, null, null, "Goodbye");
		assertEquals(List.of(), DialogueMatch.pick(List.of(), List.of("Select an option", "Yes")));
	}
}
