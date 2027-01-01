package quarryopt;

import com.rwtema.extrautils2.dimensions.workhousedim.WorldProviderSpecialDim;
import com.rwtema.extrautils2.eventhandlers.ItemCaptureHandler;
import com.rwtema.extrautils2.eventhandlers.XPCaptureHandler;
import com.rwtema.extrautils2.quarry.TileQuarry;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import quarryopt.mixin.ItemCaptureHandlerAccessor;
import quarryopt.mixin.XPCaptureHandlerAccessor;
import java.util.LinkedList;

// Limits drop capture to the moments when the Quantum Quarry is breaking a block. 

public final class QuarryHarvest {

    private QuarryHarvest() {
    }

    public static boolean areHooksVerified() {

        // Naming each class loads it without initializing it which lets Mixin apply its hook.

        TileQuarry.class.getName();
        ItemCaptureHandler.class.getName();
        XPCaptureHandler.class.getName();
        return MixinStatus.isDropCaptureVerified();
    }

    public static void startXpCapture() {
        if (!isDirectCaptureActive()) {
            XPCaptureHandler.startCapturing();
            return;
        }
        try {
            XPCaptureHandler.startCapturing();
        } catch (RuntimeException e) {

            // Only the item capture gets closed since the XP capture may belong to someone else.

            LinkedList<ItemStack> discarded = ItemCaptureHandler.stopCapturing();
            QuarryOpt.LOGGER.error("Quantum Quarry couldn't start XP capture. Another capture may still be active. "
                    + "Item capture closed and discarded {} stack(s). Check earlier XU2 errors.", discarded.size());
            throw e;
        }
    }

    public static boolean harvestBlock(PlayerInteractionManager manager, BlockPos pos) {
        if (!isDirectCaptureActive() || !isQuarryWorld(manager.world)
                || !QuarryDropCapture.openWindow((WorldServer) manager.world,
                        ItemCaptureHandlerAccessor.quarryopt$getCapturing())) {
            return manager.tryHarvestBlock(pos);
        }
        try {
            return manager.tryHarvestBlock(pos);
        } catch (Throwable t) {
            logFailedHarvest(pos);
            throw t;
        } finally {
            QuarryDropCapture.closeWindow();
        }
    }

    private static boolean isDirectCaptureActive() {
        return QuarryOptConfig.directDropCapture && MixinStatus.isDropCaptureVerified();
    }

    // The quarry's fake player can be left over from an unloaded dimension.

    private static boolean isQuarryWorld(World world) {
        if (world == null || world != WorldProviderSpecialDim.getWorld()) {
            return false;
        }
        MinecraftServer server = world.getMinecraftServer();
        return server != null && server.isCallingFromMinecraftThread();
    }

    private static void logFailedHarvest(BlockPos pos) {
        LinkedList<ItemStack> items = ItemCaptureHandlerAccessor.quarryopt$getCapturing().get();
        Integer xp = XPCaptureHandlerAccessor.quarryopt$getCapturing().get();
        QuarryOpt.LOGGER.error("Quantum Quarry failed to mine ({}, {}, {}). XU2 discarded {} stack(s) and {} XP.",
                pos.getX(), pos.getY(), pos.getZ(), items == null ? 0 : items.size(), xp == null ? 0 : xp);
    }

}
