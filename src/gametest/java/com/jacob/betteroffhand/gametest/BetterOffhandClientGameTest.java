package com.jacob.betteroffhand.gametest;

import com.jacob.betteroffhand.client.BetterOffhandConfig;
import com.jacob.betteroffhand.client.BetterOffhandConfigScreen;
import com.jacob.betteroffhand.client.BetterOffhandModMenu;
import com.jacob.betteroffhand.client.OffhandKeyMappings;
import com.mojang.blaze3d.platform.InputConstants;
import com.terraformersmc.modmenu.api.ModMenuApi;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

@SuppressWarnings("UnstableApiUsage")
public class BetterOffhandClientGameTest implements FabricClientGameTest {
	private static final BlockPos WALL_POS = new BlockPos(2, 100, 4);

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestInput input = context.getInput();

			testRightClickOffhandBuild(context, singleplayer, input);
			testLeftClickOffhandMine(context, singleplayer, input);
			testOffhandInstamine(context, singleplayer, input);
			testQuickTapAndVisualState(context, singleplayer, input);
			testAlternateNormalAndOffhand(context, singleplayer, input);
			testRapidAlternatingBuild(context, singleplayer, input);
			testDisableOffhandFallback(context, singleplayer, input);
			testConfigScreen(context, singleplayer, input);

			context.takeScreenshot("betteroffhand-final");
		}
	}

	private static void testRightClickOffhandBuild(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:dirt 8", "minecraft:stone 8");
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));

		int mainBefore = getClientCount(context, InteractionHand.MAIN_HAND);
		int offBefore = getClientCount(context, InteractionHand.OFF_HAND);

		input.holdKey(InputConstants.KEY_V);
		assertNoVisibleSwap(context);
		context.waitTicks(16);
		assertNoVisibleSwap(context);
		input.releaseKey(InputConstants.KEY_V);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);

		boolean placedStone = context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.STONE));
		boolean placedDirt = context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.DIRT));
		check(placedStone && !placedDirt, "Right hotkey should place the offhand stone block, not the main hand dirt");

		int mainAfter = getClientCount(context, InteractionHand.MAIN_HAND);
		int offAfter = getClientCount(context, InteractionHand.OFF_HAND);
		check(mainAfter == mainBefore, "Main hand count should not change while building with offhand (before=" + mainBefore + ", after=" + mainAfter + ")");
		check(offAfter <= offBefore - 2, "Holding the right hotkey should repeat placements using the offhand (before=" + offBefore + ", after=" + offAfter + ")");

		check(getServerCount(singleplayer, InteractionHand.MAIN_HAND) == mainBefore, "Server main hand count should be unchanged");
		check(getServerCount(singleplayer, InteractionHand.OFF_HAND) == offAfter, "Server offhand count should match client");
		check(singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().level().getBlockState(new BlockPos(2, 100, 4)).is(Blocks.STONE)), "Server should see placed stone block");
		System.out.println("betteroffhand-test: right-click offhand build passed");
	}

	private static void testLeftClickOffhandMine(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:diamond_pickaxe", "minecraft:diamond_shovel");
		singleplayer.getServer().runCommand("setblock 2 100 4 minecraft:dirt");
		context.waitTicks(2);
		aimAt(context, input, WALL_POS, pos -> pos.equals(WALL_POS));

		input.holdKey(InputConstants.KEY_G);
		assertNoVisibleSwap(context);
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> {
			var swing = minecraft.player.getCurrentSwing();
			return swing != null && swing.hand() == InteractionHand.OFF_HAND;
		}), "Offhand mining should animate the offhand, not the main hand");
		context.waitTicks(4);
		assertNoVisibleSwap(context);
		input.releaseKey(InputConstants.KEY_G);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);

		boolean brokenClient = context.computeOnClient(minecraft -> minecraft.level.getBlockState(WALL_POS).isAir());
		boolean brokenServer = singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().level().getBlockState(WALL_POS).isAir());
		check(brokenClient && brokenServer, "Dirt should be mined quickly using the offhand shovel (client=" + brokenClient + ", server=" + brokenServer + ")");

		ItemStack clientMain = getClientItem(context, InteractionHand.MAIN_HAND);
		ItemStack clientOff = getClientItem(context, InteractionHand.OFF_HAND);
		ItemStack serverMain = getServerItem(singleplayer, InteractionHand.MAIN_HAND);
		ItemStack serverOff = getServerItem(singleplayer, InteractionHand.OFF_HAND);
		check(clientMain.is(Items.DIAMOND_PICKAXE) && clientOff.is(Items.DIAMOND_SHOVEL), "Client hands should be restored after mining");
		check(serverMain.is(Items.DIAMOND_PICKAXE) && serverOff.is(Items.DIAMOND_SHOVEL), "Server hands should be restored after mining");
		check(!clientMain.isDamaged() && !serverMain.isDamaged(), "Main hand pickaxe should not be damaged when offhand shovel is used");
		check(clientOff.isDamaged() && serverOff.isDamaged(), "Offhand shovel should be damaged by mining (client=" + clientOff.getDamageValue() + ", server=" + serverOff.getDamageValue() + ")");
		System.out.println("betteroffhand-test: left-click offhand mining passed");
	}

	private static void testOffhandInstamine(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:diamond_pickaxe", "minecraft:diamond_shovel");
		singleplayer.getServer().runCommand("setblock 2 100 4 minecraft:dirt");
		singleplayer.getServer().runCommand("effect give @a minecraft:haste 10 10");
		context.waitTicks(2);
		singleplayer.getConnection().waitForClientboundPackets();
		aimAt(context, input, WALL_POS, pos -> pos.equals(WALL_POS));

		input.holdKey(InputConstants.KEY_G);
		context.waitTicks(2);
		input.releaseKey(InputConstants.KEY_G);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);

		boolean brokenClient = context.computeOnClient(minecraft -> minecraft.level.getBlockState(WALL_POS).isAir());
		boolean brokenServer = singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().level().getBlockState(WALL_POS).isAir());
		check(brokenClient && brokenServer, "Instamine with an offhand shovel should break the block (client=" + brokenClient + ", server=" + brokenServer + ")");
		check(getClientItem(context, InteractionHand.MAIN_HAND).is(Items.DIAMOND_PICKAXE) && getClientItem(context, InteractionHand.OFF_HAND).is(Items.DIAMOND_SHOVEL), "Hands should be restored after offhand instamine");
		check(getServerItem(singleplayer, InteractionHand.MAIN_HAND).is(Items.DIAMOND_PICKAXE) && getServerItem(singleplayer, InteractionHand.OFF_HAND).is(Items.DIAMOND_SHOVEL), "Server hands should be restored after offhand instamine");

		resetArena(context, singleplayer);
		singleplayer.getServer().runCommand("item replace entity @a hotbar.0 with minecraft:diamond_pickaxe");
		singleplayer.getServer().runCommand("item replace entity @a weapon.offhand with minecraft:diamond_shovel[minecraft:enchantments={\"minecraft:efficiency\":5}]");
		singleplayer.getServer().runCommand("setblock 2 100 4 minecraft:dirt");
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(!getClientItem(context, InteractionHand.OFF_HAND).getEnchantments().isEmpty(), "Offhand shovel should have Efficiency V");
		aimAt(context, input, WALL_POS, pos -> pos.equals(WALL_POS));

		input.holdKey(InputConstants.KEY_G);
		context.waitTicks(2);
		input.releaseKey(InputConstants.KEY_G);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(WALL_POS).isAir()), "Efficiency V offhand shovel should instamine dirt on the client");
		check(singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().level().getBlockState(WALL_POS).isAir()), "Efficiency V offhand shovel should instamine dirt on the server");

		resetArena(context, singleplayer);
		giveEmptyMainWithOffhand(singleplayer, context, "minecraft:diamond_shovel");
		singleplayer.getServer().runCommand("setblock 2 100 4 minecraft:dirt");
		singleplayer.getServer().runCommand("effect give @a minecraft:haste 10 10");
		context.waitTicks(2);
		singleplayer.getConnection().waitForClientboundPackets();
		aimAt(context, input, WALL_POS, pos -> pos.equals(WALL_POS));

		input.holdKey(InputConstants.KEY_G);
		context.waitTicks(2);
		input.releaseKey(InputConstants.KEY_G);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(WALL_POS).isAir()), "Offhand instamine should work with an empty main hand on the client");
		check(singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().level().getBlockState(WALL_POS).isAir()), "Offhand instamine should work with an empty main hand on the server");
		check(getClientItem(context, InteractionHand.MAIN_HAND).isEmpty() && getClientItem(context, InteractionHand.OFF_HAND).is(Items.DIAMOND_SHOVEL), "Empty main hand should stay empty after offhand instamine");

		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:diamond_pickaxe", "minecraft:diamond_shovel");
		singleplayer.getServer().runCommand("gamemode creative @a");
		singleplayer.getServer().runCommand("setblock 2 100 4 minecraft:stone");
		context.waitTicks(2);
		singleplayer.getConnection().waitForClientboundPackets();
		aimAt(context, input, WALL_POS, pos -> pos.equals(WALL_POS));

		input.holdKey(InputConstants.KEY_G);
		context.waitTicks(2);
		input.releaseKey(InputConstants.KEY_G);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);

		boolean creativeClient = context.computeOnClient(minecraft -> minecraft.level.getBlockState(WALL_POS).isAir());
		boolean creativeServer = singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().level().getBlockState(WALL_POS).isAir());
		check(creativeClient && creativeServer, "Creative instamine with an offhand item should break the block (client=" + creativeClient + ", server=" + creativeServer + ")");
		System.out.println("betteroffhand-test: offhand instamine passed");
	}

	private static void testQuickTapAndVisualState(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:diamond_pickaxe", "minecraft:stone 4");
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));

		input.pressKey(InputConstants.KEY_V);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		boolean placedStone = context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.STONE));
		check(placedStone, "A quick tap of the right hotkey should place an offhand block");
		check(getClientCount(context, InteractionHand.OFF_HAND) == 3, "Quick tap should consume exactly one offhand block");
		check(getClientItem(context, InteractionHand.MAIN_HAND).is(Items.DIAMOND_PICKAXE), "Quick tap should restore the main hand pickaxe");
		System.out.println("betteroffhand-test: quick tap passed");
	}

	private static void testAlternateNormalAndOffhand(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:dirt 8", "minecraft:stone 8");
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));

		input.pressMouse(3);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.DIRT)), "Normal right click should place the main hand dirt");
		check(getClientCount(context, InteractionHand.MAIN_HAND) == 7 && getClientCount(context, InteractionHand.OFF_HAND) == 8, "Normal right click should consume only the main hand item");

		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 100, 4)));
		input.pressKey(InputConstants.KEY_V);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(getClientCount(context, InteractionHand.MAIN_HAND) == 7 && getClientCount(context, InteractionHand.OFF_HAND) == 7, "Offhand hotkey should consume only the offhand item after normal use");
		check(getServerCount(singleplayer, InteractionHand.MAIN_HAND) == 7 && getServerCount(singleplayer, InteractionHand.OFF_HAND) == 7, "Server should agree after alternating hands");
		System.out.println("betteroffhand-test: alternating normal/offhand passed");
	}

	private static void testRapidAlternatingBuild(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:dirt 16", "minecraft:stone 16");
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));

		input.holdKey(InputConstants.KEY_V);
		input.releaseKey(InputConstants.KEY_V);
		input.holdMouse(3);
		input.releaseMouse(3);
		input.holdKey(InputConstants.KEY_V);
		input.releaseKey(InputConstants.KEY_V);

		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);

		int[] clientBlocks = context.computeOnClient(minecraft -> countPlacedBlocks(minecraft.level));
		int[] serverBlocks = singleplayer.getServer().computeOnServer(server -> countPlacedBlocks(singleplayer.getConnection().getServerPlayer().level()));
		check(clientBlocks[0] == 2 && clientBlocks[1] == 1, "Same-tick offhand/main/offhand clicks should place two stone and one dirt on the client (stone=" + clientBlocks[0] + ", dirt=" + clientBlocks[1] + ")");
		check(serverBlocks[0] == 2 && serverBlocks[1] == 1, "Server should accept same-tick offhand/main/offhand placements (stone=" + serverBlocks[0] + ", dirt=" + serverBlocks[1] + ")");
		check(getClientCount(context, InteractionHand.MAIN_HAND) == 15 && getClientCount(context, InteractionHand.OFF_HAND) == 14, "Same-tick alternating clicks should consume one main and two offhand blocks on the client");
		check(getServerCount(singleplayer, InteractionHand.MAIN_HAND) == 15 && getServerCount(singleplayer, InteractionHand.OFF_HAND) == 14, "Same-tick alternating clicks should consume one main and two offhand blocks on the server");
		System.out.println("betteroffhand-test: rapid alternating build passed");
	}

	private static void testDisableOffhandFallback(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		resetArena(context, singleplayer);
		giveEmptyMainWithOffhand(singleplayer, context, "minecraft:stone 8");
		context.runOnClient(minecraft -> {
			BetterOffhandConfig.setDisableOffhandFallback(false);
			BetterOffhandConfig.setFastUse(false);
		});
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));

		input.pressMouse(3);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.STONE)), "With fallback enabled, empty mainhand right click should fall through to the offhand");
		check(getClientCount(context, InteractionHand.OFF_HAND) == 7, "Fallback right click should consume one offhand block");

		resetArena(context, singleplayer);
		giveEmptyMainWithOffhand(singleplayer, context, "minecraft:stone 8");
		context.runOnClient(minecraft -> BetterOffhandConfig.setDisableOffhandFallback(true));
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));

		input.pressMouse(3);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).isAir()), "With fallback disabled, empty mainhand right click should not use the offhand");
		check(getClientCount(context, InteractionHand.OFF_HAND) == 8, "Disabled fallback should leave offhand blocks untouched");

		input.pressKey(InputConstants.KEY_V);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.STONE)), "Offhand hotkey should still place with an empty mainhand when fallback is disabled");
		check(getClientCount(context, InteractionHand.OFF_HAND) == 7, "Offhand hotkey should consume one offhand block when fallback is disabled");

		context.runOnClient(minecraft -> BetterOffhandConfig.setDisableOffhandFallback(false));
		System.out.println("betteroffhand-test: offhand fallback toggle passed");
	}

	private static void testConfigScreen(ClientGameTestContext context, TestSingleplayerContext singleplayer, TestInput input) {
		boolean hiddenFromVanilla = context.computeOnClient(minecraft -> Arrays.stream(minecraft.options.keyMappings)
			.noneMatch(mapping -> mapping.getName().equals("key.betteroffhand.use") || mapping.getName().equals("key.betteroffhand.attack")));
		check(hiddenFromVanilla, "Better Offhand key mappings must not appear in vanilla keybind mappings");

		boolean modMenuEntrypoint = FabricLoader.getInstance()
			.getEntrypointContainers("modmenu", ModMenuApi.class)
			.stream()
			.anyMatch(container -> container.getEntrypoint() instanceof BetterOffhandModMenu);
		check(modMenuEntrypoint, "Better Offhand Mod Menu entrypoint should be registered");
		ModMenuApi modMenuApi = FabricLoader.getInstance().getEntrypointContainers("modmenu", ModMenuApi.class)
			.stream()
			.map(container -> container.getEntrypoint())
			.filter(BetterOffhandModMenu.class::isInstance)
			.findFirst()
			.orElseThrow();
		boolean factoryCreatesConfigScreen = context.computeOnClient(minecraft -> modMenuApi.getModConfigScreenFactory().create(null) instanceof BetterOffhandConfigScreen);
		check(factoryCreatesConfigScreen, "Mod Menu config factory should create the Better Offhand config screen");

		check(!BetterOffhandConfig.getFastUse(), "Fast Use should default to off");
		check(!BetterOffhandConfig.getDisableOffhandFallback(), "Offhand fallback should default to enabled");
		context.setScreen(() -> new BetterOffhandConfigScreen(null));
		context.waitForScreen(BetterOffhandConfigScreen.class);
		context.runOnClient(minecraft -> {
			Screen screen = minecraft.gui.screen();
			check(screen instanceof BetterOffhandConfigScreen, "Config screen should be open");
			List<Button> buttons = screen.children().stream()
				.filter(Button.class::isInstance)
				.map(Button.class::cast)
				.sorted(Comparator.comparingInt(AbstractWidget::getY))
				.toList();
			Button useButton = buttons.getFirst();
			check(useButton.getMessage().getString().equals("V"), "Use button should show only the bound key (was '" + useButton.getMessage().getString() + "')");
			check(buttons.get(1).getMessage().getString().equals("G"), "Attack button should show only the bound key");
			check(buttons.get(2).getMessage().getString().equals("OFF"), "Fast Use toggle should show OFF by default");
			check(buttons.get(3).getMessage().getString().equals("OFF"), "Offhand fallback toggle should show OFF by default");
			check(useButton.mouseClicked(new MouseButtonEvent(useButton.getX() + 5, useButton.getY() + 5, new MouseButtonInfo(1, 0)), false), "Clicking the Offhand Right Click button should start listening");
		});
		input.pressKey(InputConstants.KEY_K);
		context.waitTicks(2);

		check(BetterOffhandConfig.getUseKey().equals(InputConstants.getKey("key.keyboard.k")), "Config screen should capture K for the offhand use key");
		check(BetterOffhandConfig.getUseKey().getName().equals("key.keyboard.k"), "Binding should be saved as K");
		check(OffhandKeyMappings.displayName(OffhandKeyMappings.use).getString().equals("K"), "Offhand use mapping label should show K");

		context.runOnClient(minecraft -> minecraft.gui.setScreen(null));
		context.waitTicks(2);

		resetArena(context, singleplayer);
		giveHands(singleplayer, context, "minecraft:dirt 8", "minecraft:stone 8");
		aimAt(context, input, new BlockPos(2, 99, 4), pos -> pos.equals(new BlockPos(2, 99, 4)));
		input.pressKey(InputConstants.KEY_K);
		context.waitTicks(3);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(context.computeOnClient(minecraft -> minecraft.level.getBlockState(new BlockPos(2, 100, 4)).is(Blocks.STONE)), "Rebound K key should place the offhand block");

		context.runOnClient(minecraft -> {
			BetterOffhandConfig.resetDefaults();
			OffhandKeyMappings.applyConfig();
			minecraft.gui.setScreen(null);
		});
		context.waitTicks(2);
		check(BetterOffhandConfig.getUseKey().equals(InputConstants.getKey("key.keyboard.v")), "Restored default use key should be V");
		System.out.println("betteroffhand-test: config screen passed");
	}

	private static int[] countPlacedBlocks(net.minecraft.world.level.LevelReader level) {
		int stone = 0;
		int dirt = 0;
		for (int x = 0; x <= 4; x++) {
			for (int y = 100; y <= 110; y++) {
				for (int z = 0; z <= 4; z++) {
					var state = level.getBlockState(new BlockPos(x, y, z));
					if (state.is(Blocks.STONE)) {
						stone++;
					} else if (state.is(Blocks.DIRT)) {
						dirt++;
					}
				}
			}
		}

		return new int[]{stone, dirt};
	}

	private static void resetArena(ClientGameTestContext context, TestSingleplayerContext singleplayer) {
		singleplayer.getServer().runCommand("gamemode survival @a");
		singleplayer.getServer().runCommand("effect clear @a");
		singleplayer.getServer().runCommand("fill 0 99 0 4 99 4 minecraft:stone");
		singleplayer.getServer().runCommand("fill 0 100 0 4 120 4 minecraft:air");
		singleplayer.getServer().runCommand("tp @a 2.5 100 2.5 0 0");
		singleplayer.getServer().runOnServer(server -> singleplayer.getConnection().getServerPlayer().getInventory().setSelectedSlot(0));
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(4);
		context.runOnClient(minecraft -> minecraft.player.getInventory().setSelectedSlot(0));
		singleplayer.getConnection().waitForChunksRender();
	}

	private static void giveEmptyMainWithOffhand(TestSingleplayerContext singleplayer, ClientGameTestContext context, String offhand) {
		singleplayer.getServer().runCommand("item replace entity @a hotbar.0 with minecraft:air");
		singleplayer.getServer().runCommand("item replace entity @a weapon.offhand with " + offhand);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(getClientItem(context, InteractionHand.MAIN_HAND).isEmpty(), "Main hand should be empty");
		check(!getClientItem(context, InteractionHand.OFF_HAND).isEmpty(), "Offhand should be populated");
	}

	private static void giveHands(TestSingleplayerContext singleplayer, ClientGameTestContext context, String main, String offhand) {
		singleplayer.getServer().runCommand("item replace entity @a hotbar.0 with " + main);
		singleplayer.getServer().runCommand("item replace entity @a weapon.offhand with " + offhand);
		singleplayer.getConnection().waitForClientboundPackets();
		context.waitTicks(2);
		check(!getClientItem(context, InteractionHand.MAIN_HAND).isEmpty(), "Main hand should be populated");
		check(!getClientItem(context, InteractionHand.OFF_HAND).isEmpty(), "Offhand should be populated");
	}

	private static void aimAt(ClientGameTestContext context, TestInput input, BlockPos target, java.util.function.Predicate<BlockPos> predicate) {
		input.lookAt(target);
		context.waitTicks(2);
		context.runOnClient(minecraft -> {
			BlockHitResult hit = minecraft.hitResult instanceof BlockHitResult blockHit ? blockHit : null;
			check(hit != null && predicate.test(hit.getBlockPos()), "Expected to aim at " + target + " but hit " + (minecraft.hitResult == null ? "null" : minecraft.hitResult.getType() + " " + (hit == null ? "" : hit.getBlockPos())));
		});
	}

	private static void assertNoVisibleSwap(ClientGameTestContext context) {
		context.runOnClient(minecraft -> {
			check(minecraft.player != null, "Player should exist");
			check(minecraft.player.getMainHandItem().is(Items.DIAMOND_PICKAXE) || minecraft.player.getMainHandItem().is(Items.DIRT), "Main hand should still show the original item while holding offhand hotkey");
		});
	}

	private static int getClientCount(ClientGameTestContext context, InteractionHand hand) {
		return context.computeOnClient(minecraft -> minecraft.player.getItemInHand(hand).getCount());
	}

	private static ItemStack getClientItem(ClientGameTestContext context, InteractionHand hand) {
		return context.computeOnClient(minecraft -> minecraft.player.getItemInHand(hand).copy());
	}

	private static int getServerCount(TestSingleplayerContext singleplayer, InteractionHand hand) {
		return singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().getItemInHand(hand).getCount());
	}

	private static ItemStack getServerItem(TestSingleplayerContext singleplayer, InteractionHand hand) {
		return singleplayer.getServer().computeOnServer(server -> singleplayer.getConnection().getServerPlayer().getItemInHand(hand).copy());
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError("betteroffhand-test failed: " + message);
		}
	}
}
