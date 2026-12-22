package com.shortestpathhighlight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.coords.WorldPoint;

/**
 * Reads Shortest Path's plugin messages, to find the transports on the path it's showing.
 * See <a href="https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md">its docs</a>.
 * It's asked with "getTarget" and then a "query", neither of which changes the shown path or its settings.
 */
final class ShortestPathRoute
{
	static final String NAMESPACE = "shortestpath";
	static final String GET_TARGET = "getTarget";
	static final String CURRENT_TARGET = "currentTarget";
	static final String QUERY = "query";
	static final String RESULT = "result";

	private ShortestPathRoute()
	{
	}

	/**
	 * The query for the path described by a "currentTarget" message, or null if no path is shown.
	 * It leaves out the start, so the path is worked out from where the player is now: the
	 * player is standing at the menu, so the first teleport on it is the one to pick.
	 */
	static Map<String, Object> query(String id, Map<String, Object> currentTarget)
	{
		final Object target = currentTarget.get("target");
		if (!Boolean.TRUE.equals(currentTarget.get("set")) || target == null)
		{
			return null;
		}
		final Map<String, Object> query = new HashMap<>();
		query.put("id", id);
		query.put("target", target);
		return query;
	}

	static boolean isCancelled(Map<String, Object> result)
	{
		return "CANCELLED".equals(result.get("reason"));
	}

	/** The transports on the path in a "result" message, in order. */
	static List<RouteStep> transports(Map<String, Object> result)
	{
		final List<RouteStep> found = new ArrayList<>();
		final Object transports = result.get("transports");
		if (!(transports instanceof List))
		{
			return found;
		}
		for (Object o : (List<?>) transports)
		{
			if (o instanceof Map)
			{
				final Map<?, ?> transport = (Map<?, ?>) o;
				found.add(new RouteStep(
					as(WorldPoint.class, transport.get("origin")),
					as(WorldPoint.class, transport.get("destination")),
					as(String.class, transport.get("objectInfo")),
					as(String.class, transport.get("displayInfo"))));
			}
		}
		return found;
	}

	/** What's shown for each transport, in order. Blank ones are left out. */
	static List<String> labels(List<RouteStep> transports)
	{
		final List<String> labels = new ArrayList<>();
		for (RouteStep step : transports)
		{
			if (step.displayInfo != null && !step.displayInfo.trim().isEmpty())
			{
				labels.add(step.displayInfo);
			}
		}
		return labels;
	}

	/** What's shown for each transport on the path in a "result" message, in order. Blank ones are left out. */
	static List<String> steps(Map<String, Object> result)
	{
		return labels(transports(result));
	}

	/** What's clicked in the world for each transport: NPCs, but objects too. */
	static List<NpcTransport> npcTransports(List<RouteStep> transports)
	{
		final List<NpcTransport> found = new ArrayList<>();
		for (RouteStep step : transports)
		{
			final NpcTransport parsed = NpcTransport.parse(step.origin, step.objectInfo);
			if (parsed != null)
			{
				found.add(parsed);
			}
		}
		return found;
	}

	private static <T> T as(Class<T> type, Object value)
	{
		return type.isInstance(value) ? type.cast(value) : null;
	}
}
