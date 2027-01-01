package quarryopt.mixin;

import com.rwtema.extrautils2.eventhandlers.ItemCaptureHandler;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.LinkedList;

@Mixin(value = ItemCaptureHandler.class, remap = false)
public interface ItemCaptureHandlerAccessor {

    @Accessor(value = "capturing", remap = false)
    static ThreadLocal<LinkedList<ItemStack>> quarryopt$getCapturing() {
        throw new AssertionError("The Extra Utilities 2 item capture accessor was not applied");
    }

}
