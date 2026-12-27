package com.jacob.betteroffhand.client;

import com.jacob.betteroffhand.client.mixin.KeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

public final class OffhandKeyMappings {
	public static KeyMapping use;
	public static KeyMapping attack;

	private OffhandKeyMappings() {
	}

	public static void init() {
		use = new KeyMapping("key.betteroffhand.use", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KeyMapping.Category.GAMEPLAY);
		attack = new KeyMapping("key.betteroffhand.attack", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), KeyMapping.Category.GAMEPLAY);
		applyConfig();
	}

	public static void applyConfig() {
		if (use == null || attack == null) {
			return;
		}

		use.setKey(BetterOffhandConfig.getUseKey());
		attack.setKey(BetterOffhandConfig.getAttackKey());
		KeyMapping.resetMapping();
		resetState(use);
		resetState(attack);
	}

	public static Component displayName(KeyMapping mapping) {
		return mapping.isUnbound() ? Component.translatable("betteroffhand.unbound") : mapping.getTranslatedKeyMessage();
	}

	private static void resetState(KeyMapping mapping) {
		mapping.setDown(false);
		((KeyMappingAccessor) mapping).betteroffhand$setClickCount(0);
	}
}
