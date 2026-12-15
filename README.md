# Sophisticated Extras

Additions for Sophisticated Storage: chests show their contents on the front by themselves, a storage controller opens one list of every connected container, and the compost, magnet and filter upgrades get the settings they were missing.

## Features

- **Automatic front display** — A chest, barrel or shulker box shows the item it holds the most of on its front, and updates when the contents change. Pick a display slot in the storage's own settings to pin it, or click the toggle button in the Item Display tab to turn automatic display off and clear the front label for that container.
- **Controller item list** — Right-click a storage controller with an empty hand to see the combined contents of every connected container in one screen. Search by name or `@mod`, sort by count, name or mod, and take items out or put them in from there.
- **Compost upgrade** — Turns compostable items inside the storage into bone meal, at the same odds as a vanilla composter. Crafted from an upgrade base and four composters.
- **Magnet range** — Each magnet upgrade gets its own range, from 1 up to the range the server config allows.
- **Filter by side** — Choose which sides of the storage a filter upgrade applies to. With no side selected it works on every side, as before.
- **Chest merging control** — Set `chestAutoMerge` to `false` and Sophisticated chests stop merging into double chests when you place them next to each other. Sneak-place against the side of a chest to merge on purpose.
- **Recipes from other mods' chests** — Chests and barrels from Carved Wood, More Chest Variants, Woodworks and Ars Nouveau can be crafted with a lever into Sophisticated chests and barrels of the matching wood. Each recipe only loads when its mod is installed.

## Requirements

- Minecraft 1.20.1 (Forge / Fabric), 1.21.1 (NeoForge / Fabric), or 26.3 (NeoForge)
- Sophisticated Storage and Sophisticated Core (on Fabric, the unofficial Fabric ports)

## Configuration

| Option | Default | Effect |
|---|---|---|
| `autoDisplayEnabled` | `true` | Turn automatic front display on or off |
| `controllerListEnabled` | `true` | Enable the combined item list when right-clicking a storage controller with an empty hand |
| `compostUpgradeEnabled` | `true` | Enable the compost upgrade |
| `magnetRangeEnabled` | `true` | Enable per-upgrade magnet range controls |
| `filterFacesEnabled` | `true` | Enable per-side filter controls |
| `chestAutoMerge` | `true` | Allow adjacent Sophisticated chests to merge automatically on placement |

On NeoForge and Forge this is stored in `sophisticatedextras-server.toml` (synced on 26.3). On Fabric it is `config/sophisticatedextras.json`.

## Downloads and support

Downloads are published on [CurseForge](https://www.curseforge.com/minecraft/mc-mods/sophisticated-extras).
Bugs and questions: comment on the CurseForge page, or DM [@kuronami333 on X](https://x.com/kuronami333).

All Rights Reserved. Free to put in any modpack, on any platform, monetised or not - no permission needed, no credit required. See [LICENSE](LICENSE).
