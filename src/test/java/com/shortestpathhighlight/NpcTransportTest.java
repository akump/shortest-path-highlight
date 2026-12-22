package com.shortestpathhighlight;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;
import org.junit.Test;

public class NpcTransportTest
{
	private static final WorldPoint HERE = new WorldPoint(1697, 3140, 0);
	private static final WorldPoint NEAR = new WorldPoint(1700, 3145, 0);

	private static boolean matches(String info, int id, String name, String... actions)
	{
		return NpcTransport.parse(HERE, info).matches(id, name, actions, NEAR);
	}

	@Test
	public void matchesByIdAndName()
	{
		assertTrue(matches("Travel Renu 13350", 13350, "Renu"));
		assertTrue(matches("Musa Point Captain Tobias 14979", 14979, "Captain Tobias", "Talk-to", null));
	}

	@Test
	public void matchesOtherIdsByOption()
	{
		assertTrue(matches("Charter Trader Crewmember 1330", 1334, "Trader Crewmember", "Talk-to", null, "Charter"));
		assertFalse(matches("Charter Trader Crewmember 1330", 1334, "Trader Crewmember", "Talk-to"));
	}

	@Test
	public void ignoresAnNpcSharingAnObjectsId()
	{
		assertFalse(matches("Open Door 9398", 9398, "Goblin", "Attack"));
		assertFalse(matches("Enter Portal 1739", 1740, "Portal", "Attack"));
		assertFalse(matches("Travel Renu 13350", 13350, "A much longer name than that"));
		assertFalse(matches("Travel Renu 13350", 13350, ""));
		assertFalse(matches("Travel Renu 13350", 13350, null));
	}

	@Test
	public void ignoresTheSameNpcElsewhere()
	{
		assertFalse(NpcTransport.parse(HERE, "Travel Renu 13350")
			.matches(13350, "Renu", null, new WorldPoint(1411, 3361, 0)));
	}

	@Test
	public void skipsWhatIsNotClickedInTheWorld()
	{
		assertNull(NpcTransport.parse(HERE, null));
		assertNull(NpcTransport.parse(HERE, ""));
		assertNull(NpcTransport.parse(null, "Travel Renu 13350"));

		final Map<String, Object> spell = new HashMap<>();
		spell.put("origin", HERE);
		spell.put("objectInfo", null);
		assertEquals(1, ShortestPathRoute.npcTransports(ShortestPathRoute.transports(Map.of("transports",
			List.of(spell, Map.of("origin", HERE, "objectInfo", "Travel Renu 13350"))))).size());
		assertTrue(ShortestPathRoute.npcTransports(ShortestPathRoute.transports(Map.of())).isEmpty());
	}
}
