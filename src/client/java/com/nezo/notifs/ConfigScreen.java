package com.nezo.notifs;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

public class ConfigScreen extends Screen {
	private static final String[] TABS = {"Style", "Messages", "Effects"};
	// name, normal, $1M+, background
	private static final String[][] THEMES = {
			{"Money", "4DFF88", "FFC83D", "101418"}, {"Donut", "4AA8FF", "FF8AD0", "0D1B3A"},
			{"Sunset", "FF7A59", "FFD166", "2A1030"}, {"Void", "B06CFF", "FF4D6D", "07040F"}};
	private final Screen parent;
	private int tab = 0;

	public ConfigScreen(Screen parent) {
		super(Component.literal("✦ NEZO'S NOTIFS ✦"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		Config c = NezosNotifs.config;
		int left = width / 2 - 155;
		for (int i = 0; i < 3; i++) {
			int index = i;
			Button b = button(left + i * 105, 28, 100, () -> TABS[index], () -> {
				tab = index;
				rebuildWidgets();
			});
			b.active = tab != i;
		}

		if (tab == 0) {
			slider(left, 56, "Size", "%", 50, 150, c.size, v -> c.size = v);
			slider(left + 160, 56, "Card time", "s", 2, 10, c.seconds, v -> c.seconds = v);
			slider(left, 80, "Volume", "%", 0, 100, c.volume, v -> c.volume = v);
			button(left + 160, 80, 150, () -> "Side: " + (c.leftSide ? "Left" : "Right"), () -> c.leftSide = !c.leftSide);
			for (int i = 0; i < THEMES.length; i++) {
				String[] theme = THEMES[i];
				button(left + i * 79, 116, 73, () -> theme[0], () -> {
					c.color = theme[1];
					c.bigColor = theme[2];
					c.background = theme[3];
					rebuildWidgets();
					NezosNotifs.instance.test();
				});
			}
			box(left, 154, 100, c.color, v -> c.color = v);
			box(left + 105, 154, 100, c.bigColor, v -> c.bigColor = v);
			box(left + 210, 154, 100, c.background, v -> c.background = v);
		} else if (tab == 1) {
			row("Sell", c.sell, left, 70);
			row("Pay", c.pay, left, 96);
			row("Auction", c.auction, left, 122);
		} else {
			effect("Donut rain", left, 56, () -> c.rain, () -> c.rain = !c.rain, c.rainAt, v -> c.rainAt = v);
			effect("Slots", left, 80, () -> c.slots, () -> c.slots = !c.slots, c.slotsAt, v -> c.slotsAt = v);
			effect("Black hole", left, 104, () -> c.blackHole, () -> c.blackHole = !c.blackHole, c.holeAt, v -> c.holeAt = v);
			effect("Cutscene", left, 128, () -> c.cutscene, () -> c.cutscene = !c.cutscene, c.cutsceneAt, v -> c.cutsceneAt = v);
			button(left, 164, 100, () -> "Shake: " + onOff(c.shake), () -> c.shake = !c.shake);
			box(left + 105, 164, 205, c.attackName, v -> c.attackName = v);
		}

		button(left, 196, 100, () -> "Test cards", () -> NezosNotifs.instance.test());
		button(left + 105, 196, 100, () -> "Reset all", () -> {
			NezosNotifs.config = new Config();
			rebuildWidgets();
		});
		button(left + 210, 196, 100, () -> "Done", this::onClose);
	}

	private void effect(String name, int left, int y, Supplier<Boolean> on, Runnable toggle, String at, Consumer<String> save) {
		button(left, y, 130, () -> name + ": " + onOff(on.get()), toggle);
		EditBox box = new EditBox(font, left + 135, y, 80, 20, Component.empty());
		box.setValue(at);
		box.setResponder(save);
		addRenderableWidget(box);
		button(left + 220, y, 90, () -> "▶ Preview", () -> NezosNotifs.instance.pretendPay(box.getValue()));
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}

	private Button button(int x, int y, int w, Supplier<String> label, Runnable action) {
		return addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
			action.run();
			b.setMessage(Component.literal(label.get()));
		}).bounds(x, y, w, 20).build());
	}

	private void slider(int x, int y, String name, String unit, int min, int max, int start, IntConsumer save) {
		addRenderableWidget(new AbstractSliderButton(x, y, 150, 20,
				Component.literal(name + ": " + start + unit), (start - min) / (double) (max - min)) {
			private int current() {
				return min + (int) Math.round(value * (max - min));
			}

			@Override
			protected void updateMessage() {
				setMessage(Component.literal(name + ": " + current() + unit));
			}

			@Override
			protected void applyValue() {
				save.accept(current());
			}
		});
	}

	private void row(String name, Config.Entry entry, int left, int y) {
		button(left, y, 80, () -> name + ": " + onOff(entry.enabled), () -> entry.enabled = !entry.enabled);
		box(left + 85, y, 90, entry.title, v -> entry.title = v);
		box(left + 180, y, 130, entry.detail, v -> entry.detail = v);
	}

	private void box(int x, int y, int w, String value, Consumer<String> save) {
		EditBox box = new EditBox(font, x, y, w, 20, Component.empty());
		box.setMaxLength(64);
		box.setValue(value);
		box.setResponder(save);
		addRenderableWidget(box);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		long now = System.currentTimeMillis();
		g.fillGradient(0, 0, width, height, 0xF0081028, 0xF0240A3C);
		for (int i = 0; i < 16; i++) { // drifting donuts
			int size = 12 + i % 4 * 5;
			int x = i * 97 % Math.max(1, width);
			int y = (int) ((now / (30 + i % 5 * 8) + i * 53) % (height + 40)) - 30;
			g.blit(RenderPipelines.GUI_TEXTURED, NezosNotifs.DONUT, x, y, 0f, 0f, size, size, 128, 128, 128, 128);
		}
		g.fill(width / 2 - 165, 4, width / 2 + 165, 222, 0xC0000000);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		super.render(g, mouseX, mouseY, delta);
		int left = width / 2 - 155;
		String name = title.getString();
		int x = width / 2 - font.width(name) / 2;
		long now = System.currentTimeMillis();
		for (int i = 0; i < name.length(); i++) { // rainbow wave title
			String letter = name.substring(i, i + 1);
			int color = 0xFF000000 | java.awt.Color.HSBtoRGB((now % 3000) / 3000f + i * 0.05f, 0.6f, 1f);
			g.drawString(font, letter, x, 12 + (int) Math.round(Math.sin(now / 200.0 + i * 0.6) * 2), color);
			x += font.width(letter);
		}
		Config c = NezosNotifs.config;
		if (tab == 0) {
			g.drawString(font, "Themes", left, 105, 0xFFAAAAAA);
			g.drawString(font, "Color", left, 143, Config.color(c.color));
			g.drawString(font, "$1M+ color", left + 105, 143, Config.color(c.bigColor));
			g.drawString(font, "Background", left + 210, 143, 0xFFAAAAAA);
		} else if (tab == 1) {
			g.drawString(font, "Title", left + 85, 58, 0xFFAAAAAA);
			g.drawString(font, "Message", left + 180, 58, 0xFFAAAAAA);
			g.drawString(font, "Use {player} {item} {amount}", left, 150, 0xFF888888);
		} else {
			g.drawString(font, "Minimum /pay amount per effect. Attack name below.", left, 152, 0xFF888888);
		}
		NezosNotifs.instance.render(g); // cards and effects preview on top
	}

	@Override
	public void onClose() {
		NezosNotifs.config.save();
		minecraft.setScreen(parent);
	}
}
