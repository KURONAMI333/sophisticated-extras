# Sophisticated Extras

A small add-on for Sophisticated Storage. It puts the item you have stored most of on the front of a chest, barrel or shulker box, so you can tell at a glance what a container holds.

The most abundant item is chosen from the whole container, and the first slot holding that item is shown. The display updates when the contents change, once per server tick. If you pick a slot yourself in the container's own settings screen, that choice is left alone; removing all of your choices returns the container to automatic display. The feature is enabled by default and can be turned off in the config.

Limited Barrels are not affected: their own display already shows each slot.

No new right-click action is added. Opening, inserting and taking items work exactly as they do in Sophisticated Storage.

## Requirements

- Minecraft 1.21.1
- NeoForge 1.21.1, or the unofficial Fabric port of Sophisticated Storage 1.21.1
- Sophisticated Storage and Sophisticated Core

## Configuration

| Option | Default | Effect |
|---|---|---|
| `autoDisplayEnabled` | `true` | Turn automatic front display on or off |

On NeoForge this is a server config entry in `sophisticatedextras-server.toml`. On the Fabric port it is `config/sophisticatedextras.json`.

## Downloads and support

Downloads are published on CurseForge when a release is ready. For bugs and questions, comment on the CurseForge page or DM [@kuronami333 on X](https://x.com/kuronami333).

Source: this repository. All Rights Reserved; free to include in any modpack. See [LICENSE](LICENSE).
