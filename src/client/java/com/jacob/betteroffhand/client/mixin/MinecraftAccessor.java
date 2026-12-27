package com.jacob.betteroffhand.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	@Accessor("rightClickDelay")
	void betteroffhand$setRightClickDelay(int delay);

	@Invoker("pick")
	void betteroffhand$pick(float partialTicks);
}
