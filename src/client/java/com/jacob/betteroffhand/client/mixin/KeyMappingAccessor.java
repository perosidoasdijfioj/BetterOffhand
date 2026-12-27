package com.jacob.betteroffhand.client.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
	@Accessor("isDown")
	void betteroffhand$setDownField(boolean down);

	@Accessor("clickCount")
	int betteroffhand$getClickCount();

	@Accessor("clickCount")
	void betteroffhand$setClickCount(int clickCount);
}
