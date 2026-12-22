package com.nezo.notifs;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends Screen {
	private final Screen parent;

	public ConfigScreen(Screen parent) {
		super(Component.literal("Nezo'sNotifs Settings"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		Config c = NezosNotifs.config;
		int left = width / 2 - 155;
		row("Sell", c.sell, left, 40);
		row("Pay", c.pay, left, 64);
		row("Auction", c.auction, left, 88);

		box(left, 126, 100, c.color, v -> c.color = v);
		box(left + 105, 126, 100, c.bigColor, v -> c.bigColor = v);
		box(left + 210, 126, 100, c.background, v -> c.background = v);

		addRenderableWidget(Button.builder(Component.literal("Size: " + c.size + "%"), b -> {
			c.size = c.size >= 150 ? 50 : c.size + 25;
			b.setMessage(Component.literal("Size: " + c.size + "%"));
		}).bounds(left, 154, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Test"), b -> NezosNotifs.instance.test())
				.bounds(left + 105, 154, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Reset"), b -> {
			NezosNotifs.config = new Config();
			rebuildWidgets();
		}).bounds(left + 210, 154, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
				.bounds(width / 2 - 75, 182, 150, 20).build());
	}

	private void row(String name, Config.Entry entry, int left, int y) {
		addRenderableWidget(Button.builder(label(name, entry), b -> {
			entry.enabled = !entry.enabled;
			b.setMessage(label(name, entry));
		}).bounds(left, y, 80, 20).build());
		box(left + 85, y, 90, entry.title, v -> entry.title = v);
		box(left + 180, y, 130, entry.detail, v -> entry.detail = v);
	}

	private static Component label(String name, Config.Entry entry) {
		return Component.literal(name + ": " + (entry.enabled ? "ON" : "OFF"));
	}

	private void box(int x, int y, int w, String value, Consumer<String> save) {
		EditBox box = new EditBox(font, x, y, w, 20, Component.empty());
		box.setMaxLength(64);
		box.setValue(value);
		box.setResponder(save);
		addRenderableWidget(box);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		int left = width / 2 - 155;
		g.drawCenteredString(font, title, width / 2, 10, 0xFFFFFFFF);
		g.drawString(font, "Title", left + 85, 29, 0xFFAAAAAA);
		g.drawString(font, "Message: {player} {item} {amount}", left + 180, 29, 0xFFAAAAAA);
		g.drawString(font, "Color", left, 115, Config.color(NezosNotifs.config.color));
		g.drawString(font, "$1M+ color", left + 105, 115, Config.color(NezosNotifs.config.bigColor));
		g.drawString(font, "Background", left + 210, 115, 0xFFAAAAAA);
		NezosNotifs.instance.render(g); // draw test cards on top of the blurred menu
	}

	@Override
	public void onClose() {
		NezosNotifs.config.save();
		minecraft.setScreen(parent);
	}
}
