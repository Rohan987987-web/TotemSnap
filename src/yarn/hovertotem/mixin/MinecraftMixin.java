package hovertotem.mixin;

import hovertotem.HoverTotemMod;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftMixin {
    @Inject(method = "@@TICK@@", at = @At("TAIL"))   // MinecraftClient.tick()
    private void hovertotem$onTick(CallbackInfo ci) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        Object screen = mc.currentScreen;
        if (HoverTotemMod.isContainer(screen))
            HoverTotemMod.tick(mc, ((ContainerScreenAccessor) screen).hovertotem$getHoveredSlot());
    }
}
