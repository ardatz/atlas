# Atlas

*Türkçe: [README.tr.md](README.tr.md)*

Atlas rebuilds the interface of Minecraft out of the world itself. The menus are places: behind every screen is a small
block world with its own light, and choosing something moves the camera there. Buttons are slabs of stone that slide out
from the wall, panels come together block by block, and what you hold is held by a hand.

It is a client-side Fabric mod for Minecraft 26.3. Nothing is sent to servers and nothing changes in the game's rules.

![Title screen](docs/screenshots/title.jpg)

## What is in it

- **Menus**: title, worlds, servers, options and all their pages, packs, languages, controls and world creation stand in
  one connected world with day and night.
- **Game screen**: a belt of loose slots, health and hunger as moving liquid or as single hearts and haunches, hidden
  hunger drawn round the food itself, armour as chestplates in their own metal, a horizon compass, boss bars, effects,
  chat, scoreboard and player list.
- **Screen layout**: drag every piece of the game screen where you want it. Pieces snap to edges and to each other, keep
  their place in other window sizes, and can be reset one by one or all together. Open it with **H** or from Atlas
  settings.
- **Hands**: the game's own arm stays when you hold something in the main hand, and holds it. A shield is held by a
  grip on its inner side. A lantern hangs from its chain below a hand reaching
  down, and swings as you walk, turn, jump and strike. An empty hand is exactly the game's.
- **Containers and books**: every chest, copper chest, barrel and shulker box opens in its own material. Books open, turn
  their pages and close.
- **F5**: the camera flies to its new place instead of cutting, and does not pass through blocks. The
  rear view stands over the right or left shoulder, or straight behind as in the game, and its crosshair marks what you
  would really hit.
- **Loading**: long work at startup, on entering and on leaving a world is cut into pieces so the picture keeps moving, and
  the world is only shown once it runs evenly.
- **Tools**: sorting for containers and your own pack (**Z** or a button), search and deposit in containers, mouse shortcuts, zoom (**C**), saved places (**N**) and a
  compass that remembers your bed, your portal and where you died (**B** locks the target).

Everything can be switched off in *Options, Atlas*. Animations, menus included, have four levels: Off, Reduced, Medium
and Full. *Original Minecraft* puts the whole interface back to the game's own.

![Screen layout](docs/screenshots/layout_editor.jpg)

## Installing

Fabric Loader 0.20 or newer, Fabric API and Java 25 are needed. Put `atlas-<version>.jar` in the `mods` folder.
Atlas does not run together with **Atlas Lite** (`atlasmenu`): remove one of the two.

If a newer version is published, Atlas asks before it downloads anything.

## Building

```
JAVA_HOME=/path/to/jdk-25 ./gradlew build
```

The jar is in `build/libs`.

## Licence

GPL-3.0-only. All pictures of its own are drawn by code; everything else you see comes from the game or from your
resource packs.
