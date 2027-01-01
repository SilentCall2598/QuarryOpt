package quarryopt;

import com.rwtema.extrautils2.dimensions.workhousedim.WorldProviderSpecialDim;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(
        modid = Tags.MOD_ID,
        name = Tags.MOD_NAME,
        version = Tags.VERSION,
        dependencies = "required-after:extrautils2;required-after:mixinbooter",
        acceptableRemoteVersions = "*",
        guiFactory = "quarryopt.client.ConfigGuiFactory"
)
public class QuarryOpt {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        QuarryOptConfig.load(event.getSuggestedConfigurationFile());
        LOGGER.info("{} v{} loaded (filterCache={}, filterFullCache={}, directDropCapture={}, chunkResetRadius={}, "
                        + "fixOreDictionaryFilter={})",
                Tags.MOD_NAME, Tags.VERSION,
                QuarryOptConfig.filterCache, QuarryOptConfig.filterFullCache,
                QuarryOptConfig.directDropCapture, QuarryOptConfig.chunkResetRadius,
                QuarryOptConfig.fixOreDictionaryFilter);

        if (WorldProviderSpecialDim.ALLOW_SPECIAL_DIMS) {
            LOGGER.info("XU2 Nether and End generation is on. Chunk cleanup stays at 5x5.");
        }
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        LOGGER.info("Server mixins (filter={}, chunk={}). Some classes may still be loading.",
                MixinStatus.filterApplied(), MixinStatus.chunkApplied());
        logDropCaptureState();
    }

    // A queued settings change might not run before shutdown, so it applies the latest save here.
    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        long captured = QuarryDropCapture.getCapturedDropCount();
        if (captured > 0) {
            LOGGER.info("Direct drop capture handled {} Quantum Quarry drops in this session", captured);
        }
        QuarryDropCapture.resetSession();
        QuarryOptConfig.applySaved();
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        QuarryDropCapture.resetSession();
        QuarryOptConfig.applySaved();
    }

    static void logDropCaptureState() {
        if (!QuarryOptConfig.directDropCapture) {
            LOGGER.info("Direct drop capture is off");
        } else if (QuarryHarvest.areHooksVerified()) {
            LOGGER.info("Direct drop capture is on and in effect for Quantum Quarries");
        } else {
            LOGGER.warn("Direct drop capture is enabled but inactive. I couldn't verify {}. "
                    + "Check the log for coremod conflicts.",
                    MixinStatus.getMissingDropCaptureHooks());
        }
    }

}
