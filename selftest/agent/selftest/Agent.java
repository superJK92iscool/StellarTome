package selftest;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;

/** Finds the mod's classes in the running game and calls their self-test ten times a second. */
public final class Agent {
    public static void premain(String args, Instrumentation inst) {
        Thread thread = new Thread(() -> {
            try {
                Method tick = null;
                while (true) {
                    Thread.sleep(tick == null ? 1000 : 100);
                    if (tick == null) {
                        for (Class<?> c : inst.getAllLoadedClasses()) {
                            if (c.getName().matches("stellartome\\.v.*\\.(mc\\.ModernClient|client\\.LegacyClient)")) {
                                String pkg = c.getName().substring(0, c.getName().indexOf('.', 12));
                                System.out.println("SELFTEST found " + pkg);
                                tick = Class.forName(pkg + ".mc.SelfTest", true, c.getClassLoader()).getMethod("tick");
                                break;
                            }
                        }
                    } else {
                        tick.invoke(null);
                    }
                }
            } catch (Throwable t) {
                System.out.println("SELFTEST agent failed");
                t.printStackTrace(System.out);
            }
        }, "selftest");
        thread.setDaemon(true);
        thread.start();
    }
}
