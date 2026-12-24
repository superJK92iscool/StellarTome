package stellartome.core.client;

import java.lang.reflect.Field;

/** Pretends the mouse is over the first book in the open tome screen. */
public final class Hover {
    public static String firstBook() throws Exception {
        for (Field field : TomeScreen.class.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.getType() == TomeScreen.class && field.get(null) != null) {
                Object screen = field.get(null);
                Field gridField = TomeScreen.class.getDeclaredField("grid");
                gridField.setAccessible(true);
                BookGridWidget grid = (BookGridWidget) gridField.get(screen);
                set(grid, "mouseX", grid.layoutBounds().x() + 12);
                set(grid, "mouseY", grid.layoutBounds().y() + 12);
                return grid.hoveredEntry() == null ? null : grid.hoveredEntry().name();
            }
        }
        return null;
    }

    /** Presses the add button. */
    public static void addMode() throws Exception {
        Object button = field(TomeScreen.class, field(TomeScreen.class, null, "current"), "modeButton");
        ((Runnable) field(ButtonWidget.class, button, "onClick")).run();
    }

    /** How many cards the grid shows. */
    public static int entries() throws Exception {
        Object grid = field(TomeScreen.class, field(TomeScreen.class, null, "current"), "grid");
        return ((java.util.List<?>) field(BookGridWidget.class, grid, "entries")).size();
    }

    private static Object field(Class<?> type, Object owner, String name) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }

    public static void send(stellartome.core.TomeAction action, String key) {
        TomeClient.platform().send(action, false, key);
    }

    private static void set(BookGridWidget grid, String name, float value) throws Exception {
        Field field = BookGridWidget.class.getDeclaredField(name);
        field.setAccessible(true);
        field.setFloat(grid, value);
    }
}
