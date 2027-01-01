package quarryopt.client;

import com.rwtema.extrautils2.dimensions.workhousedim.WorldProviderSpecialDim;
import com.rwtema.extrautils2.items.ItemFilterItems;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.client.config.ConfigGuiType;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.client.config.IConfigElement;
import net.minecraftforge.fml.client.config.GuiConfigEntries.IConfigEntry;
import quarryopt.MixinStatus;
import quarryopt.QuarryHarvest;

// Built on ButtonEntry because Forge made the BooleanEntry constructor private

public final class OptionEntry extends GuiConfigEntries.ButtonEntry {

    private final boolean bool;
    private final Object beforeValue;
    private Object currentValue;

    public OptionEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
        bool = configElement.getType() == ConfigGuiType.BOOLEAN;
        beforeValue = parse(configElement.get());
        currentValue = beforeValue;
        String gate = gate(bool ? Boolean.TRUE : (Object) 1, false);
        if (gate != null) {
            toolTip.add(TextFormatting.GOLD + I18n.format(gate));
        }
        btnValue.enabled = enabled();
        updateValueButtonText();
    }

    private Object parse(Object raw) {
        String text = String.valueOf(raw).trim();
        if (bool) {
            return Boolean.valueOf(text);
        }
        try {
            return Integer.valueOf(text);
        } catch (NumberFormatException e) {
            return Integer.valueOf(configElement.getDefault().toString());
        }
    }

    // Unsaved edits count too, letting the menu preview what pressing Done will do.

    private String gate(Object value, boolean withSiblings) {
        String name = configElement.getName();

        // There's no way to know which hooks a remote server has loaded.

        if ("directDropCapture".equals(name) && Boolean.TRUE.equals(value) && !ConfigGui.remote()
                && !QuarryHarvest.areHooksVerified()) {
            return "quarryopt.config.gate.directDropCaptureHooks";
        }
        // The per-slot cache may still work when hooks ran but never reported in.
        if ("filterCache".equals(name) && Boolean.TRUE.equals(value) && !filterHooksConfirmed()) {
            return "quarryopt.config.gate.filterHooks";
        }
        if ("filterFullCache".equals(name) && Boolean.TRUE.equals(value)) {
            if (withSiblings && !siblingOn("filterCache")) {
                return "quarryopt.config.gate.needsFilterCache";
            }
            if (!filterHooksConfirmed()) {
                return "quarryopt.config.gate.fullCacheHooks";
            }
        }
        if ("chunkResetRadius".equals(name) && Integer.valueOf(1).equals(value) && !ConfigGui.remote()) {
            if (!MixinStatus.chunkApplied()) {
                return "quarryopt.config.gate.chunkHook";
            }
            if (WorldProviderSpecialDim.ALLOW_SPECIAL_DIMS) {
                return "quarryopt.config.gate.netherEnd";
            }
        }
        return null;
    }

    // Touching the filter class first gives Mixin a chance to report on it.

    private static boolean filterHooksConfirmed() {
        ItemFilterItems.class.getName();
        return MixinStatus.filterApplied();
    }

    private boolean siblingOn(String name) {
        for (IConfigEntry entry : owningEntryList.listEntries) {
            if (entry instanceof OptionEntry && name.equals(entry.getName())) {
                return Boolean.TRUE.equals(entry.getCurrentValue());
            }
        }
        return true;
    }

    private String label(Object value) {
        if (bool) {
            return I18n.format(Boolean.TRUE.equals(value) ? "quarryopt.config.on" : "quarryopt.config.off");
        }
        int radius = (Integer) value;
        int side = 2 * radius + 1;
        return side + "x" + side;
    }

    void preset(boolean optimized) {
        String name = configElement.getName();
        if ("filterCache".equals(name)) {
            set(optimized);
        } else if ("filterFullCache".equals(name) && optimized) {
            set(true);
        } else if ("chunkResetRadius".equals(name)) {
            set(optimized ? 1 : 2);
        } else if ("directDropCapture".equals(name) && !optimized) {

            // Presets only ever switch this off, as it skips item spawn events.

            this.set(false);
        }
    }

    private void set(Object value) {
        if (enabled()) {
            currentValue = value;
            updateValueButtonText();
        }
    }

    @Override
    public void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY,
            boolean isSelected, float partial) {

        // Refreshed every frame since the filter cache toggle affects the whole-filter button.
        
        updateValueButtonText();
        super.drawEntry(slotIndex, x, y, listWidth, slotHeight, mouseX, mouseY, isSelected, partial);
    }

    @Override
    public void updateValueButtonText() {
        String gate = gate(currentValue, true);
        if (gate == null) {
            btnValue.displayString = label(currentValue);
            btnValue.packedFGColour = !bool ? 0
                    : GuiUtils.getColorCode(Boolean.TRUE.equals(currentValue) ? '2' : '4', true);
        } else if ("quarryopt.config.gate.filterHooks".equals(gate)) {
            btnValue.displayString = I18n.format("quarryopt.config.notConfirmed", label(currentValue));
            btnValue.packedFGColour = GuiUtils.getColorCode('6', true);
        } else {
            Object effective = bool ? Boolean.FALSE : (Object) 2;
            btnValue.displayString = effective.equals(currentValue) ? label(currentValue)
                    : I18n.format("quarryopt.config.inEffect", label(currentValue), label(effective));
            btnValue.packedFGColour = GuiUtils.getColorCode('6', true);
        }
    }

    @Override
    public void valueButtonPressed(int slotIndex) {
        if (!enabled()) {
            return;
        }
        if (bool) {
            currentValue = !(Boolean) currentValue;
        } else {
            int min = Integer.parseInt(configElement.getMinValue().toString());
            int max = Integer.parseInt(configElement.getMaxValue().toString());
            int next = (Integer) currentValue + 1;
            currentValue = next > max || next < min ? min : next;
        }
    }

    @Override
    public boolean isDefault() {
        return currentValue.equals(parse(configElement.getDefault()));
    }

    @Override
    public void setToDefault() {
        set(parse(configElement.getDefault()));
    }

    @Override
    public boolean isChanged() {
        return !currentValue.equals(beforeValue);
    }

    @Override
    public void undoChanges() {
        set(beforeValue);
    }

    @Override
    public boolean saveConfigElement() {
        if (enabled() && isChanged()) {
            configElement.set(currentValue);
            return configElement.requiresMcRestart();
        }
        return false;
    }

    @Override
    public Object getCurrentValue() {
        return currentValue;
    }

    @Override
    public Object[] getCurrentValues() {
        return new Object[]{currentValue};
    }

}
