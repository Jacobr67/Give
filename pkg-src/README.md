# Give 1.0.0 (mod for EdenMods)

Put anything in the game into your bag: press **F7** in your own singleplayer world and a menu opens with every
item, block and resource in the game, each drawn with its real picture. Click one and it is in your inventory.

## Features
- **Every item in one menu**: a picture grid of all items, tools, clothing, resources, building blocks (every shape and
  material) and placeable parts, read from the game itself, so nothing is missing and nothing is typed by hand.
- **Search while you type**: just start typing; the grid narrows down as you type. Backspace deletes, Delete clears.
- **Tabs**: All, Resources, Blocks, Items, Tools and Other, each with a count that follows your search.
- **Amount selector**: 1, 10, 100 or a full stack. Left click gives the selected amount, right click gives 1.
- **Never too much**: Give only hands over what fits in your bag. When the bag is nearly full it gives what fits and
  tells you how many did not; when it is full it gives nothing. Nothing is dropped on the ground and nothing is
  written to your save other than the items that really arrived in your bag.
- **Singleplayer only**: it refuses to work in co-op sessions and on other players' servers.
- Mouse wheel, arrow keys, Page Up / Page Down, Home and End change the page. Esc, F7 or Close shuts the menu.
- Switch the mod on or off at any time in the F8 mod menu.

## Settings
`give.properties` in the mod folder: `key` (the key that opens the menu, default F7) and `defaultAmount`
(1, 10, 100 or stack). Changes apply the next time the game starts.

## Requirements
- EdenMods (Eden Mod Loader 0.7.2 or newer). Singleplayer.
- The folder `give` from the zip for your game version: "Give (1.11)" for the regular game,
  "Give (1.11d beta)" for the Steam beta.

## Install
1. Copy the folder `give` into the `mods` folder of the matching EdenMods setup (the installer script does this for you).
2. Start the game through the EdenMods launch option, load a world and press F7.

Uninstall: delete the `give` folder while the game is closed. Items you gave yourself stay in your bag or wherever you
put them: they are normal game items.

## Good to know
- Items you give count as found in the game's own progress tracking, just like items you pick up.
- The "Other" tab holds placeable parts and terrain pieces that the game lists as items. Some of them are only useful
  with the matching build tools.
- Elements the game hides from its own menus (internal helper objects) are not listed.

---
Made by Jacob Rasmussen. Code and documentation are original work for this mod.
This unofficial community mod only works with a copy of the game that you already own and includes no game files.

Unofficial community project for Eden Crafters. Not affiliated with, endorsed by or supported by Osaris Games.
