# Stellar Tome NBT format

This is the specification Stellar Tome is implemented against. It follows the "book of books" layout used by modpack
scripts for Akashic Tome on 1.12.2, so such a script works for Stellar Tome after replacing `akashictome` with
`stellartome` everywhere in it.

**Sources.** The shape of the format comes only from public pack data: the preloaded-tome script shipped in FTB Sky
Odyssey (`scripts/AkashicTome.zs`), which uses `<modid>:data`, `<modid>:is_morphing` and `<modid>:definedMod`.
Everything else below is Stellar Tome's own design. No code from Akashic Tome is used.

**Versions.** Everything below applies to Minecraft 1.7.10, 1.12.2 and 1.20.1. From 1.21.1 on, items have components
instead of free NBT; see [Minecraft 1.21.1 and newer](#minecraft-1211-and-newer).

## The tome item

Item id: `stellartome:tome`.

| Tag | Type | Meaning |
| --- | --- | --- |
| `stellartome:data` | compound | The stored books. Each entry maps a **key** to a saved item stack (`id`, `Count`, `Damage`, optional `tag`). |
| `stellartome:is_morphing` | byte | Allowed on the tome item (scripts often set it) and ignored there. Removed the first time the tome changes. |

### Keys

A key names one stored book. Scripts usually use the mod id (`botania`), and a second book from the same mod
gets a made-up key (`rftools1`). Any string works as long as it's unique within the compound.

When Stellar Tome stores a book itself, the key is:

1. the book's `stellartome:definedMod` tag, if it has one;
2. otherwise the id of the mod that made the item (Forge's `Item#getCreatorModId`, which lets one item that
   holds many books, such as Patchouli's, name the right mod);
3. otherwise the namespace of the item id.

If that key is already used, `1`, `2`, ... is appended until it's free.

Books are shown in the tome screen sorted by name; the keys only identify them.

### Books inside the tome

A stored book is a normal saved item stack. It may carry `stellartome:definedMod` (string), the key it is stored
under; scripts set it, and Stellar Tome sets it on every book it stores. It's removed again when a book is taken out
of the tome.

## A tome turned into a book

When a book is picked, the tome item becomes that book (so the book's own right-click works), carrying:

| Tag | Type | Meaning |
| --- | --- | --- |
| `stellartome:is_morphing` | byte `1` | Marks the stack as a tome turned into a book. Only counts on items that aren't `stellartome:tome`. |
| `stellartome:data` | compound | The other books, in the same layout as on the tome. |
| `stellartome:definedMod` | string | The key the book goes back under. |
| `stellartome:tome` | compound | The tome item's own other NBT (for example a custom name), restored when it turns back. Optional. |
| `stellartome:originalName` | string | The book's own custom name, if it had one, restored when it turns back. Optional. |

Its display name is set to `Stellar Tome (<book name>)`.

Turning back removes all of the above from the book, restores its name, and puts it back into `stellartome:data`
under its key on a new `stellartome:tome`.

## Compatibility input

Read in addition to the format above, and rewritten into it the first time the tome changes (or as soon as it
sits in an inventory on the server):

* **The same layout with the `akashictome:` prefix** on a `stellartome:tome` (an unchanged Akashic Tome script with
  only the item id swapped). `akashictome:` tags are removed from the books.
* **`stellartome:books`**, a list of saved item stacks written by Stellar Tome's first development builds, plus
  their `stellartome:morphed` / `stellartome:slot` / `stellartome:originalName` tags on turned tomes.

## Converting an Akashic Tome

Crafting an Akashic Tome (item `akashictome:tome`, or any item with `akashictome:is_morphing` set) alone gives a
Stellar Tome with the same books under the same keys. A turned Akashic Tome counts the book it currently is as one
of the books; its custom name is removed. With a Stellar Tome in the grid too, the books are added to that tome
(refused if any of them is already in it).

## Converting an Eccentric Tome

Works like the above, on Minecraft 1.20.1 and newer, for `eccentrictome:tome` and any book it is turned into. What is
read:

| Minecraft | Name | Contents |
| --- | --- | --- |
| 1.20.1 | `eccentrictome:mods` | The books, by mod and then numbered. |
| 1.20.1 | `eccentrictome:books` | The same from its older versions, with one book per mod. |
| 1.20.1 | `eccentrictome:is_tome` | Set on a book the tome is turned into. |
| 1.21.1+ | `eccentrictome:tome_data` | The books, as a list per mod. Includes the one it is turned into. |
| 1.21.1+ | `eccentrictome:is_active_book` | Set on a book the tome is turned into. |

The 1.20.1 tags are also read on newer versions, where Minecraft moves them into `minecraft:custom_data`. No Eccentric
Tome code is used; the layout is from its public source and from tomes made in the game.

## Duplicates

A book can't be added if the tome already holds the same book. Usually that means the same item and metadata;
items that are one item for many books are told apart by the tag that names the book (`patchouli:book` for
`patchouli:guide_book`, `guide` for `guideme:guide`, title and author for `minecraft:written_book`, the contents for
`minecraft:writable_book`).

## Example (CraftTweaker)

```zenscript
var tome = <stellartome:tome>.withTag({
    "stellartome:is_morphing": 1 as byte,
    "stellartome:data": {
        botania: {id: "botania:lexicon", Count: 1 as byte, Damage: 0 as short,
                  tag: {"stellartome:definedMod": "botania"}},
        rftools1: {id: "rftools:rftools_shape_manual", Count: 1 as byte, Damage: 0 as short,
                   tag: {"stellartome:definedMod": "rftools1"}}
    }
});
recipes.addShapeless(tome, [<minecraft:dirt>]);
```

## Minecraft 1.21.1 and newer

| Component | On | Contents |
| --- | --- | --- |
| `stellartome:books` | the tome | A map from key to saved item stack. The keys work as above. |
| `stellartome:turned` | a book the tome turned into | The other books, the key this book goes back under, and what's needed to restore the tome and the book's own name. |

A `stellartome:data` tag in the old layout inside `minecraft:custom_data` is still read, and moved into the component
the first time the tome changes.
