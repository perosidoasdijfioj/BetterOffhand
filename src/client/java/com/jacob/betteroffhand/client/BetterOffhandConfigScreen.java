package com.jacob.betteroffhand.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

public class BetterOffhandConfigScreen extends Screen {
	private static final int ROW_WIDTH = 340;
	private static final int ROW_HEIGHT = 24;
	private static final int CONTROL_WIDTH = 75;
	private final @Nullable Screen parent;
	private @Nullable Binding listening;
	private @Nullable Button useButton;
	private @Nullable Button attackButton;
	private @Nullable Button fastUseButton;
	private @Nullable Button fallbackButton;

	public BetterOffhandConfigScreen(final @Nullable Screen parent) {
		super(Component.translatable("betteroffhand.config.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int rowWidth = Math.min(ROW_WIDTH, this.width - 40);
		int x = (this.width - rowWidth) / 2;
		int controlX = x + rowWidth - CONTROL_WIDTH;
		int y = this.height / 2 - 52;
		this.useButton = this.addRenderableWidget(
			Button.builder(bindingValue(Binding.USE), button -> this.startListening(Binding.USE))
				.bounds(controlX, y, CONTROL_WIDTH, 20)
				.build()
		);
		this.attackButton = this.addRenderableWidget(
			Button.builder(bindingValue(Binding.ATTACK), button -> this.startListening(Binding.ATTACK))
				.bounds(controlX, y + ROW_HEIGHT, CONTROL_WIDTH, 20)
				.build()
		);
		this.fastUseButton = this.addRenderableWidget(
			Button.builder(toggleValue(BetterOffhandConfig.getFastUse()), button -> {
				BetterOffhandConfig.setFastUse(!BetterOffhandConfig.getFastUse());
				this.refreshLabels();
			}).bounds(controlX, y + ROW_HEIGHT * 2, CONTROL_WIDTH, 20).build()
		);
		this.fallbackButton = this.addRenderableWidget(
			Button.builder(toggleValue(BetterOffhandConfig.getDisableOffhandFallback()), button -> {
				BetterOffhandConfig.setDisableOffhandFallback(!BetterOffhandConfig.getDisableOffhandFallback());
				this.refreshLabels();
			}).bounds(controlX, y + ROW_HEIGHT * 3, CONTROL_WIDTH, 20).build()
		);
		int bottomY = y + ROW_HEIGHT * 4 + 8;
		int bottomWidth = (rowWidth - 8) / 2;
		this.addRenderableWidget(
			Button.builder(Component.translatable("betteroffhand.config.reset"), button -> {
				BetterOffhandConfig.resetDefaults();
				OffhandKeyMappings.applyConfig();
				this.listening = null;
				this.refreshLabels();
			}).bounds(x, bottomY, bottomWidth, 20).build()
		);
		this.addRenderableWidget(
			Button.builder(Component.translatable("betteroffhand.config.done"), button -> this.onClose())
				.bounds(x + bottomWidth + 8, bottomY, bottomWidth, 20)
				.build()
		);
	}

	private void startListening(Binding binding) {
		this.listening = binding;
		this.refreshLabels();
	}

	private void refreshLabels() {
		if (this.useButton != null) {
			this.useButton.setMessage(this.bindingValue(Binding.USE));
		}

		if (this.attackButton != null) {
			this.attackButton.setMessage(this.bindingValue(Binding.ATTACK));
		}

		if (this.fastUseButton != null) {
			this.fastUseButton.setMessage(toggleValue(BetterOffhandConfig.getFastUse()));
		}

		if (this.fallbackButton != null) {
			this.fallbackButton.setMessage(toggleValue(BetterOffhandConfig.getDisableOffhandFallback()));
		}
	}

	private Component toggleValue(boolean enabled) {
		return Component.translatable(enabled ? "betteroffhand.value.on" : "betteroffhand.value.off");
	}

	private Component bindingValue(Binding binding) {
		if (this.listening == binding) {
			return Component.translatable("betteroffhand.config.listening");
		}

		KeyMapping mapping = binding == Binding.USE ? OffhandKeyMappings.use : OffhandKeyMappings.attack;
		return OffhandKeyMappings.displayName(mapping);
	}

	private void setBinding(Binding binding, InputConstants.Key key) {
		if (binding == Binding.USE) {
			if (key.equals(BetterOffhandConfig.getAttackKey())) {
				BetterOffhandConfig.setAttackKey(InputConstants.UNKNOWN);
			}

			BetterOffhandConfig.setUseKey(key);
		} else {
			if (key.equals(BetterOffhandConfig.getUseKey())) {
				BetterOffhandConfig.setUseKey(InputConstants.UNKNOWN);
			}

			BetterOffhandConfig.setAttackKey(key);
		}

		OffhandKeyMappings.applyConfig();
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (this.listening != null) {
			Binding binding = this.listening;
			this.listening = null;
			if (!event.isEscape()) {
				this.setBinding(binding, InputConstants.getKey(event));
			}

			this.refreshLabels();
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (this.listening != null) {
			Binding binding = this.listening;
			this.listening = null;
			this.setBinding(binding, InputConstants.Type.MOUSE.getOrCreate(event.button()));
			this.refreshLabels();
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void extractRenderState(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(this.font, this.title, this.width / 2, 20, 0xFFFFFFFF);
		graphics.centeredText(this.font, Component.translatable("betteroffhand.config.hint"), this.width / 2, 36, 0xFFAAAAAA);
		int rowWidth = Math.min(ROW_WIDTH, this.width - 40);
		int x = (this.width - rowWidth) / 2;
		int y = this.height / 2 - 52;
		graphics.text(this.font, Component.translatable("betteroffhand.option.use"), x, y + 6, 0xFFFFFFFF);
		graphics.text(this.font, Component.translatable("betteroffhand.option.attack"), x, y + ROW_HEIGHT + 6, 0xFFFFFFFF);
		graphics.text(this.font, Component.translatable("betteroffhand.option.fastUse"), x, y + ROW_HEIGHT * 2 + 6, 0xFFFFFFFF);
		graphics.text(this.font, Component.translatable("betteroffhand.option.disableOffhandFallback"), x, y + ROW_HEIGHT * 3 + 6, 0xFFFFFFFF);
	}

	@Override
	public void onClose() {
		this.listening = null;
		this.minecraft.gui.setScreen(this.parent);
	}

	private enum Binding {
		USE,
		ATTACK
	}
}
