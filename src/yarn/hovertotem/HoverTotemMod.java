package hovertotem;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Hover a totem of undying in any inventory screen and it is moved to your offhand (then to a hotbar slot). */
public final class HoverTotemMod {
    public static boolean enabled = true;
    private static boolean loaded;
    private static int delayTicks = 0;   // ticks between swaps
    public static int hotbarSlot = 9;    // 1-9: where the second totem goes once the offhand is full, 0 = off
    private static int timer;

    private HoverTotemMod() {}

    public static void ensureLoaded() { if (!loaded) load(); }

    /** Refill slot: 1-9 = hotbar slot, 0 = off. Each call moves to the next value. */
    public static void cycleSlot() { ensureLoaded(); hotbarSlot = (hotbarSlot + 1) % 10; save(); }

    public static void toggle() { ensureLoaded(); enabled = !enabled; save(); }

    private static void save() {
        try {
            Path f = Path.of("config", "hovertotem.properties");
            Files.createDirectories(f.getParent());
            Files.writeString(f, "# enabled = true/false (also the button in the inventory)\n# delay = ticks between swaps\n# hotbarSlot = 1-9 slot for the next totem after the offhand is full, 0 = disabled\nenabled=" + enabled + "\ndelay=" + delayTicks + "\nhotbarSlot=" + hotbarSlot + "\n");
        } catch (Exception ignored) {}
    }

    private static void load() {
        loaded = true;
        try {
            Path f = Path.of("config", "hovertotem.properties");
            if (!Files.exists(f)) {
                save();
                return;
            }
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(f)) { p.load(r); }
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true").trim());
            delayTicks = Math.max(0, Integer.parseInt(p.getProperty("delay", "0").trim()));
            hotbarSlot = Math.max(0, Math.min(9, Integer.parseInt(p.getProperty("hotbarSlot", "9").trim())));
        } catch (Exception ignored) {}
    }

    private static boolean isTotem(ItemStack s) {
        return s != null && s.getItem() != null && "item.minecraft.totem_of_undying".equals(s.getItem().getTranslationKey());
    }

    public static void tick(MinecraftClient mc, Slot hovered) {
        if (!loaded) load();
        if (!enabled) return;
        if (timer > 0) { timer--; return; }
        if (mc.player == null || mc.interactionManager == null || hovered == null || !hovered.hasStack()) return;
        if (!isTotem(hovered.getStack())) return;

        int button;
        if (!isTotem(mc.player.getOffHandStack())) {
            button = 40;                                  // offhand
        } else if (hotbarSlot > 0) {
            int target = hotbarSlot - 1;
            if (hovered.id - 36 == target) return;        // already there (player inventory hotbar)
            button = target;
        } else {
            return;
        }
        mc.interactionManager.clickSlot(mc.player.currentScreenHandler.syncId, hovered.id, button, SlotActionType.SWAP, mc.player);
        timer = delayTicks;
    }

    public static boolean isContainer(Object screen) { return screen instanceof HandledScreen<?>; }
}
