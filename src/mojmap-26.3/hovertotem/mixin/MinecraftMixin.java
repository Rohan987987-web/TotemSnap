package hovertotem.mixin;

import hovertotem.HoverTotemMod;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void hovertotem$onTick(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        Object screen = mc.gui.screen();
        if (HoverTotemMod.isContainer(screen))
            HoverTotemMod.tick(mc, ((ContainerScreenAccessor) screen).hovertotem$getHoveredSlot());
    }
}
