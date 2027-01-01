package quarryopt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fml.client.config.GuiButtonExt;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.HoverChecker;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.client.config.GuiConfigEntries.IConfigEntry;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import quarryopt.QuarryOptConfig;
import quarryopt.Tags;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class ConfigGui extends GuiConfig {

    private static final String[] OPTIONS = {
            "filterCache", "filterFullCache", "chunkResetRadius", "fixOreDictionaryFilter",
            "directDropCapture"};
    private static final int BASELINE = 3000;
    private static final int OPTIMIZED = 3001;

    private HoverChecker baselineHover;
    private HoverChecker optimizedHover;

    public ConfigGui(GuiScreen parentScreen) {
        super(parentScreen, elements(), Tags.MOD_ID, false, false, Tags.MOD_NAME, scope());
    }

    private static List<IConfigElement> elements() {
        ConfigCategory general = QuarryOptConfig.configuration().getCategory(Configuration.CATEGORY_GENERAL);
        List<IConfigElement> elements = new ArrayList<IConfigElement>();
        for (String name : OPTIONS) {
            Property property = general.get(name);
            property.setConfigEntryClass(OptionEntry.class);
            elements.add(new ConfigElement(property));
        }
        return elements;
    }

    static boolean remote() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.world != null && !mc.isIntegratedServerRunning();
    }

    private static String scope() {
        if (remote()) {
            return TextFormatting.YELLOW + I18n.format("quarryopt.config.scope.remote");
        }
        if (Minecraft.getMinecraft().world != null) {
            return I18n.format("quarryopt.config.scope.world");
        }
        return I18n.format("quarryopt.config.scope.menu");
    }

    @Override
    public void initGui() {
        super.initGui();
        int y = entryList.top + 2;
        entryList.top += 24;
        GuiButton baseline = new GuiButtonExt(BASELINE, width / 2 - 155, y, 150, 20,
                I18n.format("quarryopt.config.preset.baseline"));
        GuiButton optimized = new GuiButtonExt(OPTIMIZED, width / 2 + 5, y, 150, 20,
                I18n.format("quarryopt.config.preset.optimized"));
        buttonList.add(baseline);
        buttonList.add(optimized);
        baselineHover = new HoverChecker(baseline, 800);
        optimizedHover = new HoverChecker(optimized, 800);
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == BASELINE || button.id == OPTIMIZED) {
            for (IConfigEntry entry : entryList.listEntries) {
                if (entry instanceof OptionEntry) {
                    ((OptionEntry) entry).preset(button.id == OPTIMIZED);
                }
            }
            return;
        }
        super.actionPerformed(button);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (baselineHover.checkHover(mouseX, mouseY)) {
            drawToolTip(lines("quarryopt.config.preset.baseline.tooltip"), mouseX, mouseY);
        } else if (optimizedHover.checkHover(mouseX, mouseY)) {
            drawToolTip(lines("quarryopt.config.preset.optimized.tooltip"), mouseX, mouseY);
        }
    }

    private static List<String> lines(String key) {
        return Arrays.asList(I18n.format(key).split("\\\\n"));
    }

    // The Done button saves on the client thread, queuing the change protects an active harvest
    
    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (!Tags.MOD_ID.equals(event.getModID())) {
            return;
        }
        Runnable apply = QuarryOptConfig.saveForApply();
        Minecraft mc = Minecraft.getMinecraft();
        IntegratedServer server = mc.getIntegratedServer();
        if (server != null && mc.isIntegratedServerRunning()) {
            server.addScheduledTask(apply);
        } else {
            apply.run();
        }
    }

}
