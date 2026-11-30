package hovertotem.mixin;

import hovertotem.HoverTotemMod;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds vanilla-style "TotemSnap: ON/OFF" and "Refill Slot" buttons above the survival inventory. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends Screen {
    protected InventoryScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void hovertotem$addButton(CallbackInfo ci) {
        HoverTotemMod.ensureLoaded();
        int w = 100, h = 20;
        int x = this.width / 2 + 88 - w;               // right edge lines up with the inventory panel
        int y = Math.max(2, this.height / 2 - 83 - h - 4); // just above the panel
        Button[] ref = new Button[1];
        ref[0] = new Button.Builder(label(), b -> {
            HoverTotemMod.toggle();
            ref[0].setMessage(label());
        }).pos(x, y).size(w, h).build();
        this.addRenderableWidget(ref[0]);

        // second button, to the left of the first: refill slot (1-9, OFF)
        int w2 = 96;
        Button[] ref2 = new Button[1];
        ref2[0] = new Button.Builder(slotLabel(), b -> {
            HoverTotemMod.cycleSlot();
            ref2[0].setMessage(slotLabel());
        }).pos(x - 4 - w2, y).size(w2, h).build();
        this.addRenderableWidget(ref2[0]);
    }

    private static Component slotLabel() {
        return Component.literal("Refill Slot: " + (HoverTotemMod.hotbarSlot == 0 ? "OFF" : String.valueOf(HoverTotemMod.hotbarSlot)));
    }

    private static Component label() {
        return Component.literal("TotemSnap: " + (HoverTotemMod.enabled ? "ON" : "OFF"));
    }
}
