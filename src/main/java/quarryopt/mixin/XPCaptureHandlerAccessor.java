package quarryopt.mixin;

import com.rwtema.extrautils2.eventhandlers.XPCaptureHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = XPCaptureHandler.class, remap = false)
public interface XPCaptureHandlerAccessor {

    @Accessor(value = "capturing", remap = false)
    static ThreadLocal<Integer> quarryopt$getCapturing() {
        throw new AssertionError("The Extra Utilities 2 XP capture accessor was not applied");
    }

}
