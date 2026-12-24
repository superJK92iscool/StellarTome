package stellartome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import org.junit.jupiter.api.Test;

class BookIdentityTest {
    private static NBTTagCompound tag(String... keyValues) {
        NBTTagCompound tag = new NBTTagCompound();
        for (int i = 0; i < keyValues.length; i += 2) {
            tag.setString(keyValues[i], keyValues[i + 1]);
        }
        return tag;
    }

    @Test
    void differentPatchouliBooksAreDifferent() {
        assertNotEquals(
                BookIdentity.key("patchouli:guide_book", 0, tag("patchouli:book", "botania:lexicon")),
                BookIdentity.key("patchouli:guide_book", 0, tag("patchouli:book", "psi:encyclopaedia_psionica")));
    }

    @Test
    void samePatchouliBookIsDuplicateEvenWithOtherNbt() {
        NBTTagCompound read = tag("patchouli:book", "botania:lexicon");
        read.setInteger("someReadingState", 7);
        assertEquals(
                BookIdentity.key("patchouli:guide_book", 0, tag("patchouli:book", "botania:lexicon")),
                BookIdentity.key("patchouli:guide_book", 0, read));
    }

    @Test
    void differentGuideMeGuidesAreDifferent() {
        assertNotEquals(
                BookIdentity.key("guideme:guide", 0, tag("guide", "ae2:guide")),
                BookIdentity.key("guideme:guide", 0, tag("guide", "guideme:showcase")));
    }

    @Test
    void ordinaryBooksIgnoreNbt() {
        NBTTagCompound dataPadState = tag("page", "3");
        dataPadState.setTag("whitelist", new NBTTagList());
        assertEquals(
                BookIdentity.key("matteroverdrive:data_pad", 0, null),
                BookIdentity.key("matteroverdrive:data_pad", 0, dataPadState));
    }

    @Test
    void metadataMatters() {
        assertNotEquals(BookIdentity.key("somemod:manual", 0, null), BookIdentity.key("somemod:manual", 1, null));
    }

    @Test
    void writtenBooksUseTitleAndAuthor() {
        NBTTagCompound a = tag("title", "Notes", "author", "Steve");
        NBTTagCompound copy = tag("title", "Notes", "author", "Steve");
        copy.setInteger("generation", 1);
        NBTTagCompound other = tag("title", "Notes", "author", "Alex");
        assertEquals(BookIdentity.key("minecraft:written_book", 0, a),
                BookIdentity.key("minecraft:written_book", 0, copy));
        assertNotEquals(BookIdentity.key("minecraft:written_book", 0, a),
                BookIdentity.key("minecraft:written_book", 0, other));
    }

    @Test
    void writableBooksUseContents() {
        NBTTagCompound one = new NBTTagCompound();
        NBTTagList pages = new NBTTagList();
        pages.appendTag(new NBTTagString("hello"));
        one.setTag("pages", pages);
        NBTTagCompound two = new NBTTagCompound();
        NBTTagList pages2 = new NBTTagList();
        pages2.appendTag(new NBTTagString("world"));
        two.setTag("pages", pages2);
        assertNotEquals(BookIdentity.key("minecraft:writable_book", 0, one),
                BookIdentity.key("minecraft:writable_book", 0, two));
        NBTTagCompound named = one.copy();
        named.setTag("display", tag("Name", "My notes"));
        assertEquals(BookIdentity.key("minecraft:writable_book", 0, one),
                BookIdentity.key("minecraft:writable_book", 0, named));
    }
}
