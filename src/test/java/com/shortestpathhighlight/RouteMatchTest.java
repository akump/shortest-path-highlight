package com.shortestpathhighlight;

import static org.junit.Assert.assertEquals;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class RouteMatchTest
{
	private static List<Integer> pick(List<String> steps, String... rows)
	{
		return RouteMatch.pick(steps, Arrays.asList(rows));
	}

	private static List<Integer> rows(Integer... rows)
	{
		return Arrays.asList(rows);
	}

	@Test
	public void readsRowsAsBetterTeleportMenuWritesThem()
	{
		assertEquals("Lookout", RouteMatch.rowName("<col=735a28>1</col>: Lookout"));
		assertEquals("Gnome Stronghold", RouteMatch.rowName("<col=ffffff>2</col>: Gnome Stronghold"));
		assertEquals("Warriors' Guild", RouteMatch.rowName("<col=735a28>Ctrl+F</col>: <shad=ffffff>Warriors' Guild"));
		assertEquals("Kandarin Monastery", RouteMatch.rowName("<col=735a28>A B</col>: Kandarin Monastery"));
		assertEquals("Demonic Ruins (Annakarl)", RouteMatch.rowName("Demonic Ruins (Annakarl)"));
		assertEquals("Port Sarim", RouteMatch.rowName("<col=735a28>7</col>: <col=5f5f5f>Port Sarim"));
		assertEquals(null, RouteMatch.rowName(""));
		assertEquals(null, RouteMatch.rowName(null));
	}

	@Test
	public void spiritTree()
	{
		final List<String> steps = List.of("4: Grand Exchange");
		assertEquals(rows(1), pick(steps,
			"<col=735a28>1</col>: Tree Gnome Village",
			"<col=735a28>Q</col>: Grand Exchange",
			"<col=735a28>C</col>: Your house"));
		assertEquals(rows(1), pick(List.of("C: Your house"),
			"<col=735a28>4</col>: Grand Exchange", "<col=735a28>C</col>: Your house"));
	}

	@Test
	public void jewelleryBox()
	{
		assertEquals(rows(2), pick(List.of("K: Miscellania"),
			"<col=735a28>A</col>: Warriors' Guild",
			"<col=735a28>B</col>: Champions' Guild",
			"<col=735a28>K</col>: Miscellania"));
	}

	@Test
	public void ornateJewelleryBox()
	{
		// Every teleport an ornate box has, the basic and fancy ones too, as Shortest Path names them
		final String[] steps = {
			"1: Emir's Arena", "2: Castle Wars", "3: Ferox Enclave", "4: Fortis Colosseum", "5: Burthorpe",
			"6: Barbarian Outpost", "7: Corporeal Beast", "8: Chasm of Tears", "9: Wintertodt Camp",
			"A: Warriors' Guild", "B: Champions' Guild", "C: Monastery", "D: Ranging Guild", "E: Fishing Guild",
			"F: Mining Guild", "G: Crafting Guild", "H: Cooking Guild", "I: Woodcutting Guild", "J: Farming Guild",
			"K: Miscellania", "L: Grand Exchange", "M: Falador Park", "N: Dondakan's Rock", "O: Edgeville",
			"P: Karamja", "Q: Draynor Village", "R: Al Kharid"};
		final String[] rows = new String[steps.length];
		for (int i = 0; i < steps.length; i++)
		{
			final String[] keyAndName = steps[i].split(": ", 2);
			rows[i] = "<col=735a28>" + keyAndName[0] + "</col>: " + keyAndName[1];
		}
		for (int i = 0; i < steps.length; i++)
		{
			assertEquals(steps[i], rows(i), pick(List.of(steps[i]), rows));
		}
		// Better Teleport Menu's own hotkeys don't matter
		rows[23] = "<col=735a28>Ctrl+E</col>: Edgeville";
		assertEquals(rows(23), pick(List.of("O: Edgeville"), rows));
	}

	@Test
	public void itemMenus()
	{
		assertEquals(rows(0), pick(List.of("Construction cape: Rimmington"),
			"<col=735a28>1</col>: Rimmington", "<col=735a28>2</col>: Taverley"));
		assertEquals(rows(1), pick(List.of("Achievement diary cape: 2. Jarr"),
			"<col=735a28>1</col>: Two-pints", "<col=735a28>2</col>: Jarr"));
		// Shortest Path leaves out whose place it is
		assertEquals(rows(1), pick(List.of("2: Glade"),
			"<col=735a28>1</col>: Xeric's Look-out", "<col=735a28>2</col>: Xeric's Glade"));
		assertEquals(rows(0), pick(List.of("1: Lookout"),
			"<col=735a28>1</col>: Xeric's Look-out", "<col=735a28>2</col>: Xeric's Glade"));
	}

	@Test
	public void xericsTalismanMap()
	{
		// The map's labels, which have new names Shortest Path doesn't use yet
		final String[] labels = {"1. Lookout", "2. Hosidius", "3. Lovakengj", "4. Kourend Castle", "5. Quidamortem"};
		assertEquals(rows(0), pick(List.of("Xeric's talisman: 1. Xeric's Lookout"), labels));
		assertEquals(rows(1), pick(List.of("Xeric's talisman: 2. Xeric's Glade"), labels));
		assertEquals(rows(2), pick(List.of("Xeric's talisman: 3. Xeric's Inferno"), labels));
		assertEquals(rows(3), pick(List.of("Xeric's talisman: 4. Xeric's Heart"), labels));
		assertEquals(rows(4), pick(List.of("Xeric's talisman: 5. Xeric's Honour"), labels));
		// The one mounted in a house
		assertEquals(rows(1), pick(List.of("2: Glade"), labels));
	}

	@Test
	public void magicMushtrees()
	{
		final String[] buttons = {"1. House on the Hill", "2. Verdant Valley", "3. Sticky Swamp", "4. Mushroom Meadow"};
		assertEquals(rows(1), pick(List.of("2. Verdant Valley"), buttons));
		assertEquals(rows(3), pick(List.of("4. Mushroom Meadow"), buttons));
	}

	@Test
	public void quetzalMap()
	{
		// Each icon's one menu option, as the whistle's map has them
		final String[] icons = {"Civitas illa Fortis", "The Teomat", "Sunset Coast", "Hunter Guild",
			"Cam Torum Entrance", "Colossal Wyrm Remains", "Outer Fortis", "Fortis Colosseum", "Aldarin",
			"Quetzacalli Gorge", "Salvager Overlook", "Tal Teklan", "Auburnvale", "Kastori", "Close"};
		for (int i = 0; i < icons.length - 1; i++)
		{
			final String place = i == 4 ? "Cam Torum" : icons[i];
			assertEquals(place, rows(i), pick(List.of("Quetzal whistle: " + place), icons));
		}
		assertEquals(rows(3), pick(List.of("Perfected quetzal whistle(i): Hunter Guild"), icons));
		// From Renu, the step is the bare name
		assertEquals(rows(8), pick(List.of("Aldarin"), icons));
	}

	@Test
	public void submenuThenDestination()
	{
		final List<String> steps = List.of("Max cape: Other Teleports: Farming Guild");
		assertEquals(rows(1), pick(steps,
			"<col=735a28>1</col>: Fishing Teleports",
			"<col=735a28>2</col>: Other Teleports",
			"<col=735a28>3</col>: POH Portals"));
		assertEquals(rows(1), pick(steps,
			"<col=735a28>1</col>: Black chinchompa",
			"<col=735a28>2</col>: Farming Guild"));
	}

	@Test
	public void portalNexus()
	{
		assertEquals(rows(1), pick(List.of("Z: Varrock Portal"),
			"<col=735a28>1</col>: Lumbridge", "<col=735a28>Z</col>: Varrock"));
		// Better Teleport Menu's alternate names keep the original in brackets
		assertEquals(rows(0), pick(List.of("Annakarl Portal"),
			"<col=735a28>F</col>: Demonic Ruins (Annakarl)", "<col=735a28>G</col>: Ghorrock"));
		// The respawn portal names its place too, which mustn't pick the Lumbridge teleport
		assertEquals(rows(1), pick(List.of("I: Respawn Portal: Lumbridge"),
			"<col=735a28>1</col>: Lumbridge", "<col=735a28>I</col>: Respawn"));
	}

	@Test
	public void firstMatchingStepWins()
	{
		final List<String> steps = List.of("Teleport to House", "", "5: Feldip Hills", "B: Farming Guild");
		assertEquals(rows(1), pick(steps,
			"<col=735a28>B</col>: Farming Guild", "<col=735a28>5</col>: Feldip Hills"));
	}

	@Test
	public void nothingToHighlight()
	{
		assertEquals(Collections.emptyList(), pick(List.of(), "<col=735a28>1</col>: Lookout"));
		assertEquals(Collections.emptyList(), pick(List.of("Varrock Teleport"), "<col=735a28>1</col>: Lookout"));
		// Hidden rows are passed as null
		assertEquals(Collections.emptyList(), pick(List.of("1: Lookout"), (String) null));
		// A lone hotkey isn't a name
		assertEquals(Collections.emptyList(), pick(List.of("I: Respawn Portal"), "<col=735a28>I</col>: Lumbridge"));
	}
}
