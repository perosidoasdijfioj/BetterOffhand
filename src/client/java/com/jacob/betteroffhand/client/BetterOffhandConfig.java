package com.jacob.betteroffhand.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class BetterOffhandConfig {
	public static final String DEFAULT_USE_KEY = "key.keyboard.v";
	public static final String DEFAULT_ATTACK_KEY = "key.keyboard.g";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("betteroffhand.json");
	private static Data data = new Data();
	private static InputConstants.Key useKey = InputConstants.getKey(DEFAULT_USE_KEY);
	private static InputConstants.Key attackKey = InputConstants.getKey(DEFAULT_ATTACK_KEY);
	private static boolean fastUse = false;
	private static boolean disableOffhandFallback = false;

	private BetterOffhandConfig() {
	}

	public static void load() {
		if (Files.exists(CONFIG_PATH)) {
			try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
				Data loaded = GSON.fromJson(reader, Data.class);
				if (loaded != null) {
					data = loaded;
				}
			} catch (Exception e) {
				BetterOffhandClient.LOGGER.warn("Failed to read Better Offhand config, using defaults", e);
				data = new Data();
			}
		}

		useKey = parseKey(data.useKey, DEFAULT_USE_KEY);
		attackKey = parseKey(data.attackKey, DEFAULT_ATTACK_KEY);
		fastUse = data.fastUse;
		disableOffhandFallback = data.disableOffhandFallback;
		data.useKey = useKey.getName();
		data.attackKey = attackKey.getName();
	}

	public static InputConstants.Key getUseKey() {
		return useKey;
	}

	public static InputConstants.Key getAttackKey() {
		return attackKey;
	}

	public static void setUseKey(InputConstants.Key key) {
		useKey = key;
		data.useKey = key.getName();
		save();
	}

	public static void setAttackKey(InputConstants.Key key) {
		attackKey = key;
		data.attackKey = key.getName();
		save();
	}

	public static boolean getFastUse() {
		return fastUse;
	}

	public static void setFastUse(boolean value) {
		fastUse = value;
		data.fastUse = value;
		save();
	}

	public static boolean getDisableOffhandFallback() {
		return disableOffhandFallback;
	}

	public static void setDisableOffhandFallback(boolean value) {
		disableOffhandFallback = value;
		data.disableOffhandFallback = value;
		save();
	}

	public static void resetDefaults() {
		useKey = InputConstants.getKey(DEFAULT_USE_KEY);
		attackKey = InputConstants.getKey(DEFAULT_ATTACK_KEY);
		fastUse = false;
		disableOffhandFallback = false;
		data.useKey = useKey.getName();
		data.attackKey = attackKey.getName();
		data.fastUse = false;
		data.disableOffhandFallback = false;
		save();
	}

	private static InputConstants.Key parseKey(String name, String fallback) {
		if (name != null) {
			try {
				return InputConstants.getKey(name);
			} catch (IllegalArgumentException e) {
				BetterOffhandClient.LOGGER.warn("Invalid key '{}' in Better Offhand config, using '{}'", name, fallback);
			}
		}

		return InputConstants.getKey(fallback);
	}

	private static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(data, writer);
			}
		} catch (Exception e) {
			BetterOffhandClient.LOGGER.warn("Failed to save Better Offhand config", e);
		}
	}

	private static final class Data {
		String useKey = DEFAULT_USE_KEY;
		String attackKey = DEFAULT_ATTACK_KEY;
		boolean fastUse = false;
		boolean disableOffhandFallback = false;
	}
}
