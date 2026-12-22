package com.shortestpathhighlight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

/** Finds the NPCs that take you somewhere on the path Shortest Path is showing. */
@Singleton
class NpcHighlighter
{
	private final Client client;
	private final ShownRoute route;
	private final ShortestPathHighlightConfig config;

	private volatile List<NPC> npcs = Collections.emptyList();

	@Inject
	NpcHighlighter(Client client, ShownRoute route, ShortestPathHighlightConfig config)
	{
		this.client = client;
		this.route = route;
		this.config = config;
	}

	List<NPC> getNpcs()
	{
		return npcs;
	}

	void forget()
	{
		npcs = Collections.emptyList();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final WorldView view = client.getTopLevelWorldView();
		final List<NpcTransport> transports = config.highlightNpcs()
			? ShortestPathRoute.npcTransports(route.getTransports()) : Collections.emptyList();
		if (transports.isEmpty() || view == null)
		{
			forget();
			return;
		}
		final List<NPC> found = new ArrayList<>();
		for (NPC npc : view.npcs())
		{
			if (npc != null && isOnPath(npc, transports))
			{
				found.add(npc);
			}
		}
		npcs = found;
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (npcs.contains(event.getNpc()))
		{
			final List<NPC> left = new ArrayList<>(npcs);
			left.remove(event.getNpc());
			npcs = left;
		}
	}

	private boolean isOnPath(NPC npc, List<NpcTransport> transports)
	{
		final NPCComposition composition = npc.getTransformedComposition();
		if (composition == null || composition.getName() == null)
		{
			return false;
		}
		final String name = Text.removeTags(composition.getName()).replace('\u00a0', ' ').trim();
		final String[] actions = composition.getActions();
		// The real place an instance copies, as in Shortest Path's paths
		final WorldPoint location = WorldPoint.fromLocalInstance(client, npc.getLocalLocation());
		for (NpcTransport transport : transports)
		{
			if (transport.matches(npc.getId(), name, actions, location))
			{
				return true;
			}
		}
		return false;
	}
}
