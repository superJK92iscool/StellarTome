package stellartome.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class WikiLinksTest {
    private static List<String> urls(String mod, String modName, String block) {
        return WikiLinks.message(mod, modName, block, (key, args) -> key).stream().flatMap(List::stream)
                .map(WikiLinks.Part::url).filter(url -> url != null).toList();
    }

    @Test
    void moddedBlocksGetThreeWikis() {
        assertEquals(List.of(
                "https://ftb.fandom.com/wiki/Special:Search?search=Steel%20%26%20Co&go=Go",
                "https://ftbwiki.org/Special:Search?search=Steel%20%26%20Co",
                "https://moddedmc.wiki/en/browse?query=Simply%20Swords"),
                urls("simplyswords", "Simply Swords", "Steel & Co"));
    }

    @Test
    void vanillaBlocksGetTheMinecraftWiki() {
        assertEquals(List.of("https://minecraft.wiki/w/Special:Search?search=Stone"),
                urls(null, "Minecraft", "Stone"));
    }

    @Test
    void aWikiCanBeTurnedOffOrChanged() {
        String mod = TomeSettings.modWikiUrl;
        String fallback = TomeSettings.fallbackWikiUrl;
        String modded = TomeSettings.moddedWikiUrl;
        try {
            TomeSettings.modWikiUrl = "";
            TomeSettings.fallbackWikiUrl = "";
            TomeSettings.moddedWikiUrl = "https://moddedmc.wiki/project/{modid}";
            assertEquals(List.of("https://moddedmc.wiki/project/oritech"), urls("oritech", "Oritech", "Pulverizer"));
            assertEquals("stellartome.wiki.moddedmc", WikiLinks.firstLinkName("oritech", "Oritech", (k, a) -> k));
        } finally {
            TomeSettings.modWikiUrl = mod;
            TomeSettings.fallbackWikiUrl = fallback;
            TomeSettings.moddedWikiUrl = modded;
        }
    }
}
