# Stellar Tome (1.12.2, UniGUI)

One book that holds all your guide books and turns into whichever one you pick, written from scratch in the
spirit of Akashic Tome. The picker screen is built with [UniGUI](https://github.com/DeusSixik/UniGUI) over a
starfield background.

## Requirements

* Cleanroom Loader (1.12.2 on Java 21+)
* UniGUI `1.7.5-cleanroom-1.12.2`

## Using it

* **Craft the tome:** book + bookshelf (shapeless).
* **Add books:** craft the tome together with one or more guide books (shapeless). A book that's already in the
  tome is refused (no crafting result). Patchouli books, GuideME guides and written books are told apart by which
  book they are, so different ones can all go in.
* **Open a book:** right-click the tome, then click a book. The tome turns into that book, so it works exactly
  like the real one.
* **Look up a block:** sneak + right-click a block with the tome to switch to the book for that block's mod (the
  book's icon shows next to the crosshair when there is one). With no book for it, chat offers links instead
  (and the crosshair hint names the wiki the first link goes to):
  [minecraft.wiki](https://minecraft.wiki) for vanilla blocks, [ftbwiki.org](https://ftbwiki.org) for modded ones,
  and the [FTB Fandom wiki](https://ftb.fandom.com) as a last resort. Per-mod guide links, mod aliases (a mod's
  blocks using another mod's book) and the wiki addresses are in the config.
* **Back to the tome:** sneak + left-click on air. Dropping a turned tome also turns it back (configurable).
* **Take a book out:** Shift-click it in the tome screen.
* **Convert an Akashic Tome:** put the Akashic Tome alone in a crafting grid to get a Stellar Tome holding all its
  books. Put a Stellar Tome next to it to merge the books into that tome instead (refused if that would hold a
  book twice). An Akashic Tome that is currently turned into a book works too.

Which items count as books is set in `config/stellartome.cfg` (item whitelist/blacklist, name keywords, or allow
any item). The Matter Overdrive Data Pad is always accepted unless you blacklist it.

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

The jar is `build/libs/StellarTome-1.12.2-<version>.jar`. `runClient` does not work (RFG's dev client is Forge on
Java 8, which can't load UniGUI); test in a Cleanroom instance with the UniGUI jar.

## Releasing

Push a version tag (`v1.0.1`, or just `1.0.1`) and the **Build and Release** workflow builds the mod, runs the
tests and publishes a GitHub Release with the jar. The tag's version goes into the jar (file name, `mcmod.info` and
`@Mod` version). It can also be started from the Actions tab with a version typed in. The workflow isn't specific to
this mod; it works for other RFG 2.0.6 (Forge or Cleanroom) mods too.

`background-source.webp` is the original background image; the mod uses a 1536x1024 PNG made from it at
`src/main/resources/assets/stellartome/textures/gui/background.png`.
