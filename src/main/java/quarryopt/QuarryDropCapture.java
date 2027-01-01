package quarryopt;

import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import java.util.LinkedList;
import javax.annotation.Nullable;


// Adds drops to the list XU2 opened for this harvest, while Forge keeps handling its own.
// Every block drop passes through here, which is why the hook avoids XU2 classes.

public final class QuarryDropCapture {

    @Nullable
    private static Thread windowThread;
    @Nullable
    private static World windowWorld;
    @Nullable
    private static ThreadLocal<LinkedList<ItemStack>> itemCapture;
    @Nullable
    private static LinkedList<ItemStack> windowItems;
    private static long capturedDropCount;

    private QuarryDropCapture() {
    }

    // Pair this with {@link #closeWindow} only when it returns true.

    static boolean openWindow(WorldServer world, ThreadLocal<LinkedList<ItemStack>> capture) {
        LinkedList<ItemStack> items = capture.get();
        if (items == null || windowThread != null) {
            return false;
        }
        windowWorld = world;
        itemCapture = capture;
        windowItems = items;
        windowThread = Thread.currentThread();
        return true;
    }

    static void closeWindow() {
        windowThread = null;
        windowWorld = null;
        itemCapture = null;
        windowItems = null;
    }

    // A true result means the drop is already stored and spawning it too would duplicate it.

    public static boolean tryCaptureDrop(World world, BlockPos pos, ItemStack stack) {
        if (windowThread != Thread.currentThread()) {
            return false;
        }
        LinkedList<ItemStack> items = windowItems;
        if (!isWindowOpenFor(world, items)) {
            return false;
        }

        // A spawn would fail in an unloaded chunk anyway, this check doesn't load it.

        if (!((WorldServer) world).getChunkProvider().chunkExists(pos.getX() >> 4, pos.getZ() >> 4)) {
            return false;
        }
        if (stack.getItem().hasCustomEntity(stack)) {
            return false;
        }

        // hasCustomEntity runs modded code that could swap the list, thus the second check.

        if (!isWindowOpenFor(world, items)) {
            return false;
        }
        items.add(stack);
        capturedDropCount++;
        return true;
    }

    private static boolean isWindowOpenFor(World world, @Nullable LinkedList<ItemStack> items) {
        return windowThread == Thread.currentThread() && world == windowWorld && items != null && items == windowItems
                && itemCapture.get() == items;
    }

    public static long getCapturedDropCount() {
        return capturedDropCount;
    }

    // Clears any window left open by a server that stopped mid-harvest.
    
    static void resetSession() {
        closeWindow();
        capturedDropCount = 0;
    }

}
