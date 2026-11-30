package hovertotem.mixin;

import hovertotem.HoverTotemMod;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds vanilla-style "TotemSnap: ON/OFF" and "Refill Slot" buttons above the survival inventory. */
@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin extends Screen {
    protected HandledScreenMixin(Text title) { super(title); }

    @Inject(method = "@@INIT@@", at = @At("TAIL"), require = 0)   // Screen.init()
    private void hovertotem$addButtons(CallbackInfo ci) {
        if (!((Object) this instanceof InventoryScreen)) return;
        HoverTotemMod.ensureLoaded();
        int w = 100, h = 20;
        int x = this.width / 2 + 88 - w;
        int y = Math.max(2, this.height / 2 - 83 - h - 4);
        ButtonWidget[] ref = new ButtonWidget[1];
        ref[0] = ButtonWidget.builder(label(), b -> {
            HoverTotemMod.toggle();
            ref[0].setMessage(label());
        }).dimensions(x, y, w, h).build();
        this.addDrawableChild(ref[0]);

        int w2 = 96;
        ButtonWidget[] ref2 = new ButtonWidget[1];
        ref2[0] = ButtonWidget.builder(slotLabel(), b -> {
            HoverTotemMod.cycleSlot();
            ref2[0].setMessage(slotLabel());
        }).dimensions(x - 4 - w2, y, w2, h).build();
        this.addDrawableChild(ref2[0]);
    }

    private static Text label() {
        return Text.literal("TotemSnap: " + (HoverTotemMod.enabled ? "ON" : "OFF"));
    }

    private static Text slotLabel() {
        return Text.literal("Refill Slot: " + (HoverTotemMod.hotbarSlot == 0 ? "OFF" : String.valueOf(HoverTotemMod.hotbarSlot)));
    }
}
