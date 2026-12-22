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
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public class NezosNotifs implements ClientModInitializer {
	private static final long LIFE = 4500, SLIDE = 300;
	private static final int WIDTH = 170, HEIGHT = 46, MAX = 4;
	private static final double BIG = 1_000_000; // gold card from this amount up

	private record Card(Money money, long start) {}
	private final List<Card> cards = new ArrayList<>();

	@Override
	public void onInitializeClient() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) show(Money.parse(message.getString()));
		});

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nezosnotifs", "cards"),
				(graphics, delta) -> render(graphics));

		// /nntest shows one of each card without needing to earn anything
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
				dispatcher.register(ClientCommandManager.literal("nntest").executes(context -> {
					show(Money.parse("$12k"));
					show(Money.parse("Steve payed you $500"));
					show(Money.parse("Alex bought your Elytra for $2.5M"));
					return 1;
				})));
	}

	private void show(Money money) {
		if (money == null) return;
		cards.add(0, new Card(money, System.currentTimeMillis()));
		if (cards.size() > MAX) cards.remove(cards.size() - 1);

		var sounds = Minecraft.getInstance().getSoundManager();
		sounds.play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f, 0.8f));
		if (money.value() >= BIG) sounds.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.6f));
	}

	private void render(GuiGraphics g) {
		long now = System.currentTimeMillis();
		cards.removeIf(card -> now - card.start() > LIFE);
		Font font = Minecraft.getInstance().font;
		int y = 8;

		for (Card card : cards) {
			long age = now - card.start();
			// 0 = off screen, 1 = fully in; eases in and back out
			float t = Math.clamp(Math.min(age, LIFE - age) / (float) SLIDE, 0f, 1f);
			float eased = 1 - (1 - t) * (1 - t) * (1 - t);
			int x = g.guiWidth() - Math.round((WIDTH + 8) * eased);

			Money money = card.money();
			int accent = money.value() >= BIG ? 0xFFFFC83D : 0xFF4DFF88;

			g.fill(x, y, x + WIDTH, y + HEIGHT, 0xE0101418);
			g.fill(x, y, x + 3, y + HEIGHT, accent);
			g.drawString(font, money.source(), x + 10, y + 5, 0xFFAAB4BE, false);

			g.pose().pushMatrix();
			g.pose().translate(x + 10, y + 16);
			g.pose().scale(1.6f, 1.6f);
			g.drawString(font, "+" + money.amount(), 0, 0, accent, true);
			g.pose().popMatrix();

			String detail = money.detail();
			if (font.width(detail) > WIDTH - 16) detail = font.plainSubstrByWidth(detail, WIDTH - 25) + "...";
			g.drawString(font, detail, x + 10, y + 33, 0xFFFFFFFF, false);

			// time-left bar
			g.fill(x + 3, y + HEIGHT - 2, x + 3 + (int) ((WIDTH - 3) * (1 - age / (float) LIFE)), y + HEIGHT, accent);
			y += HEIGHT + 4;
		}
	}
}
