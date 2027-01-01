package quarryopt.mixin.early;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarryopt.QuarryDropCapture;

@Mixin(Block.class)
public abstract class MixinBlock {

    // Injecting just before the EntityItem is created lets Forge claim its drops first and keeps
    // all three position rolls. If this hook moves or goes missing direct capture stays off.
    
    @Inject(method = "spawnAsEntity", at = @At(value = "NEW", target = "net/minecraft/entity/item/EntityItem"),
            cancellable = true, require = 0)
    private static void quarryopt$tryCaptureDrop(World worldIn, BlockPos pos, ItemStack stack, CallbackInfo ci) {
        if (QuarryDropCapture.tryCaptureDrop(worldIn, pos, stack)) {
            ci.cancel();
        }
    }

}
