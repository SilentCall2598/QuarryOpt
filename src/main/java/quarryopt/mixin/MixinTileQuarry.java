package quarryopt.mixin;

import com.rwtema.extrautils2.quarry.TileQuarry;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import quarryopt.QuarryHarvest;

// The update method becomes func_73660_a in the release JAR, hence both names.
// A missing hook keeps direct capture off.

@Mixin(value = TileQuarry.class, remap = false)
public abstract class MixinTileQuarry {

    @Redirect(method = {"func_73660_a", "update"}, at = @At(value = "INVOKE", target = "Lcom/rwtema/extrautils2/"
            + "eventhandlers/XPCaptureHandler;startCapturing()V"), remap = false, require = 0)
    private void quarryopt$startXpCapture() {
        QuarryHarvest.startXpCapture();
    }

    @Redirect(method = {"func_73660_a", "update"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/"
            + "management/PlayerInteractionManager;tryHarvestBlock(Lnet/minecraft/util/math/BlockPos;)Z",
            remap = true), remap = false, require = 0)
    private boolean quarryopt$harvestBlock(PlayerInteractionManager manager, BlockPos pos) {
        return QuarryHarvest.harvestBlock(manager, pos);
    }

}
