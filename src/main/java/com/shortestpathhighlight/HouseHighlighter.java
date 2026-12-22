package com.shortestpathhighlight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.ObjectComposition;
import net.runelite.api.Player;
import net.runelite.api.Tile;
import net.runelite.api.TileObject;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.DecorativeObjectDespawned;
import net.runelite.api.events.DecorativeObjectSpawned;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Finds what to click in a player's house for the path Shortest Path is showing. */
@Singleton
class HouseHighlighter
{
	private static final Logger log = LoggerFactory.getLogger(HouseHighlighter.class);

	private final Client client;
	private final ShownRoute route;
	private final ShortestPathHighlightConfig config;

	/** The path the house was last searched for, or null to search it again. */
	private List<RouteStep> searchedFor;
	private List<TileObject> objects = Collections.emptyList();

	@Inject
	HouseHighlighter(Client client, ShownRoute route, ShortestPathHighlightConfig config)
	{
		this.client = client;
		this.route = route;
		this.config = config;
	}

	/** The things to click on the floor the player is on. */
	List<TileObject> getVisible()
	{
		final WorldView view = client.getTopLevelWorldView();
		if (objects.isEmpty() || view == null)
		{
			return Collections.emptyList();
		}
		final List<TileObject> visible = new ArrayList<>();
		for (TileObject object : objects)
		{
			if (object.getPlane() == view.getPlane())
			{
				visible.add(object);
			}
		}
		return visible;
	}

	void forget()
	{
		searchedFor = null;
		objects = Collections.emptyList();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
		{
			// The house's objects are replaced when it loads
			forget();
		}
	}

	// Things can be built or removed, or appear after the house has loaded: search again next tick

	@Subscribe
	public void onGameObjectSpawned(GameObjectSpawned event)
	{
		searchedFor = null;
	}

	@Subscribe
	public void onGameObjectDespawned(GameObjectDespawned event)
	{
		searchedFor = null;
	}

	@Subscribe
	public void onDecorativeObjectSpawned(DecorativeObjectSpawned event)
	{
		searchedFor = null;
	}

	@Subscribe
	public void onDecorativeObjectDespawned(DecorativeObjectDespawned event)
	{
		searchedFor = null;
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		final Player player = client.getLocalPlayer();
		final WorldView view = client.getTopLevelWorldView();
		if (!config.highlightHouse() || player == null || view == null || !view.isInstance()
			|| !RouteStep.isInHouse(WorldPoint.fromLocalInstance(client, player.getLocalLocation())))
		{
			forget();
			return;
		}
		final List<RouteStep> steps = route.getTransports();
		if (steps == searchedFor)
		{
			return;
		}
		searchedFor = steps;
		final List<HouseTransport> next = HouseTransport.next(steps);
		objects = next.isEmpty() ? Collections.emptyList() : search(view, next);
		log.debug("To click in the house: {}; found {}", next, objects.size());
	}

	/** Everything in the house that fits best: the portal nexus only if there's no portal of its own. */
	private List<TileObject> search(WorldView view, List<HouseTransport> next)
	{
		HouseTransport.Fit best = HouseTransport.Fit.NEXUS;
		final List<TileObject> found = new ArrayList<>();
		for (Tile[][] plane : view.getScene().getTiles())
		{
			for (Tile[] column : plane)
			{
				for (Tile tile : column)
				{
					if (tile == null)
					{
						continue;
					}
					for (TileObject object : objectsOn(tile))
					{
						final HouseTransport.Fit fit = fit(object, next);
						if (fit.compareTo(best) > 0)
						{
							best = fit;
							found.clear();
						}
						if (fit == best)
						{
							found.add(object);
						}
					}
				}
			}
		}
		return found;
	}

	/** The objects on a tile. A big one is on several tiles, but is only given for its first. */
	private static List<TileObject> objectsOn(Tile tile)
	{
		final List<TileObject> found = new ArrayList<>();
		final GameObject[] gameObjects = tile.getGameObjects();
		if (gameObjects != null)
		{
			for (GameObject object : gameObjects)
			{
				if (object != null && object.getSceneMinLocation().equals(tile.getSceneLocation()))
				{
					found.add(object);
				}
			}
		}
		if (tile.getDecorativeObject() != null)
		{
			found.add(tile.getDecorativeObject());
		}
		if (tile.getWallObject() != null)
		{
			found.add(tile.getWallObject());
		}
		return found;
	}

	private HouseTransport.Fit fit(TileObject object, List<HouseTransport> next)
	{
		final ObjectComposition base = client.getObjectDefinition(object.getId());
		if (base == null)
		{
			return HouseTransport.Fit.NONE;
		}
		// Some objects are placeholders that look like another, depending on what was built
		final ObjectComposition shown = base.getImpostorIds() == null ? base : base.getImpostor();
		if (shown == null)
		{
			return HouseTransport.Fit.NONE;
		}
		final String name = shown.getName() == null ? null
			: Text.removeTags(shown.getName()).replace('\u00a0', ' ');
		return HouseTransport.best(next, object.getId(), shown.getId(), name);
	}
}
