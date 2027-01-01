package quarryopt.mixin;

import com.rwtema.extrautils2.dimensions.workhousedim.WorldProviderSpecialDim;
import net.minecraft.util.math.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import quarryopt.ChunkResetRadius;

@Mixin(value = WorldProviderSpecialDim.class, remap = false)
public abstract class MixinChunkResetRadius {

    private static int quarryopt$releaseRadius = 2;

    // Under XU2's lock choosing the radius once keeps all four bounds in agreement.
    
    @Inject(method = "releaseChunk", at = @At(value = "INVOKE", target = "Lcom/rwtema/extrautils2/dimensions/"
            + "workhousedim/WorldProviderSpecialDim;adjustChunkRef(Lnet/minecraft/util/math/ChunkPos;)"
            + "Lnet/minecraft/util/math/ChunkPos;", shift = At.Shift.AFTER), remap = false, require = 1, allow = 1)
    private static void quarryopt$chooseRadius(ChunkPos pos, CallbackInfo ci) {
        quarryopt$releaseRadius = ChunkResetRadius.forRelease(WorldProviderSpecialDim.getWorld(),
                WorldProviderSpecialDim.adjustChunkRef(pos));
    }

    @ModifyConstant(method = "releaseChunk", constant = @Constant(intValue = -2), remap = false,
            require = 2, allow = 2)
    private static int quarryopt$resetLowerBound(int original) {
        return -quarryopt$releaseRadius;
    }

    @ModifyConstant(method = "releaseChunk", constant = @Constant(intValue = 2), remap = false,
            require = 2, allow = 2)
    private static int quarryopt$resetUpperBound(int original) {
        return quarryopt$releaseRadius;
    }

}
