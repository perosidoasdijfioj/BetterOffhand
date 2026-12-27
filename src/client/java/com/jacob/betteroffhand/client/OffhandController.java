package com.jacob.betteroffhand.client;

import com.jacob.betteroffhand.client.mixin.KeyMappingAccessor;
import com.jacob.betteroffhand.client.mixin.MinecraftAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayDeque;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class OffhandController {
	private static final ArrayDeque<InteractionHand> pendingUseHands = new ArrayDeque<>();
	private static final ArrayDeque<InteractionHand> pendingAttackHands = new ArrayDeque<>();
	private static final ArrayDeque<InteractionHand> activeUseHands = new ArrayDeque<>();
	private static final ArrayDeque<InteractionHand> activeAttackHands = new ArrayDeque<>();
	private static final ArrayDeque<PendingBreak> pendingBreaks = new ArrayDeque<>();
	private static boolean virtualApplied;
	private static boolean savedAttackDown;
	private static boolean savedUseDown;
	private static boolean leftHotkeyActive;
	private static boolean rightHotkeyActive;
	private static boolean offhandAttackAction;
	private static InteractionHand currentUseHand;

	private OffhandController() {
	}

	public static void onKeyClick(InputConstants.Key key) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft == null || minecraft.options == null || minecraft.player == null) {
			return;
		}

		Options options = minecraft.options;
		if (options.keyUse.matches(key)) {
			pendingUseHands.add(InteractionHand.MAIN_HAND);
		}

		if (OffhandKeyMappings.use != null && OffhandKeyMappings.use.matches(key)) {
			pendingUseHands.add(InteractionHand.OFF_HAND);
		}

		if (options.keyAttack.matches(key)) {
			pendingAttackHands.add(InteractionHand.MAIN_HAND);
		}

		if (OffhandKeyMappings.attack != null && OffhandKeyMappings.attack.matches(key)) {
			pendingAttackHands.add(InteractionHand.OFF_HAND);
		}
	}

	public static void onHandleKeybindsStart(Minecraft minecraft) {
		activeUseHands.clear();
		activeAttackHands.clear();
		activeUseHands.addAll(pendingUseHands);
		pendingUseHands.clear();
		activeAttackHands.addAll(pendingAttackHands);
		pendingAttackHands.clear();
		currentUseHand = null;
		virtualApplied = false;
		leftHotkeyActive = false;
		rightHotkeyActive = false;

		if (BetterOffhandConfig.getFastUse()) {
			((MinecraftAccessor) minecraft).betteroffhand$setRightClickDelay(0);
		}

		KeyMapping use = OffhandKeyMappings.use;
		KeyMapping attack = OffhandKeyMappings.attack;
		if (use == null || attack == null) {
			return;
		}

		boolean useDown = use.isDown();
		int useClicks = consumeClicks(use);
		boolean attackDown = attack.isDown();
		int attackClicks = consumeClicks(attack);
		LocalPlayer player = minecraft.player;
		if (player == null || player.isSpectator()) {
			pendingBreaks.clear();
			return;
		}

		processPendingBreaks(minecraft);

		if (!(useDown || useClicks > 0 || attackDown || attackClicks > 0)) {
			return;
		}

		Options options = minecraft.options;
		savedAttackDown = options.keyAttack.isDown();
		savedUseDown = options.keyUse.isDown();
		KeyMappingAccessor attackMapping = (KeyMappingAccessor) options.keyAttack;
		KeyMappingAccessor useMapping = (KeyMappingAccessor) options.keyUse;
		if (attackClicks > 0) {
			attackMapping.betteroffhand$setClickCount(attackMapping.betteroffhand$getClickCount() + attackClicks);
		}

		if (useClicks > 0) {
			useMapping.betteroffhand$setClickCount(useMapping.betteroffhand$getClickCount() + useClicks);
		}

		if (attackDown) {
			attackMapping.betteroffhand$setDownField(true);
		}

		if (useDown) {
			useMapping.betteroffhand$setDownField(true);
		}

		leftHotkeyActive = attackDown || attackClicks > 0;
		rightHotkeyActive = useDown || useClicks > 0;
		virtualApplied = true;
	}

	public static void onHandleKeybindsEnd(Minecraft minecraft) {
		if (virtualApplied) {
			Options options = minecraft.options;
			KeyMappingAccessor attackMapping = (KeyMappingAccessor) options.keyAttack;
			KeyMappingAccessor useMapping = (KeyMappingAccessor) options.keyUse;
			attackMapping.betteroffhand$setDownField(savedAttackDown);
			useMapping.betteroffhand$setDownField(savedUseDown);
			attackMapping.betteroffhand$setClickCount(0);
			useMapping.betteroffhand$setClickCount(0);
		}

		virtualApplied = false;
		leftHotkeyActive = false;
		rightHotkeyActive = false;
		currentUseHand = null;
		activeUseHands.clear();
		activeAttackHands.clear();
	}

	private static int consumeClicks(KeyMapping mapping) {
		int clicks = 0;
		while (mapping.consumeClick()) {
			clicks++;
		}

		return clicks;
	}

	public static boolean isLeftHotkeyActive() {
		return leftHotkeyActive;
	}

	public static boolean isRightHotkeyActive() {
		return rightHotkeyActive;
	}

	public static void onStartUseItemStart(Minecraft minecraft) {
		currentUseHand = activeUseHands.pollFirst();
		if (currentUseHand == null) {
			currentUseHand = rightHotkeyActive ? InteractionHand.OFF_HAND : null;
		}

		((MinecraftAccessor) minecraft).betteroffhand$pick(1.0F);
	}

	public static void onStartUseItemEnd() {
		currentUseHand = null;
	}

	public static InteractionHand[] useHands(InteractionHand[] original) {
		if (currentUseHand == InteractionHand.OFF_HAND) {
			return new InteractionHand[]{InteractionHand.OFF_HAND};
		}

		if (BetterOffhandConfig.getDisableOffhandFallback()) {
			Minecraft minecraft = Minecraft.getInstance();
			if (minecraft != null && minecraft.player != null && minecraft.player.getMainHandItem().isEmpty()) {
				return new InteractionHand[]{InteractionHand.MAIN_HAND};
			}
		}

		return original;
	}

	public static InteractionHand beginAttackAction() {
		InteractionHand hand = activeAttackHands.pollFirst();
		if (hand == null) {
			hand = leftHotkeyActive ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		}

		return hand;
	}

	public static boolean withOffhandInMainHand(Minecraft minecraft, Supplier<Boolean> action) {
		offhandAttackAction = true;
		try {
			LocalPlayer player = minecraft.player;
			if (!shouldSwap(player)) {
				return action.get();
			}

			swapHands(minecraft, player);
			PendingBreak pendingBreak = capturePendingBreak(minecraft, player);
			try {
				boolean result = action.get();
				queuePendingBreak(minecraft, pendingBreak);
				return result;
			} finally {
				swapHandsBack(minecraft, player);
			}
		} finally {
			offhandAttackAction = false;
		}
	}

	public static void runWithOffhandInMainHand(Minecraft minecraft, Runnable action) {
		offhandAttackAction = true;
		try {
			LocalPlayer player = minecraft.player;
			if (!shouldSwap(player)) {
				action.run();
				return;
			}

			swapHands(minecraft, player);
			PendingBreak pendingBreak = capturePendingBreak(minecraft, player);
			try {
				action.run();
				queuePendingBreak(minecraft, pendingBreak);
			} finally {
				swapHandsBack(minecraft, player);
			}
		} finally {
			offhandAttackAction = false;
		}
	}

	public static InteractionHand redirectSwingHand(InteractionHand hand) {
		return offhandAttackAction && hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : hand;
	}

	private static PendingBreak capturePendingBreak(Minecraft minecraft, LocalPlayer player) {
		if (player.getAbilities().instabuild
			|| minecraft.level == null
			|| !(minecraft.hitResult instanceof BlockHitResult hitResult)) {
			return null;
		}

		BlockPos pos = hitResult.getBlockPos();
		BlockState state = minecraft.level.getBlockState(pos);
		if (state.isAir()) {
			return null;
		}

		int retries = computeStopRetries(player, minecraft.level, state, pos);
		return retries > 0 ? new PendingBreak(pos, hitResult.getDirection(), retries) : null;
	}

	private static int computeStopRetries(LocalPlayer player, Level level, BlockState state, BlockPos pos) {
		float effectiveProgress = state.getDestroyProgress(player, level, pos);
		if (effectiveProgress < 1.0F) {
			return 0;
		}

		ItemStack tool = player.getMainHandItem();
		float toolSpeed = tool.getDestroySpeed(state);
		float efficiency = (float)player.getAttributeValue(Attributes.MINING_EFFICIENCY);
		float ratio = toolSpeed > 1.0F && toolSpeed + efficiency > 0.0F ? toolSpeed / (toolSpeed + efficiency) : 1.0F;
		float serverProgress = effectiveProgress * ratio;
		if (serverProgress >= 1.0F || serverProgress <= 0.0F) {
			return 0;
		}

		int neededTicks = (int)Math.ceil(0.7F / serverProgress) - 1;
		return Math.max(1, Math.min(20, neededTicks + 2));
	}

	private static void queuePendingBreak(Minecraft minecraft, PendingBreak pendingBreak) {
		if (pendingBreak != null
			&& minecraft.level != null
			&& minecraft.level.getBlockState(pendingBreak.pos).isAir()) {
			pendingBreaks.addLast(pendingBreak);
		}
	}

	private static void processPendingBreaks(Minecraft minecraft) {
		if (pendingBreaks.isEmpty()) {
			return;
		}

		LocalPlayer player = minecraft.player;
		ClientPacketListener connection = minecraft.getConnection();
		if (player == null || player.isSpectator() || connection == null) {
			pendingBreaks.clear();
			return;
		}

		int count = pendingBreaks.size();
		for (int i = 0; i < count; i++) {
			PendingBreak pendingBreak = pendingBreaks.pollFirst();
			if (pendingBreak == null) {
				break;
			}

			connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
			connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pendingBreak.pos, pendingBreak.direction));
			connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
			pendingBreak.remaining--;
			if (pendingBreak.remaining > 0) {
				pendingBreaks.addLast(pendingBreak);
			}
		}
	}

	private static boolean shouldSwap(LocalPlayer player) {
		if (player == null || player.isSpectator() || player.isUsingItem()) {
			return false;
		}

		return !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();
	}

	private static void swapHands(Minecraft minecraft, LocalPlayer player) {
		swapLocalHands(player);
		sendSwapPacket(minecraft);
	}

	private static void swapHandsBack(Minecraft minecraft, LocalPlayer player) {
		swapLocalHands(player);
		sendSwapPacket(minecraft);
	}

	private static void swapLocalHands(LocalPlayer player) {
		ItemStack mainHand = player.getMainHandItem();
		ItemStack offHand = player.getOffhandItem();
		player.setItemInHand(InteractionHand.MAIN_HAND, offHand);
		player.setItemInHand(InteractionHand.OFF_HAND, mainHand);
		updateEquipmentModifiers(player, EquipmentSlot.MAINHAND, mainHand, offHand);
		updateEquipmentModifiers(player, EquipmentSlot.OFFHAND, offHand, mainHand);
	}

	private static void updateEquipmentModifiers(LocalPlayer player, EquipmentSlot slot, ItemStack oldStack, ItemStack newStack) {
		if (!oldStack.isEmpty()) {
			oldStack.forEachModifier(slot, (attribute, modifier) -> {
				AttributeInstance instance = player.getAttributes().getInstance(attribute);
				if (instance != null) {
					instance.removeModifier(modifier);
				}
			});
		}

		if (!newStack.isEmpty() && !newStack.isBroken()) {
			newStack.forEachModifier(slot, (attribute, modifier) -> {
				AttributeInstance instance = player.getAttributes().getInstance(attribute);
				if (instance != null) {
					instance.removeModifier(modifier.id());
					instance.addTransientModifier(modifier);
				}
			});
		}
	}

	private static void sendSwapPacket(Minecraft minecraft) {
		ClientPacketListener connection = minecraft.getConnection();
		if (connection != null) {
			connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
		}
	}

	private static final class PendingBreak {
		private final BlockPos pos;
		private final Direction direction;
		private int remaining;

		private PendingBreak(BlockPos pos, Direction direction, int remaining) {
			this.pos = pos;
			this.direction = direction;
			this.remaining = remaining;
		}
	}
}
