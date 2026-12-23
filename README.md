# <img src="icon.png" width="32" alt=""> Shortest Path Highlight

Shows you what to click next when you're following a path from the
[Shortest Path](https://runelite.net/plugin-hub/show/shortest-path) plugin.

Shortest Path tells you to take a spirit tree to the Grand Exchange. This plugin highlights "Grand Exchange" when you
open the spirit tree's menu, so you don't have to look for it.

![A spirit tree menu with Grand Exchange highlighted](docs/images/menu.png)

*The menu and chat option pictures on this page are illustrations. The house one is a real screenshot.*

## Getting started

1. Install **Shortest Path** and **Shortest Path Highlight** from the Plugin Hub.
2. Set a target in Shortest Path, for example by right-clicking the world map.
3. Follow the path. The next thing to click is highlighted when you reach it.

For a path to use a kind of transport, it has to be turned on in Shortest Path's settings.

## What it highlights

### Teleport menus

- Spirit trees, the jewellery box and the portal nexus
- Items and capes with a teleport menu, such as the max cape, achievement diary cape and Xeric's talisman
- Quetzals, gnome gliders, magic mushtrees and charter ships

In a list that scrolls, the teleport is scrolled into view when the menu opens.
[Better Teleport Menu](https://runelite.net/plugin-hub/show/better-teleport-menu)'s custom hotkeys and names work too,
but you don't need that plugin.

### NPCs

NPCs who take you somewhere on the path, such as Renu, ship captains, gnome glider pilots and magic carpet merchants.

### Your house

The portal, jewellery box, mounted item, fairy ring, spirit tree, obelisk or exit portal to use. If your house doesn't
have the right portal, the portal nexus is highlighted instead.

![A house with the Waterbirth Island portal highlighted, as the next step of the path](docs/images/house.png)

### Chat options

The option to pick when a teleport or an NPC on the path asks where you want to go.

![Chat options with Wintertodt Camp highlighted](docs/images/chat-options.png)

### Minigame teleports

Each click in turn: the chat channel panel, the Grouping tab, the minigame and the Teleport button.

Spells, inventory items and bank items aren't on this list because Shortest Path highlights those itself.

## Settings

| Setting | Default | What it does |
| --- | --- | --- |
| Fill colour | `#2300FFFF` | The colour drawn over what to click. The first two digits are how solid it is. |
| Outline | On | Draws a solid border as well. |
| Highlight NPCs | On | Highlights NPCs on the path. |
| Highlight house teleports | On | Highlights what to click in a player-owned house. |
| Highlight chat options | On | Highlights the chat option to pick. |
| Highlight minigame teleports | On | Highlights each click to a minigame teleport. |

## If nothing is highlighted

- Check that Shortest Path is turned on and showing a path.
- If you changed your path while a menu was open, close the menu and open it again.
- Chat options and minigame teleports are only highlighted within 15 tiles of where the path uses them.

Still nothing? Open an issue saying where you were, where the path was going and which menu was open.

## Development

`./gradlew runClient` starts RuneLite with the plugin loaded and debug logging on. Install Shortest Path from the
Plugin Hub there to try it. `./gradlew test` runs the tests.

The plugin only reads the path, through Shortest Path's
[plugin messages](https://github.com/Skretzo/shortest-path/blob/master/docs/Cross-plugin-communication.md). It never
changes the path or Shortest Path's settings, and never clicks anything for you.

## Licence

[BSD 2-Clause](LICENSE)
