package quarryopt;

import java.util.EnumSet;
import java.util.Set;

public final class MixinStatus {

    private static final String PROP_PREFIX = "quarryopt.mixin.applied.";
    private static final Set<DropCaptureHook> MISSING_DROP_CAPTURE_HOOKS = EnumSet.allOf(DropCaptureHook.class);
    public static volatile boolean filterMixinApplied;
    public static volatile boolean chunkMixinApplied;
    private static volatile boolean filterConfirmed;
    private static volatile boolean chunkConfirmed;
    private static volatile boolean dropCaptureVerified;

    private MixinStatus() {
    }

    public static void markApplied(String key) {
        if ("filter".equals(key)) {
            filterMixinApplied = true;
            filterConfirmed = true;
        } else if ("chunk".equals(key)) {
            chunkMixinApplied = true;
            chunkConfirmed = true;
        }
        try {
            System.setProperty(PROP_PREFIX + key, "true");
        } catch (Throwable ignored) {

        }
    }

    public static boolean filterApplied() {
        if (filterConfirmed) {
            return true;
        }
        if (filterMixinApplied || propertyTrue("filter")) {
            filterConfirmed = true;
            return true;
        }
        return false;
    }

    public static boolean chunkApplied() {
        if (chunkConfirmed) {
            return true;
        }
        if (chunkMixinApplied || propertyTrue("chunk")) {
            chunkConfirmed = true;
            return true;
        }
        return false;
    }

    static synchronized void markDropCaptureHookVerified(DropCaptureHook hook) {
        MISSING_DROP_CAPTURE_HOOKS.remove(hook);
        dropCaptureVerified = MISSING_DROP_CAPTURE_HOOKS.isEmpty();
    }

    public static boolean isDropCaptureVerified() {
        return dropCaptureVerified;
    }

    /** A hook listed here might just be waiting for its target class to load. */
    
    static synchronized Set<DropCaptureHook> getMissingDropCaptureHooks() {
        return EnumSet.copyOf(MISSING_DROP_CAPTURE_HOOKS);
    }

    private static boolean propertyTrue(String key) {
        try {
            return "true".equals(System.getProperty(PROP_PREFIX + key));
        } catch (Throwable ignored) {
            return false;
        }
    }

}
