package com.jacob.betteroffhand.client.mixin;

import com.jacob.betteroffhand.client.OffhandController;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@ModifyVariable(
		method = "swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z",
		at = @At("HEAD"),
		argsOnly = true
	)
	private InteractionHand betteroffhand$redirectOffhandSwing(InteractionHand hand) {
		return OffhandController.redirectSwingHand(hand);
	}
}
