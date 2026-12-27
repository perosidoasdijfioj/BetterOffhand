package com.jacob.betteroffhand.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BetterOffhandClient implements ClientModInitializer {
	public static final String MOD_ID = "betteroffhand";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		BetterOffhandConfig.load();
		OffhandKeyMappings.init();
		LOGGER.info("Better Offhand initialized");
	}
}
