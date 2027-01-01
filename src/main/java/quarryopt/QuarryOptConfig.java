package quarryopt;

import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import java.io.File;

public final class QuarryOptConfig {

    private static final String LEGACY_DROP_CAPTURE = "dropCapture";

    // Singleplayer reads these from both the client and server threads.
    // Changes are applied under the class lock.

    public static volatile boolean filterCache = true;
    public static volatile boolean filterFullCache = true;

    // A fresh key name stops an old dropCapture setting from enabling this by accident.

    public static volatile boolean directDropCapture = true;
    public static volatile int chunkResetRadius = 1;
    public static volatile boolean fixOreDictionaryFilter = true;

    private static Configuration config;

    // The latest save, which may be newer than what the server is using.

    private static Settings saved;
    private static Settings applied;

    private QuarryOptConfig() {
    }

    private static final class Settings {
        final boolean filterCache;
        final boolean filterFullCache;
        final int chunkResetRadius;
        final boolean fixOreDictionaryFilter;
        final boolean directDropCapture;

        Settings(boolean filterCache, boolean filterFullCache, int chunkResetRadius, boolean fixOreDictionaryFilter,
                boolean directDropCapture) {
            this.filterCache = filterCache;
            this.filterFullCache = filterFullCache;
            this.chunkResetRadius = chunkResetRadius;
            this.fixOreDictionaryFilter = fixOreDictionaryFilter;
            this.directDropCapture = directDropCapture;
        }
    }

    static void load(File file) {
        Configuration loaded = new Configuration(file);
        try {
            loaded.load();
            Settings settings = read(loaded);
            synchronized (QuarryOptConfig.class) {
                saved = settings;
                apply(settings);
            }
            config = loaded;
            describeLegacyDropCapture(loaded);
        } catch (Exception e) {
            QuarryOpt.LOGGER.error("Couldn't read the config. Using defaults.", e);
        } finally {
            if (loaded.hasChanged()) {
                loaded.save();
            }
        }
    }

    private static void describeLegacyDropCapture(Configuration loaded) {
        ConfigCategory general = loaded.getCategory(Configuration.CATEGORY_GENERAL);
        if (!general.containsKey(LEGACY_DROP_CAPTURE)) {
            return;
        }
        Property legacy = general.get(LEGACY_DROP_CAPTURE);
        legacy.setComment("This setting is retired. Use directDropCapture instead.");
        if (legacy.getBoolean() && !directDropCapture) {
            QuarryOpt.LOGGER.info("The old dropCapture setting is ignored. Set directDropCapture=true to opt in.");
        }
    }

    // Gives back null when loading the config failed.

    public static Configuration configuration() {
        return config;
    }

    // Writes the file right away and returns the apply step, ready to run between ticks.

    public static Runnable saveForApply() {
        synchronized (QuarryOptConfig.class) {
            saved = read(config);
            config.save();
        }
        return QuarryOptConfig::applySaved;
    }

    // Reading the newest save here means an older queued task can't undo a later change.

    public static void applySaved() {
        synchronized (QuarryOptConfig.class) {
            Settings settings = saved;
            if (settings == null || settings == applied) {
                return;
            }
            apply(settings);
        }
        QuarryOpt.LOGGER.info("Settings applied (filterCache={}, filterFullCache={}, chunkResetRadius={}, "
                        + "fixOreDictionaryFilter={}, directDropCapture={})",
                filterCache, filterFullCache, chunkResetRadius, fixOreDictionaryFilter, directDropCapture);
        QuarryOpt.logDropCaptureState();
    }

    private static void apply(Settings settings) {
        if (settings.filterCache != filterCache || settings.filterFullCache != filterFullCache) {

            // Cached entries could be stale if filters changed while caching was off.

            FilterCache.clear();
        }
        filterCache = settings.filterCache;
        filterFullCache = settings.filterFullCache;
        chunkResetRadius = settings.chunkResetRadius;
        fixOreDictionaryFilter = settings.fixOreDictionaryFilter;
        directDropCapture = settings.directDropCapture;
        applied = settings;
    }

    private static Settings read(Configuration c) {
        final boolean newFilterCache = c.getBoolean(
                "filterCache", Configuration.CATEGORY_GENERAL, true,
                "Reuse filter contents instead of reading them from NBT on every check.",
                "quarryopt.config.filterCache");
        final boolean newFilterFullCache = c.getBoolean(
                "filterFullCache", Configuration.CATEGORY_GENERAL, true,
                "Cache all 16 slots and flags together. Turn off for per-slot caching. Requires filterCache.",
                "quarryopt.config.filterFullCache");
        final int newChunkResetRadius = c.getInt(
                "chunkResetRadius", Configuration.CATEGORY_GENERAL, 1, 1, 2,
                "Use 1 for 3x3 cleanup or 2 for 5x5. Enabling Nether and End generation forces 5x5. "
                        + "Nether and End jobs keep 5x5 even if you turn it off later.",
                "quarryopt.config.chunkResetRadius");
        final boolean newFixOreDictionaryFilter = c.getBoolean(
                "fixOreDictionaryFilter", Configuration.CATEGORY_GENERAL, true,
                "Fix Match OreDic so it checks the incoming item. Review your filters first. "
                        + "Quantum Quarries destroy rejected drops.",
                "quarryopt.config.fixOreDictionaryFilter");
        final boolean newDirectDropCapture = c.getBoolean(
                "directDropCapture", Configuration.CATEGORY_GENERAL, true,
                "Send drops straight to the Quantum Quarry. Captured drops skip item spawn events. "
                        + "Leave this off if another mod changes or cancels drops when they spawn.",
                "quarryopt.config.directDropCapture");
        return new Settings(newFilterCache, newFilterFullCache, newChunkResetRadius, newFixOreDictionaryFilter,
                newDirectDropCapture);
    }

}
