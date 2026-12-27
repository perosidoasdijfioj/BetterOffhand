package com.jacob.betteroffhand.client.mixin;

import com.jacob.betteroffhand.client.OffhandController;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void betteroffhand$handleKeybindsStart(CallbackInfo ci) {
		OffhandController.onHandleKeybindsStart((Minecraft)(Object)this);
	}

	@Inject(method = "handleKeybinds", at = @At("RETURN"))
	private void betteroffhand$handleKeybindsEnd(CallbackInfo ci) {
		OffhandController.onHandleKeybindsEnd((Minecraft)(Object)this);
	}

	@Inject(method = "startUseItem", at = @At("HEAD"))
	private void betteroffhand$startUseItemStart(CallbackInfo ci) {
		OffhandController.onStartUseItemStart((Minecraft)(Object)this);
	}

	@Inject(method = "startUseItem", at = @At("RETURN"))
	private void betteroffhand$startUseItemEnd(CallbackInfo ci) {
		OffhandController.onStartUseItemEnd();
	}

	@WrapOperation(
		method = "handleKeybinds",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;startAttack()Z")
	)
	private boolean betteroffhand$wrapStartAttack(Minecraft instance, Operation<Boolean> original) {
		InteractionHand hand = OffhandController.beginAttackAction();
		((MinecraftAccessor) instance).betteroffhand$pick(1.0F);
		if (hand != InteractionHand.OFF_HAND) {
			return original.call(instance);
		}

		return OffhandController.withOffhandInMainHand(instance, () -> original.call(instance));
	}

	@WrapOperation(
		method = "handleKeybinds",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;continueAttack(Z)V")
	)
	private void betteroffhand$wrapContinueAttack(Minecraft instance, boolean down, Operation<Void> original) {
		if (!down || !OffhandController.isLeftHotkeyActive()) {
			original.call(instance, down);
			return;
		}

		OffhandController.runWithOffhandInMainHand(instance, () -> original.call(instance, down));
	}

	@WrapOperation(
		method = "startUseItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/InteractionHand;values()[Lnet/minecraft/world/InteractionHand;")
	)
	private InteractionHand[] betteroffhand$wrapUseHands(Operation<InteractionHand[]> original) {
		return OffhandController.useHands(original.call());
	}
}
