package quarryopt;

import com.rwtema.extrautils2.dimensions.workhousedim.WorldProviderSpecialDim;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

public final class ChunkResetRadius {

    private static final int END_FILL_BOTTOM = 39;
    private static final int NETHER_ROOF = 255;

    private ChunkResetRadius() {
    }

    public static int forRelease(World world, ChunkPos centre) {
        if (!MixinStatus.chunkApplied() || WorldProviderSpecialDim.ALLOW_SPECIAL_DIMS) {
            return 2;
        }
        int radius = QuarryOptConfig.chunkResetRadius;
        if (radius >= 2 || world == null) {
            return 2;
        }

        // Nether or End generation may have been on before the last restart. The chunk checked here
        // is never mined and falls inside both cleanup sizes.

        Chunk chunk = world.getChunk(centre.x - 1, centre.z - 1);
        if (chunk == null || chunk.isEmpty() || isNetherOrEndJob(chunk)) {
            return 2;
        }
        return radius;
    }

    // Looks at blocks inside the bedrock border because the border itself can vanish on reload.

    private static boolean isNetherOrEndJob(Chunk chunk) {
        if (chunk.getBlockState(0, NETHER_ROOF, 0).getBlock() == Blocks.BEDROCK) {
            return true;
        }
        
        // Sampling a whole diagonal still works if world generation replaced a few blocks.

        for (int i = 0; i < 16; i++) {
            if (chunk.getBlockState(i, END_FILL_BOTTOM, i).getBlock() == Blocks.END_STONE) {
                return true;
            }
        }
        return false;
    }

}
