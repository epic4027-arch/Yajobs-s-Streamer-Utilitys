package com.yajobs.tools.mixin;

import com.yajobs.tools.Knives;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    // require = 0: oyun sürümü uymazsa oyun çökmez, sadece bıçak görünmez
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void yajobs$knife(LivingEntity entity, ItemStack stack, ItemDisplayContext mode, MatrixStack matrices,
                              OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (Knives.render((HeldItemRenderer) (Object) this, entity, stack, mode, matrices, queue, light)) ci.cancel();
    }
}
