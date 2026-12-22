package com.shortestpathhighlight;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class ShortestPathRouteTest
{
	private static Map<String, Object> transport(String displayInfo)
	{
		final Map<String, Object> transport = new HashMap<>();
		transport.put("objectInfo", "Travel Spirit tree 26261");
		transport.put("displayInfo", displayInfo);
		return transport;
	}

	@Test
	public void readsTheStepsInOrder()
	{
		assertEquals(List.of("4: Grand Exchange", "Varrock Teleport"), ShortestPathRoute.steps(Map.of("transports",
			List.of(transport("4: Grand Exchange"), transport(""), transport(null), "junk", transport("Varrock Teleport")))));
		assertEquals(List.of(), ShortestPathRoute.steps(Map.of()));
	}

	@Test
	public void asksAboutTheShownPathFromWhereThePlayerIs()
	{
		final Object target = List.of("somewhere");
		final Map<String, Object> query = ShortestPathRoute.query("a", Map.of("set", true, "start", "there", "target", target));
		assertEquals(Map.of("id", "a", "target", target), query);
		assertNull(ShortestPathRoute.query("a", Map.of("set", false)));
		assertNull(ShortestPathRoute.query("a", Map.of("set", true)));
	}

	@Test
	public void cancelled()
	{
		assertTrue(ShortestPathRoute.isCancelled(Map.of("reason", "CANCELLED")));
		assertFalse(ShortestPathRoute.isCancelled(Map.of("reason", "TARGET_REACHED")));
	}
}
