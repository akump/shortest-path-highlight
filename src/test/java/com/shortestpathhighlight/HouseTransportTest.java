package com.shortestpathhighlight;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.shortestpathhighlight.HouseTransport.Fit;
import java.util.List;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class HouseTransportTest
{
	private static final WorldPoint HOUSE = new WorldPoint(1858, 7051, 0);
	private static final WorldPoint A = new WorldPoint(3288, 3886, 0);
	private static final WorldPoint B = new WorldPoint(3087, 3496, 0);

	private static Fit fit(String info, int id, String name)
	{
		return HouseTransport.parse(info).fit(id, id, name);
	}

	@Test
	public void portals()
	{
		assertEquals(Fit.EXACT, fit("Enter Annakarl Portal 29349", 29349, null));
		assertEquals(Fit.EXACT, fit("Enter Annakarl Portal 29349", 1, "Annakarl Portal"));
		assertEquals(Fit.EXACT, fit("Varrock Varrock Portal 33104", 1, "Varrock Portal"));
		assertEquals(Fit.NONE, fit("Enter Annakarl Portal 29349", 1, "Ghorrock Portal"));
		assertEquals(Fit.NONE, fit("Enter Annakarl Portal 29349", 1, null));
	}

	@Test
	public void nexusStandsInForPortalsOnly()
	{
		assertEquals(Fit.NEXUS, fit("Enter Annakarl Portal 29349", 33410, "Portal Nexus"));
		assertEquals(Fit.NONE, fit("Home Portal 15478", 33410, "Portal Nexus"));
		assertEquals(Fit.NONE, fit("Edgeville Amulet of Glory 13523", 33410, "Portal Nexus"));
	}

	@Test
	public void wayOut()
	{
		assertEquals(Fit.EXACT, fit("Home Portal 15478", 4525, "Portal"));
		assertEquals(Fit.NONE, fit("Enter Annakarl Portal 29349", 4525, "Portal"));
		assertEquals(Fit.NONE, fit("Home Portal 15478", 1, "Annakarl Portal"));
	}

	@Test
	public void furniture()
	{
		assertEquals(Fit.EXACT, fit("Teleport Menu Basic Jewellery Box 37492", 29156, "Ornate Jewellery Box"));
		assertEquals(Fit.EXACT, fit("Edgeville Amulet of Glory 13523", 13523, "Amulet of Glory"));
		assertEquals(Fit.EXACT, fit("Configure Fairy ring 29228", 29229, "Spiritual Fairy Tree"));
		assertEquals(Fit.EXACT, fit("Travel Spirit Tree 29227", 29229, "Spiritual Fairy Tree"));
		assertEquals(Fit.NONE, fit("Travel Spirit Tree 29227", 29228, "Fairy ring"));
	}

	@Test
	public void takesTheFirstStepOutOfTheHouse()
	{
		final List<HouseTransport> next = HouseTransport.next(List.of(
			new RouteStep(B, HOUSE, null, "Teleport to House"),
			new RouteStep(HOUSE, A, "Enter Annakarl Portal 29341", "Annakarl Portal"),
			new RouteStep(HOUSE, A, "Enter Annakarl Portal 29349", "Annakarl Portal"),
			new RouteStep(HOUSE, B, "Edgeville Amulet of Glory 13523", "Edgeville")));
		assertEquals("[enter annakarl portal 29341, enter annakarl portal 29349]", next.toString());
		assertTrue(HouseTransport.next(List.of(new RouteStep(B, A, "Open Door 1", null))).isEmpty());
		assertNull(HouseTransport.parse(null));
	}
}
