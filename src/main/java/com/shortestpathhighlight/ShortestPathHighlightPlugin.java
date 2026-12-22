package com.shortestpathhighlight;

import com.google.inject.Provides;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.ScriptID;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
	name = "Shortest Path Highlight",
	description = "Highlights what to click next on the path shown by Shortest Path: teleport menus, NPCs, house portals, chat options and minigame teleports",
	tags = {"teleport", "menu", "shortest", "path", "highlight", "jewellery", "box", "spirit", "tree", "nexus", "diary", "cape", "npc", "house", "poh", "minigame"}
)
public class ShortestPathHighlightPlugin extends Plugin
{
	private static final Logger log = LoggerFactory.getLogger(ShortestPathHighlightPlugin.class);

	// The same scripts Better Teleport Menu hooks, so every menu it gives hotkeys to is covered.
	/** Opens the generic "scroll" menu: spirit trees, diary items, skill capes, Xeric's talisman... */
	private static final int SCRIPT_MENU_SETUP = 219;
	private static final int SCRIPT_MENU_NEW_SETUP = 9142;
	/** Adds a row to the generic menu. */
	private static final int SCRIPT_MENU_CREATEENTRY = 218;
	private static final int SCRIPT_MENU_NEW_CREATEENTRY = 9143;
	/** Adds a row to the Portal Nexus list. */
	private static final int SCRIPT_TELENEXUS_CREATE_TELELINE = 2675;
	/** Adds a button to the jewellery box. */
	private static final int SCRIPT_POH_JEWELLERY_BOX_ADDBUTTON = 1688;

	/** The options in the chatbox, read like a map but matched with {@link DialogueMatch}. */
	private static final int CHAT_MENU = WidgetUtil.componentToInterface(InterfaceID.Chatmenu.UNIVERSE);
	/** Only a step of the path that starts within this many tiles can be what the chatbox is asking about. */
	private static final int DIALOGUE_DISTANCE = 15;

	/**
	 * Menus drawn as maps, with no script per row: every label and icon on them is read instead.
	 * The quetzal maps, from Renu and from the whistle, Fossil Island's magic mushtrees, the gnome
	 * glider map and the list of charter ship destinations.
	 */
	private static final Set<Integer> MAP_MENUS = Set.of(
		WidgetUtil.componentToInterface(InterfaceID.QuetzalMenu.UNIVERSE),
		WidgetUtil.componentToInterface(InterfaceID.QuetzalwhistleMenu.UNIVERSE),
		WidgetUtil.componentToInterface(InterfaceID.FossilMushtrees.UNIVERSE),
		WidgetUtil.componentToInterface(InterfaceID.Glidermap.UNIVERSE),
		WidgetUtil.componentToInterface(InterfaceID.CharteringMenuSide.UNIVERSE));
	/**
	 * Buttons whose destination isn't written on them, by component id, named as Shortest Path names them.
	 * The mushtree map's buttons are numbered in the same order as its destinations; the glider map's
	 * are named for where they are, and Shortest Path uses the gnomes' names for those places.
	 */
	private static final Map<Integer, String> BUTTON_NAMES = Map.ofEntries(
		Map.entry(InterfaceID.FossilMushtrees.BUTTON1, "1. House on the Hill"),
		Map.entry(InterfaceID.FossilMushtrees.BUTTON2, "2. Verdant Valley"),
		Map.entry(InterfaceID.FossilMushtrees.BUTTON3, "3. Sticky Swamp"),
		Map.entry(InterfaceID.FossilMushtrees.BUTTON4, "4. Mushroom Meadow"),
		Map.entry(InterfaceID.Glidermap.GRANDTREE_BUTTON, "Ta Quir Priw"),
		Map.entry(InterfaceID.Glidermap.WHITEWOLFMOUNTAIN_BUTTON, "Sindarpos"),
		Map.entry(InterfaceID.Glidermap.VARROCK_BUTTON, "Lemanto Andra"),
		Map.entry(InterfaceID.Glidermap.ALKHARID_BUTTON, "Kar-Hewo"),
		Map.entry(InterfaceID.Glidermap.KARAMJA_BUTTON, "Gandius"),
		Map.entry(InterfaceID.Glidermap.OGREAREA_BUTTON, "Lemantolly Undri"),
		Map.entry(InterfaceID.Glidermap.APEATOLL_BUTTON, "Ookookolly Undri"));
	/**
	 * Xeric's talisman opens a map too, but one too new to have a known interface id. So whatever
	 * opens within this many ticks of using something called Xeric's is read as a map.
	 */
	private static final int XERIC_MAP_TICKS = 5;
	/** Maps shown beside a menu, read with it: the charter ships' world map beside its list. */
	private static final Map<Integer, Integer> COMPANION_MAPS = Map.of(
		WidgetUtil.componentToInterface(InterfaceID.CharteringMenuSide.UNIVERSE),
		WidgetUtil.componentToInterface(InterfaceID.SailingMenu.UNIVERSE));
	/** Scrolling lists, by component id, and their scrollbars. Others are found by {@link #scrollbarFor}. */
	private static final Map<Integer, Integer> SCROLLBARS = Map.of(
		InterfaceID.Menu.LJ_LAYER1, InterfaceID.Menu.LJ_SCROLL_BAR,
		InterfaceID.CharteringMenuSide.LIST_CONTENT, InterfaceID.CharteringMenuSide.LIST_SCROLLER,
		InterfaceID.TelenexusTeleport.SCROLLING1, InterfaceID.TelenexusTeleport.SCROLLBAR1);
	/** How far right of a list its scrollbar can be, in pixels, when it has to be looked for. */
	private static final int SCROLLBAR_GAP = 20;
	/** A scrollbar made by the game's scrollbar script has this many parts: track, thumb ends, arrows. */
	private static final int SCROLLBAR_PARTS = 6;

	/** Interface components are read up to this many missing ids in a row, since their ids can have gaps. */
	private static final int MAX_MISSING_COMPONENTS = 64;

	/** How many times to ask Shortest Path again if it drops a question to work out a new path. */
	private static final int ROUTE_RETRIES = 3;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private EventBus eventBus;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private HighlightOverlay overlay;

	@Inject
	private ShownRoute shownRoute;

	@Inject
	private NpcHighlighter npcHighlighter;

	@Inject
	private HouseHighlighter houseHighlighter;

	@Inject
	private MinigameOverlay minigameOverlay;

	@Inject
	private ShortestPathHighlightConfig config;

	@Inject
	private SceneHighlightOverlay sceneOverlay;

	/** The rows of the open menu, by widget id and index, in the order they were added. */
	private volatile Map<Long, Widget> rows = new LinkedHashMap<>();
	/** The interface the rows belong to, or -1. */
	private int menuGroup = -1;
	/** Whether the open menu is a map, whose rows are found by reading the whole interface. */
	private boolean mapMenu;
	/** The tick until which a newly opened interface is taken for the Xeric's talisman map, or -1. */
	private int xericMapUntil = -1;
	/** Whether the companion map was dumped to the log, since no label was found on it. */
	private boolean companionDumped;
	/** Set when the generic menu is (re)opened, as it is for each submenu, so its old rows are dropped. */
	private boolean menuOpening;
	/** What Shortest Path shows for each transport on its path, or null until it answers. */
	private volatile List<String> routeSteps;
	private volatile String routeRequestId;
	private int routeRequests;
	private int routeRetries;

	@Provides
	ShortestPathHighlightConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ShortestPathHighlightConfig.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		overlayManager.add(sceneOverlay);
		overlayManager.add(minigameOverlay);
		eventBus.register(shownRoute);
		eventBus.register(npcHighlighter);
		eventBus.register(houseHighlighter);
		eventBus.register(minigameOverlay);
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		overlayManager.remove(sceneOverlay);
		overlayManager.remove(minigameOverlay);
		eventBus.unregister(shownRoute);
		eventBus.unregister(npcHighlighter);
		eventBus.unregister(houseHighlighter);
		eventBus.unregister(minigameOverlay);
		clientThread.invokeLater(() ->
		{
			forgetMenu();
			shownRoute.forget();
			npcHighlighter.forget();
			houseHighlighter.forget();
			minigameOverlay.forget();
		});
	}

	/**
	 * What a row says: its text, or for an icon with no text, the name its menu options show, or
	 * failing that its first menu option (the quetzal map's icons have their destination as their
	 * only option), or for a known button, its destination.
	 */
	static String label(Widget row)
	{
		if (row.getIndex() == -1)
		{
			final String button = BUTTON_NAMES.get(row.getId());
			if (button != null)
			{
				return button;
			}
		}
		final String text = row.getText();
		if (text != null && !Text.removeTags(text).trim().isEmpty())
		{
			return text;
		}
		final String name = row.getName();
		if (name != null && !Text.removeTags(name).trim().isEmpty())
		{
			return name;
		}
		final String[] actions = row.getActions();
		if (actions != null)
		{
			for (String action : actions)
			{
				if (action != null && !Text.removeTags(action).trim().isEmpty())
				{
					return action;
				}
			}
		}
		return null;
	}

	/** Whether a row can be clicked: it has a menu option, or is a known button. */
	static boolean isClickable(Widget row)
	{
		if (row.getIndex() == -1 && BUTTON_NAMES.containsKey(row.getId()))
		{
			return true;
		}
		final String[] actions = row.getActions();
		if (actions != null)
		{
			for (String action : actions)
			{
				if (action != null && !Text.removeTags(action).trim().isEmpty())
				{
					return true;
				}
			}
		}
		return false;
	}

	List<Widget> getRows()
	{
		final Map<Long, Widget> current = rows;
		return current.isEmpty() ? Collections.emptyList() : new ArrayList<>(current.values());
	}

	List<String> getRouteSteps()
	{
		return routeSteps;
	}

	/** The rows of the open menu to highlight, by index. */
	List<Integer> pick(List<String> steps, List<String> texts)
	{
		return menuGroup == CHAT_MENU ? DialogueMatch.pick(steps, texts) : RouteMatch.pick(steps, texts);
	}

	/** What's shown for the steps taken from about here: what a conversation here could be about. */
	private List<String> nearbySteps(Map<String, Object> result)
	{
		final Player player = client.getLocalPlayer();
		final List<RouteStep> near = new ArrayList<>();
		if (player != null)
		{
			final WorldPoint here = WorldPoint.fromLocalInstance(client, player.getLocalLocation());
			for (RouteStep step : ShortestPathRoute.transports(result))
			{
				if (step.startsNear(here, DIALOGUE_DISTANCE))
				{
					near.add(step);
				}
			}
		}
		return ShortestPathRoute.labels(near);
	}

	@Subscribe
	public void onScriptPreFired(ScriptPreFired event)
	{
		final int script = event.getScriptId();
		if (script == SCRIPT_MENU_SETUP || script == SCRIPT_MENU_NEW_SETUP)
		{
			menuOpening = true;
		}
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		switch (event.getScriptId())
		{
			case SCRIPT_MENU_CREATEENTRY:
			case SCRIPT_MENU_NEW_CREATEENTRY:
			case SCRIPT_TELENEXUS_CREATE_TELELINE:
			case SCRIPT_POH_JEWELLERY_BOX_ADDBUTTON:
				addRow(client.getScriptActiveWidget());
				break;
		}
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		// The talisman itself, or the one mounted in a house
		final String target = event.getMenuTarget();
		if (target != null && Text.removeTags(target).toLowerCase(Locale.ROOT).contains("xeric"))
		{
			xericMapUntil = client.getTickCount() + XERIC_MAP_TICKS;
			log.debug("Clicked {} {}: the next interface to open is taken for the Xeric's talisman map",
				event.getMenuOption(), Text.removeTags(target));
		}
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		final int group = event.getGroupId();
		if (group == CHAT_MENU && !config.highlightDialogue())
		{
			return;
		}
		final boolean xericMap = group != CHAT_MENU && xericMapUntil >= client.getTickCount();
		log.debug("Interface {} opened{}", group, MAP_MENUS.contains(group) ? " (map menu)"
			: xericMap ? " (taken for the Xeric's talisman map)" : "");
		if (group != CHAT_MENU && !MAP_MENUS.contains(group) && !xericMap)
		{
			return;
		}
		// Read it once its scripts have drawn it
		clientThread.invokeLater(() ->
		{
			if (menuGroup == group && !mapMenu && !rows.isEmpty())
			{
				// An ordinary menu after all, already read row by row
				log.debug("Interface {} is an ordinary menu, with {} rows", group, rows.size());
				return;
			}
			if (xericMap)
			{
				xericMapUntil = -1;
			}
			openMap(group);
		});
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (mapMenu)
		{
			// Labels can appear or move while it's open
			readMap();
		}
		else if (!rows.isEmpty() && allHidden())
		{
			// A menu drawn as a map, like the spirit trees': the list is still made, but hidden
			// behind the map, so the map's icons are read instead
			mapMenu = true;
			readMap();
			log.debug("Interface {} hides its list and shows a map: {}", menuGroup, labels());
			if (log.isDebugEnabled())
			{
				dumpInterface(menuGroup);
			}
		}
	}

	private boolean allHidden()
	{
		for (Widget row : rows.values())
		{
			if (!row.isHidden())
			{
				return false;
			}
		}
		return true;
	}

	private void openMap(int group)
	{
		forgetMenu();
		menuGroup = group;
		mapMenu = true;
		readMap();
		log.debug("Reading interface {} as a map: {}", group, labels());
		if (rows.isEmpty() && log.isDebugEnabled())
		{
			dumpInterface(group);
		}
		requestRoute();
	}

	/** Takes every visible label and named icon of the open map as a row. */
	private void readMap()
	{
		final Map<Long, Widget> found = new LinkedHashMap<>();
		final Set<Integer> seen = new HashSet<>();
		readInterface(found, menuGroup, seen);
		final Integer companion = COMPANION_MAPS.get(menuGroup);
		if (companion != null && client.getWidget(companion, 0) != null)
		{
			final int before = found.size();
			readInterface(found, companion, seen);
			if (found.size() == before && !companionDumped && log.isDebugEnabled())
			{
				companionDumped = true;
				log.debug("No labels on the map beside interface {}, interface {}:", menuGroup, companion);
				dumpInterface(companion);
			}
		}
		if (!found.keySet().equals(rows.keySet()))
		{
			rows = found;
			log.debug("Map labels now: {}", labels());
		}
		else
		{
			rows = found;
		}
	}

	/** Every component of an interface, and of the interfaces nested in it. */
	private void readInterface(Map<Long, Widget> found, int group, Set<Integer> seen)
	{
		if (!seen.add(group))
		{
			return;
		}
		for (int child = 0, missing = 0; missing < MAX_MISSING_COMPONENTS; child++)
		{
			final Widget component = client.getWidget(group, child);
			if (component == null)
			{
				missing++;
				continue;
			}
			missing = 0;
			addMapRow(found, component);
			final Widget[] dynamic = component.getDynamicChildren();
			if (dynamic != null)
			{
				for (Widget w : dynamic)
				{
					addMapRow(found, w);
				}
			}
			final Widget[] nested = component.getNestedChildren();
			if (nested != null)
			{
				for (Widget w : nested)
				{
					if (w != null)
					{
						readInterface(found, WidgetUtil.componentToInterface(w.getId()), seen);
					}
				}
			}
		}
	}

	private static void addMapRow(Map<Long, Widget> found, Widget w)
	{
		if (w != null && !w.isHidden() && label(w) != null)
		{
			found.put(rowKey(w), w);
		}
	}

	/** Scrolls each list holding a highlighted row so the row is in the middle, once, as the menu opens. */
	private void scrollToPick()
	{
		final List<String> steps = routeSteps;
		if (steps == null || rows.isEmpty())
		{
			return;
		}
		final List<Widget> widgets = new ArrayList<>(rows.values());
		final List<String> texts = new ArrayList<>(widgets.size());
		for (Widget row : widgets)
		{
			texts.add(row.isHidden() ? null : label(row));
		}
		final Set<Integer> scrolled = new HashSet<>();
		for (Widget target : HighlightOverlay.toHighlight(widgets, pick(steps, texts)))
		{
			Widget list = target.getParent();
			int y = target.getRelativeY();
			while (list != null && list.getScrollHeight() <= list.getHeight())
			{
				y += list.getRelativeY();
				list = list.getParent();
			}
			if (list == null || !scrolled.add(list.getId()))
			{
				continue;
			}
			final int most = list.getScrollHeight() - list.getHeight();
			final int scrollY = Math.max(0, Math.min(most, y - (list.getHeight() - target.getHeight()) / 2));
			if (scrollY == list.getScrollY())
			{
				continue;
			}
			list.setScrollY(scrollY);
			list.revalidateScroll();
			final Widget scrollbar = scrollbarFor(list);
			if (scrollbar != null)
			{
				// Moves the scrollbar's thumb to match
				client.runScript(ScriptID.UPDATE_SCROLLBAR, scrollbar.getId(), list.getId(), scrollY);
			}
			log.debug("Scrolled {} to {} to show {}", list.getId(), scrollY, label(target));
		}
	}

	/** A list's scrollbar: a known one, or a part of its interface made like one, just right of it. */
	private Widget scrollbarFor(Widget list)
	{
		final Integer known = SCROLLBARS.get(list.getId());
		if (known != null)
		{
			return client.getWidget(known);
		}
		final Rectangle edges = list.getBounds();
		final int group = WidgetUtil.componentToInterface(list.getId());
		for (int child = 0, missing = 0; edges != null && missing < MAX_MISSING_COMPONENTS; child++)
		{
			final Widget w = client.getWidget(group, child);
			if (w == null)
			{
				missing++;
				continue;
			}
			missing = 0;
			final Widget[] parts = w.getDynamicChildren();
			final Rectangle box = w.getBounds();
			if (w != list && parts != null && parts.length == SCROLLBAR_PARTS && box != null
				&& box.x >= edges.x + edges.width - 4 && box.x <= edges.x + edges.width + SCROLLBAR_GAP
				&& box.y < edges.y + edges.height && edges.y < box.y + box.height)
			{
				return w;
			}
		}
		return null;
	}

	/** Logs every component of an interface, to find out how a map no label was found on is made. */
	private void dumpInterface(int group)
	{
		for (int child = 0, missing = 0; missing < MAX_MISSING_COMPONENTS; child++)
		{
			final Widget component = client.getWidget(group, child);
			if (component == null)
			{
				missing++;
				continue;
			}
			missing = 0;
			log.debug("  {}", describe(component));
			final Widget[] dynamic = component.getDynamicChildren();
			if (dynamic != null)
			{
				for (Widget w : dynamic)
				{
					if (w != null)
					{
						log.debug("    {}", describe(w));
					}
				}
			}
		}
	}

	private static String describe(Widget w)
	{
		return String.format("[%d:%d #%d type=%d hidden=%b bounds=%s sprite=%d model=%d text=%s name=%s actions=%s]",
			WidgetUtil.componentToInterface(w.getId()), WidgetUtil.componentToId(w.getId()), w.getIndex(),
			w.getType(), w.isHidden(), w.getBounds(), w.getSpriteId(), w.getModelId(), w.getText(), w.getName(),
			w.getActions() == null ? null : java.util.Arrays.toString(w.getActions()));
	}

	private List<String> labels()
	{
		final List<String> labels = new ArrayList<>();
		for (Widget row : rows.values())
		{
			final String label = label(row);
			labels.add(label == null ? null : Text.removeTags(label));
		}
		return labels;
	}

	private static long rowKey(Widget row)
	{
		return ((long) row.getId() << 16) | (row.getIndex() & 0xffff);
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		if (event.getGroupId() == menuGroup)
		{
			forgetMenu();
		}
	}

	private void addRow(Widget row)
	{
		if (row == null)
		{
			return;
		}
		final int group = WidgetUtil.componentToInterface(row.getId());
		if (group != menuGroup || menuOpening || mapMenu)
		{
			// A new menu: ask about the path once, when its first row arrives
			forgetMenu();
			menuGroup = group;
			final int request = routeRequests;
			clientThread.invokeLater(() ->
			{
				if (request == routeRequests && menuGroup == group)
				{
					requestRoute();
				}
			});
		}
		rows.put(rowKey(row), row);
	}

	private void forgetMenu()
	{
		rows = new LinkedHashMap<>();
		menuGroup = -1;
		mapMenu = false;
		companionDumped = false;
		menuOpening = false;
		routeSteps = null;
		routeRequestId = null;
		routeRequests++;
	}

	/** Asks Shortest Path, if it's running, for the path it's showing. The answer is a plugin message. */
	private void requestRoute()
	{
		routeRetries = 0;
		askForTarget();
	}

	private void askForTarget()
	{
		// A new id each time, so late answers to old questions are ignored
		routeRequestId = "shortestpathhighlight-" + ++routeRequests;
		eventBus.post(new PluginMessage(ShortestPathRoute.NAMESPACE, ShortestPathRoute.GET_TARGET,
			Map.of("id", routeRequestId)));
	}

	@Subscribe
	public void onPluginMessage(PluginMessage event)
	{
		final Map<String, Object> data = event.getData();
		if (routeRequestId == null || data == null || !ShortestPathRoute.NAMESPACE.equals(event.getNamespace())
			|| !routeRequestId.equals(data.get("id")))
		{
			return;
		}

		// Our own questions come back here too, and are ignored
		if (ShortestPathRoute.CURRENT_TARGET.equals(event.getName()))
		{
			final Map<String, Object> query = ShortestPathRoute.query(routeRequestId, data);
			if (query == null)
			{
				log.debug("Shortest Path isn't showing a path");
			}
			else
			{
				eventBus.post(new PluginMessage(ShortestPathRoute.NAMESPACE, ShortestPathRoute.QUERY, query));
			}
		}
		else if (ShortestPathRoute.RESULT.equals(event.getName()))
		{
			if (!ShortestPathRoute.isCancelled(data))
			{
				routeSteps = menuGroup == CHAT_MENU ? nearbySteps(data) : ShortestPathRoute.steps(data);
				final List<String> labels = labels();
				final List<Widget> widgets = new ArrayList<>(rows.values());
				final List<String> picked = new ArrayList<>();
				for (int row : pick(routeSteps, labels))
				{
					picked.add(labels.get(row) + " " + describe(widgets.get(row))
						+ " drawn at " + HighlightOverlay.visibleBounds(widgets.get(row)));
				}
				log.debug("Shortest Path's steps: {}; picked: {}", routeSteps, picked);
				clientThread.invokeLater(this::scrollToPick);
			}
			else if (routeRetries++ < ROUTE_RETRIES)
			{
				log.debug("Shortest Path dropped the question, asking again");
				askForTarget();
			}
		}
	}
}
