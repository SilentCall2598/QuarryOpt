package quarryopt;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import zone.rong.mixinbooter.IEarlyMixinLoader;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

// Block loads before the late mixins, so its mixin has to be registered here.
// Referencing game classes in this file could load them too soon.

@IFMLLoadingPlugin.Name("QuarryOpt")
@IFMLLoadingPlugin.MCVersion("1.12.2")
public final class QuarryOptLoadingPlugin implements IFMLLoadingPlugin, IEarlyMixinLoader {

    private static final String EARLY_MIXIN_CONFIG = "mixins.quarryopt.early.json";

    @Override
    public List<String> getMixinConfigs() {
        return Collections.singletonList(EARLY_MIXIN_CONFIG);
    }

    @Nullable
    @Override
    public String[] getASMTransformerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getModContainerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Nullable
    @Override
    public String getAccessTransformerClass() {
        return null;
    }

}
