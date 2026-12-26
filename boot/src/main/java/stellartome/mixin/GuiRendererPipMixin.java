package stellartome.mixin;

import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

/**
 * Works around a crash between UniGUI and NeoForge 26.1.2 / 26.2 whenever an entity is drawn in a GUI. UniGUI 1.9.0
 * fixed it only in its 26.3 build; resetting the counter is harmless there.
 *
 * <p>UniGUI's {@code MixinGuiRendererEntityPool} hands out its own {@code GuiEntityRenderer} for every entity
 * after the first one in a frame. NeoForge already pools these renderers itself and expects a
 * {@code PictureInPictureRendererPool} from the same map, so it fails with a ClassCastException. NeoForge also
 * calls {@code preparePictureInPictureState} twice per state, so even one entity triggers it.</p>
 *
 * <p>Resetting UniGUI's per-frame counter before every call makes UniGUI always return NeoForge's own pool,
 * which already handles several entities per frame. Without UniGUI's field this does nothing.</p>
 *
 * <p>The mixin config is listed in the shared neoforge.mods.toml, so it also loads on NeoForge 1.21.1, which has no
 * GuiRenderer. {@code @Pseudo} lets Mixin skip it there, and the target is named by string so this compiles against
 * boot's stubs.</p>
 */
@Pseudo
@Mixin(targets = "net.minecraft.client.gui.render.GuiRenderer")
public abstract class GuiRendererPipMixin {
    @Unique
    private static Field stellartome$uniguiIndex;
    @Unique
    private static boolean stellartome$looked;

    @Inject(method = "preparePictureInPictureState", at = @At("HEAD"), require = 0)
    private void stellartome$resetUniGuiPool(PictureInPictureRenderState state, int guiScale, boolean firstPass,
                                                   CallbackInfoReturnable<Boolean> callback) {
        Field field = stellartome$field(getClass());
        if (field == null) return;
        try {
            field.setInt(this, 0);
        } catch (IllegalAccessException ignored) {
        }
    }

    @Unique
    private static Field stellartome$field(Class<?> type) {
        if (!stellartome$looked) {
            stellartome$looked = true;
            search:
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (field.getType() == int.class && field.getName().contains("entityIndex")) {
                        try {
                            field.setAccessible(true);
                            stellartome$uniguiIndex = field;
                            LoggerFactory.getLogger("stellartome")
                                    .info("Applied the UniGUI/NeoForge picture-in-picture fix ({})", field.getName());
                        } catch (RuntimeException e) {
                            LoggerFactory.getLogger("stellartome")
                                    .warn("Could not apply the UniGUI/NeoForge picture-in-picture fix", e);
                        }
                        break search;
                    }
                }
            }
        }
        return stellartome$uniguiIndex;
    }
}
