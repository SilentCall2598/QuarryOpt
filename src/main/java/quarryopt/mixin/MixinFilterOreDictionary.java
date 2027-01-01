package quarryopt.mixin;

import com.rwtema.extrautils2.items.ItemFilterItems;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import quarryopt.QuarryOptConfig;

@Mixin(value = ItemFilterItems.class, remap = false)
public abstract class MixinFilterOreDictionary {

    // XU2 checks the filter item twice. With the fix on, the second lookup uses the incoming item.
    
    @Redirect(
            method = "matches(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/oredict/OreDictionary;getOreIDs(Lnet/minecraft/item/ItemStack;)[I", ordinal = 1),
            remap = false, require = 1, allow = 1)
    private int[] quarryopt$targetOreIDs(ItemStack ghostStack, ItemStack filterStack, ItemStack target) {
        if (QuarryOptConfig.fixOreDictionaryFilter) {
            return OreDictionary.getOreIDs(target);
        }
        return OreDictionary.getOreIDs(ghostStack);
    }

}
