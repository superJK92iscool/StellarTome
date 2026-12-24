package stellartome.mc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * On a tome that is turned into a book: what is needed to turn it back.
 *
 * @param key          the key the book is stored under
 * @param others       the other books
 * @param tome         the tome without its books (keeps its name and anything else on it)
 * @param originalName the book's own custom name
 */
public record Turned(String key, BookMap others, ItemStack tome, Optional<Component> originalName) {
    public static final Codec<Turned> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("key").forGetter(Turned::key),
            BookMap.CODEC.optionalFieldOf("books", BookMap.EMPTY).forGetter(Turned::others),
            ItemStack.CODEC.fieldOf("tome").forGetter(Turned::tome),
            ComponentSerialization.CODEC.optionalFieldOf("original_name").forGetter(Turned::originalName)
    ).apply(i, Turned::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Turned> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Turned::key,
            BookMap.STREAM_CODEC, Turned::others,
            ItemStack.STREAM_CODEC, Turned::tome,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, Turned::originalName,
            Turned::new);

    @Override
    public boolean equals(Object other) {
        return other instanceof Turned t && key.equals(t.key) && others.equals(t.others)
                && ItemStack.matches(tome, t.tome) && originalName.equals(t.originalName);
    }

    @Override
    public int hashCode() {
        return (key.hashCode() * 31 + others.hashCode()) * 31 + ItemStack.hashItemAndComponents(tome);
    }
}
