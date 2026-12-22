package com.nezo.notifs;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public class NezosNotifs implements ClientModInitializer {
	private static final long LIFE = 4500, SLIDE = 300;
	private static final int WIDTH = 170, HEIGHT = 46, MAX = 4;
	private static final double BIG = 1_000_000; // gold card from this amount up
	private static final Identifier ICON = Identifier.fromNamespaceAndPath("nezosnotifs", "icon.png");
	private static final Identifier DONUT = Identifier.fromNamespaceAndPath("nezosnotifs", "donut.png");
	static NezosNotifs instance;
	static Config config;
	private static final long EFFECT = 3000;
	private long effectStart; // 0 = never played

	private record Card(Money money, long start) {}
	private final List<Card> cards = new ArrayList<>();

	@Override
	public void onInitializeClient() {
		instance = this;
		config = Config.load();
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) show(Money.parse(message.getString()));
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nezosnotifs", "cards"),
				(graphics, delta) -> render(graphics));

		// /nntest shows one of each card without needing to earn anything
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
				dispatcher.register(ClientCommandManager.literal("nntest").executes(context -> {
					test();
					return 1;
				})));
	}

	void test() {
		cards.clear();
		show(Money.parse("$12k"));
		show(Money.parse("Steve payed you $1M"));
		show(Money.parse("Alex bought your Elytra for $2.5M"));
	}

	private void show(Money money) {
		if (money == null || !config.entry(money.type()).enabled) return;
		cards.add(0, new Card(money, System.currentTimeMillis()));
		if (cards.size() > MAX) cards.remove(cards.size() - 1);

		if (money.type() == Money.Type.PAY && money.value() >= 1_000_000) effectStart = System.currentTimeMillis();

		var sounds = Minecraft.getInstance().getSoundManager();
		sounds.play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f, 0.8f));
		if (money.value() >= BIG) sounds.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.6f));
	}

	void render(GuiGraphics g) {
		long now = System.currentTimeMillis();
		renderEffect(g, now - effectStart);
		cards.removeIf(card -> now - card.start() > LIFE);
		Font font = Minecraft.getInstance().font;
		float size = config.size / 100f;
		int screenWidth = Math.round(g.guiWidth() / size);
		g.pose().pushMatrix();
		g.pose().scale(size, size);
		int y = 8;

		for (Card card : cards) {
			long age = now - card.start();
			// 0 = off screen, 1 = fully in; eases in and back out
			float t = Math.clamp(Math.min(age, LIFE - age) / (float) SLIDE, 0f, 1f);
			float eased = 1 - (1 - t) * (1 - t) * (1 - t);
			int x = screenWidth - Math.round((WIDTH + 8) * eased);

			Money money = card.money();
			int accent = Config.color(money.value() >= BIG ? config.bigColor : config.color);
			Config.Entry entry = config.entry(money.type());

			g.fill(x, y, x + WIDTH, y + HEIGHT, Config.color(config.background) & 0xE0FFFFFF);
			g.fill(x, y, x + 3, y + HEIGHT, accent);
			g.drawString(font, fit(font, fill(entry.title, money), WIDTH - 40), x + 10, y + 5, 0xFFAAB4BE, false);
			g.blit(RenderPipelines.GUI_TEXTURED, ICON, x + WIDTH - 28, y + 6, 0f, 0f, 22, 22, 128, 128, 128, 128);

			g.pose().pushMatrix();
			g.pose().translate(x + 10, y + 16);
			g.pose().scale(1.6f, 1.6f);
			g.drawString(font, "+" + money.amount(), 0, 0, accent, true);
			g.pose().popMatrix();

			g.drawString(font, fit(font, fill(entry.detail, money), WIDTH - 16), x + 10, y + 33, 0xFFFFFFFF, false);

			// time-left bar
			g.fill(x + 3, y + HEIGHT - 2, x + 3 + (int) ((WIDTH - 3) * (1 - age / (float) LIFE)), y + HEIGHT, accent);
			y += HEIGHT + 4;
		}
		g.pose().popMatrix();
	}

	/** Gold glow and falling donuts, kept to the screen edges so the middle stays clear. */
	private void renderEffect(GuiGraphics g, long age) {
		if (age >= EFFECT) return;
		float fade = Math.min(1f, (EFFECT - age) / 800f);
		int w = g.guiWidth(), h = g.guiHeight();

		float pulse = 0.7f + 0.3f * (float) Math.sin(age / 120.0);
		int gold = Config.color(config.bigColor) & 0x00FFFFFF;
		for (int i = 0; i < 8; i++) { // thin strips, fainter toward the middle
			int color = ((int) (110 * fade * pulse * (8 - i) / 8) << 24) | gold;
			int in = i * 2;
			g.fill(in, in, w - in, in + 2, color);
			g.fill(in, h - in - 2, w - in, h - in, color);
			g.fill(in, in + 2, in + 2, h - in - 2, color);
			g.fill(w - in - 2, in + 2, w - in, h - in - 2, color);
		}

		for (int i = 0; i < 24; i++) {
			int size = 8 + i % 3 * 3;
			int offset = 4 + i * 17 % 36; // never further than about 55 px from a side
			int x = i % 2 == 0 ? offset : w - offset - size;
			int y = (int) ((age - i * 70) * (h + 40) / 1600f) - 20;
			if (age < i * 70 || y > h) continue;
			g.blit(RenderPipelines.GUI_TEXTURED, DONUT, x, y, 0f, 0f, size, size, 128, 128, 128, 128);
		}
	}

	private static String fill(String template, Money money) {
		return template.replace("{player}", money.player()).replace("{item}", money.item()).replace("{amount}", money.amount());
	}

	private static String fit(Font font, String text, int width) {
		return font.width(text) <= width ? text : font.plainSubstrByWidth(text, width - 9) + "...";
	}
}
