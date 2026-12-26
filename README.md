# Stellar Tome (UniGUI) [![Build and Release](https://github.com/superJK92iscool/StellarTome/actions/workflows/release.yml/badge.svg)](https://github.com/superJK92iscool/StellarTome/actions/workflows/release.yml)

One book that holds all your guide books and turns into whichever one you pick, written from scratch in the
spirit of Akashic Tome. The picker screen is built with [UniGUI](https://github.com/DeusSixik/UniGUI) over a
starfield background.

## Requirements

One jar, `StellarTome-<version>.jar`, works on all of these. It needs the [UniGUI](https://modrinth.com/mod/uni-gui)
jar for your version and loader (works with UniGUI 1.8.1 and 1.9.0):

| Minecraft | Loaders | Also needed |
| --- | --- | --- |
| 1.7.10 | Forge with GTNH's lwjgl3ify | UniMixins, lwjgl3ify |
| 1.12.2 | Cleanroom | Scalar (Legacy) |
| 1.20.1 | Fabric, Forge | Fabric API on Fabric |
| 1.21.1 | Fabric, Forge*, NeoForge | Fabric API on Fabric |
| 26.1.2, 26.2, 26.3 | Fabric, Forge, NeoForge | Fabric API on Fabric |

\* UniGUI (1.8.1 and 1.9.0) itself crashes while loading on Forge 1.21.1 (`Unsupported Forge ScreenEvent.MouseScrolled API`), so
that one needs a UniGUI version that fixes it. NeoForge 1.21.1 is fine.

## Using it

* **Craft the tome:** book + bookshelf (shapeless).
* **Add books:** craft the tome together with one or more guide books (shapeless). A book that's already in the
  tome is refused (no crafting result). Patchouli books, GuideME guides and written books are told apart by which
  book they are, so different ones can all go in.
* **Add a book the tome doesn't recognise:** right-click the tome, press **+ Add** and click the item. This takes any
  modded item you carry, except blocks, food, things with durability and items that are named like something you use
  up (packages, loot bags, presents, potions, scrolls and so on, such as Silent Gear's blueprint package). Only add guide books this way: while the tome
  is turned into an item, using that item up uses up the tome with everything in it.
* **Open a book:** right-click the tome, then click a book. The tome turns into that book, so it works exactly
  like the real one.
* **Look up a block:** sneak + right-click a block with the tome to switch to the book for that block's mod (the
  book's icon shows next to the crosshair when there is one). With no book for it, chat offers links instead
  (and the crosshair hint names the wiki the first link goes to):
  [minecraft.wiki](https://minecraft.wiki) for vanilla blocks, the [FTB Fandom wiki](https://ftb.fandom.com) for
  modded ones, and [ftbwiki.org](https://ftbwiki.org) or
  [moddedmc.wiki](https://moddedmc.wiki) as other places to try (the last one is searched for the mod, not the block). Per-mod guide links, mod aliases (a mod's
  blocks using another mod's book) and the wiki addresses are in the config.
* **Back to the tome:** sneak + left-click on air. Dropping a turned tome also turns it back (configurable).
* **Take a book out:** Shift-click it in the tome screen.
* **Convert an Akashic Tome:** put the Akashic Tome alone in a crafting grid to get a Stellar Tome holding all its
  books. Put a Stellar Tome next to it to merge the books into that tome instead (refused if that would hold a
  book twice). An Akashic Tome that is currently turned into a book works too.
* **Convert an Eccentric Tome** (Minecraft 1.20.1 and newer): the same way. If both mods are installed, book +
  bookshelf may give an Eccentric Tome, since both use that recipe; an empty one converts too.

Which items count as books is set in `config/stellartome.cfg` (item whitelist/blacklist, name keywords, or allow
any item). The Matter Overdrive Data Pad and all Tinkers' Construct books are always accepted unless you blacklist
them. If a real book is refused because of its name, add it to `whitelistedItems`; if something that isn't a book gets
in, add it to `blacklistedItems`. `forceAdd = false` limits **+ Add** to recognised books; on a server, the server's setting counts.

## Preloaded tomes in pack scripts

Stellar Tome stores its books in the same layout that modpack scripts use for Akashic Tome, under its own name.
To move a script such as FTB Sky Odyssey's preloaded tome over, replace `akashictome` with `stellartome`
everywhere in it (the item and the `:data`, `:is_morphing` and `:definedMod` tags). A script changed only to
`<stellartome:tome>` that still uses `akashictome:` tags works too.

The full format is in [docs/FORMAT.md](docs/FORMAT.md). It was written from public pack scripts and this mod's own
design; Stellar Tome contains no Akashic Tome code and doesn't need it installed.

## Building

```
./gradlew build
```

This builds every version and merges them into `build/libs/StellarTome-<version>.jar`. JDKs 8, 17, 21 and 25 are
needed; Gradle runs on 25.

* `core/`: what every version shares (the screen, the crosshair hint, wiki links, book rules, settings).
* `versions/<minecraft>/<loader>/`: each version's own code, always in the package `stellartome`. Code shared by the
  newer versions is in `versions/modern` and `versions/26.x`. 1.7.10 and 1.12.2 are separate RetroFuturaGradle builds.
* `boot/`: the small entry points each loader finds first, which pick the right version's code, and the resources.
* The merge moves each version's classes to a package of their own, such as `stellartome.v1_21_1_fabric`. Everything is
  compiled for Java 17 so that every loader can read the jar.
* `selftest/`: an in-game check, never part of a normal build.

## Releasing

Push a version tag (`v1.0.1`, or just `1.0.1`) and the **Build and Release** workflow builds the mod, runs the
tests and publishes a GitHub Release with the jar. The tag's version goes into the jar (file name, `mcmod.info` and
`@Mod` version). It can also be started from the Actions tab with a version typed in.

The same run uploads the jar to CurseForge, with every version and loader ticked and the release notes as the
changelog. That needs an [API token](https://www.curseforge.com/account/api-tokens) saved as a repository secret named
`CF_API_TOKEN`; without it, only the GitHub Release is made. When adding a Minecraft version, also add it to
`CF_MINECRAFT` in `.github/workflows/release.yml`. Modrinth is still uploaded by hand: the one jar goes there once,
with every version and loader from the table ticked.

`background-source.webp` is the original background image; the mod uses a 1536x1024 PNG made from it at
`boot/src/main/resources/assets/stellartome/textures/gui/background.png`. The **+ Add** screen has its own,
`add_background.png` in the same folder, for now a copy. To change either, replace the file (or override it with a
resource pack); 3:2 images such as 1536x1024 aren't stretched.
