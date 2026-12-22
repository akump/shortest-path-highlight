package com.shortestpathhighlight;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps up with the path Shortest Path is showing, for everything highlighted outside of menus.
 *
 * <p>Each tick it asks what the shown path is, which starts no search. Only when that has changed does
 * it ask for the path itself, from the shown path's own start, so that it's the same path.
 */
@Singleton
class ShownRoute
{
	private static final Logger log = LoggerFactory.getLogger(ShownRoute.class);

	/** Shortest Path works out its path again, from the same start, when items change in one of these. */
	private static final Set<Integer> ITEM_PANELS = Set.of(InterfaceID.BANKMAIN, InterfaceID.BANK_DEPOSITBOX,
		InterfaceID.SHARED_BANK, InterfaceID.SHOPMAIN, InterfaceID.GE_OFFERS, InterfaceID.GE_COLLECT);
	/** Ask for the path again after this many ticks, in case it changed in a way that can't be seen. */
	private static final int REFRESH_TICKS = 50;
	/** Shortest Path is taken to be off once it leaves this many questions in a row unanswered. */
	private static final int MAX_UNANSWERED = 5;

	private static final String TARGET_ID = "shortestpathhighlight-shown-target";
	private static final String ROUTE_ID = "shortestpathhighlight-shown-route-";

	private final Client client;
	private final EventBus eventBus;
	private final ShortestPathHighlightConfig config;

	/** The shown path last asked about, as Shortest Path describes it, or null to ask again. */
	private Map<String, Object> askedRoute;
	private int askedTick;
	private String routeRequestId;
	private int routeRequests;
	private int unanswered;
	private List<RouteStep> transports = Collections.emptyList();

	@Inject
	ShownRoute(Client client, EventBus eventBus, ShortestPathHighlightConfig config)
	{
		this.client = client;
		this.eventBus = eventBus;
		this.config = config;
	}

	/** The transports on the shown path, in order, or none. A new list each time the path changes. */
	List<RouteStep> getTransports()
	{
		return transports;
	}

	void forget()
	{
		askedRoute = null;
		routeRequestId = null;
		unanswered = 0;
		transports = Collections.emptyList();
	}

	private boolean isWanted()
	{
		return config.highlightNpcs() || config.highlightHouse() || config.highlightMinigames();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (!isWanted())
		{
			forget();
			return;
		}
		if (unanswered >= MAX_UNANSWERED)
		{
			forget();
		}
		unanswered++;
		eventBus.post(new PluginMessage(ShortestPathRoute.NAMESPACE, ShortestPathRoute.GET_TARGET,
			Map.of("id", TARGET_ID)));
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		if (ITEM_PANELS.contains(event.getGroupId()))
		{
			askedRoute = null;
		}
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (ShortestPathRoute.NAMESPACE.equals(event.getGroup()))
		{
			askedRoute = null;
		}
	}

	@Subscribe
	public void onPluginMessage(PluginMessage event)
	{
		final Map<String, Object> data = event.getData();
		if (data == null || !ShortestPathRoute.NAMESPACE.equals(event.getNamespace()))
		{
			return;
		}
		if (ShortestPathRoute.CURRENT_TARGET.equals(event.getName()) && TARGET_ID.equals(data.get("id")))
		{
			unanswered = 0;
			if (isWanted())
			{
				onShownRoute(data);
			}
		}
		else if (ShortestPathRoute.RESULT.equals(event.getName())
			&& routeRequestId != null && routeRequestId.equals(data.get("id")))
		{
			routeRequestId = null;
			if (ShortestPathRoute.isCancelled(data))
			{
				// It's working out a new path: ask again next tick
				askedRoute = null;
				return;
			}
			transports = ShortestPathRoute.transports(data);
			log.debug("Things to click on the path: {}", ShortestPathRoute.npcTransports(transports));
		}
	}

	private void onShownRoute(Map<String, Object> shown)
	{
		final String id = ROUTE_ID + (routeRequests + 1);
		final Map<String, Object> query = ShortestPathRoute.query(id, shown);
		if (query == null)
		{
			forget();
			return;
		}
		final int tick = client.getTickCount();
		if (shown.equals(askedRoute) && tick - askedTick < REFRESH_TICKS)
		{
			return;
		}
		if (shown.get("start") != null)
		{
			query.put("start", shown.get("start"));
		}
		routeRequests++;
		routeRequestId = id;
		askedRoute = new HashMap<>(shown);
		askedTick = tick;
		eventBus.post(new PluginMessage(ShortestPathRoute.NAMESPACE, ShortestPathRoute.QUERY, query));
	}
}
