# Shortest Path Highlight

When the [Shortest Path](https://runelite.net/plugin-hub/show/shortest-path) plugin is showing a path, this
highlights which teleport to click when you open a teleport menu: the same cyan highlight Portal Nexus Grid uses for
the Portal Nexus.

It covers every menu [Better Teleport Menu](https://runelite.net/plugin-hub/show/better-teleport-menu) gives hotkeys
to, and reads its custom hotkeys and alternate names:

- **Spirit trees**, including the one in your house.
- **Jewellery box.**
- **Item and cape menus**: achievement diary cape, construction cape, max cape (its submenus too, so "Other
  Teleports" is highlighted first, then "Farming Guild"), Xeric's talisman and the like.
- **Map menus**: the quetzal map (from Renu or the quetzal whistle), Fossil Island's magic mushtrees, the gnome
  glider map, Xeric's talisman's map and the new spirit tree map. Only what you click is highlighted: the icon, not
  its label.
- **Charter ships**: the list of destinations and the map beside it.

In a list that scrolls, the teleport to click is scrolled into view when the menu opens.
- **Portal Nexus list.** With Portal Nexus Grid on, the grid does its own highlighting instead.

**NPCs** on the path are highlighted too, whenever they're nearby: Renu, ship captains, charter ship crews, gnome
glider pilots, magic carpet merchants and anyone else Shortest Path sends you through.

**In your house**, what to click is highlighted: the portal, the portal nexus if there's no portal of its own, the
jewellery box, a mounted item, the fairy ring, the spirit tree or the way out.

**Chat options** are highlighted when a teleport or an NPC on the path asks where to go, and so is "Yes" when the
question names the path's destination.

**Minigame teleports** are highlighted click by click: the chat channels' side panel, its Grouping tab, the list of
minigames, the minigame, then the Teleport button.

Better Teleport Menu isn't required: without it, the game's own names and hotkeys are matched instead.

## Settings

| Setting | Default | What it does |
| --- | --- | --- |
| Fill colour | See-through cyan | The colour drawn over what to click. The default is `#2300FFFF`. |
| Outline | On | Draw a solid border around it as well. |
| Highlight NPCs | On | Highlight NPCs that are part of the path. |
| Highlight house teleports | On | Highlight what to click in a player-owned house. |
| Highlight chat options | On | Highlight the chat option to pick. |
| Highlight minigame teleports | On | Highlight each click to a minigame teleport. |

## How it works

When a menu opens, the plugin asks Shortest Path for the path to its current target, worked out from where you're
standing, using Shortest Path's [plugin messages](https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md).
These don't change the path that's shown or any of its settings. The first teleport on that path that's in the open
menu is highlighted.

For NPCs, houses and minigame teleports, it checks each tick whether the shown path has changed, and if so asks for that same path. An NPC is
highlighted when its name, and its id or menu option, match a step of the path that starts near it.
Things in a house are matched by id or name alone, since every house is the same place to Shortest Path. Chat options
and minigame teleports are only highlighted for a step that starts near you.

If you change your path while a menu is open, close and reopen it. For a path to use a menu at all, turn on that
kind of transport in Shortest Path's settings (spirit trees, the house and its jewellery box, teleportation items).

## Development

`./gradlew runClient` starts RuneLite with the plugin loaded; turn on Shortest Path and Better Teleport Menu from the
Plugin Hub there to try it. `./gradlew test` runs the tests for the name matching.
