package com.nezo.notifs;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;

/** 9 second anime style finisher: eyes, charge up, attack name, impact, reveal. */
class Cutscene {
	static final long LENGTH = 9000;

	static int render(GuiGraphics g, long age, int played, String player, String amount) {
		int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
		Config c = NezosNotifs.config;
		int accent = Config.color(c.bigColor);

		long[] cues = {0, 1800, 3600, 5600};
		if (played < cues.length && age >= cues[played]) {
			switch (played) {
				case 0 -> NezosNotifs.sound(SoundEvents.WARDEN_HEARTBEAT, 0.8f, 1f);
				case 1 -> NezosNotifs.sound(SoundEvents.END_PORTAL_SPAWN, 1.4f, 0.7f);
				case 2 -> NezosNotifs.sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1f, 0.8f);
				default -> NezosNotifs.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1f);
			}
			played++;
		}

		boolean shaking = c.shake && (age > 1800 && age < 3600 || age > 5200 && age < 6200);
		g.pose().pushMatrix();
		if (shaking) g.pose().translate((float) Math.sin(age * 0.9) * 4, (float) Math.cos(age * 1.3) * 4);

		g.fill(-8, -8, w + 8, h + 8, 0xF0050008);

		if (age < 1800) { // glowing eyes snap open in the dark
			float open = Math.clamp((age - 600) / 250f, 0f, 1f);
			for (int side = -1; side <= 1; side += 2) {
				for (int i = -30; i <= 30; i++) {
					int tall = (int) ((1 - Math.abs(i) / 30f) * 11 * open) + 1;
					int x = cx + side * 55 + i, y = cy - side * i / 5;
					g.fill(x, y - tall, x + 1, y + tall / 2, accent);
					if (Math.abs(i) < 4) g.fill(x, y - tall / 2, x + 1, y + tall / 4, 0xFFFFFFFF);
				}
			}
			text(g, "...", cx, cy + 40, 2, 0xFFFFFFFF);
		} else if (age < 3600) { // charge up: speed lines and orbiting donuts
			float p = (age - 1800) / 1800f;
			lines(g, age, cx, cy, accent);
			for (int i = 0; i < 10; i++) {
				double a = i * Math.PI / 5 + p * p * 14;
				float d = h * 0.55f * (1 - p) + 30;
				Effects.donut(g, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d, 22, (float) a);
			}
			Effects.donut(g, cx, cy, 20 + 60 * p, p * 12);
			text(g, player + " HAS UNLEASHED...", cx, h - h / 5, 1.5f, 0xFFFFFFFF);
		} else if (age < 5200) { // attack name slams in on a slanted banner
			float p = Math.clamp((age - 3600) / 250f, 0f, 1f);
			lines(g, age, cx, cy, 0xFFFFFFFF);
			for (int y = -34; y < 34; y++) {
				int shift = (int) ((1 - p) * w) - y;
				g.fill(shift - 40, cy + y, shift + w + 40, cy + y + 1, Math.abs(y) > 28 ? accent : 0xFF12000F);
			}
			Font font = Minecraft.getInstance().font;
			float fit = Math.min(4f, w * 0.9f / Math.max(1, font.width(c.attackName)));
			text(g, "究極奥義", cx, cy - 52, 2, accent);
			text(g, c.attackName, cx, cy, fit * (1 + (1 - p) * 2), 0xFFFFFFFF);
		} else if (age < 5600) { // impact frames
			boolean white = age / 100 % 2 == 0;
			g.fill(-8, -8, w + 8, h + 8, white ? 0xFFFFFFFF : 0xFF000000);
			lines(g, age, cx, cy, white ? 0xFF000000 : 0xFFFFFFFF);
			Effects.donut(g, cx, cy, h * 0.3f + (age - 5200), age / 60f);
		} else { // reveal: sunburst, giant donut, shockwaves, the amount
			long t = age - 5600;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(t / 2500f);
			for (int i = 0; i < 12; i++) {
				g.pose().rotate((float) Math.PI / 6);
				for (int d = 30; d < w; d += 8) g.fill(d, -d / 16, d + 8, d / 16, (accent & 0x00FFFFFF) | 0x38000000);
			}
			g.pose().popMatrix();

			for (int ring = 0; ring < 3; ring++) {
				float r = (t - ring * 250) * 0.35f;
				if (r <= 0 || r > w) continue;
				for (int i = 0; i < 90; i++) {
					int x = cx + (int) (Math.cos(i * Math.PI / 45) * r), y = cy + (int) (Math.sin(i * Math.PI / 45) * r);
					g.fill(x - 2, y - 2, x + 2, y + 2, 0xCCFFFFFF);
				}
			}

			Random random = new Random(7); // same seed every frame so sparks keep their paths
			for (int i = 0; i < 80; i++) {
				double a = random.nextDouble() * Math.PI * 2;
				float d = (t * (0.05f + random.nextFloat() * 0.2f)) % (w / 2f + 40);
				int x = cx + (int) (Math.cos(a) * d), y = cy + (int) (Math.sin(a) * d);
				g.fill(x, y, x + 3, y + 3, i % 2 == 0 ? accent : 0xFFFFFFFF);
			}

			Effects.donut(g, cx, cy - h / 10f, h * 0.42f, t / 900f);
			float slam = 1 + Math.max(0, 1 - t / 300f) * 3;
			text(g, "+" + amount, cx, cy + h / 5, 4 * slam, accent);
			text(g, "FROM " + player, cx, cy + h / 5 + 30, 1.5f, 0xFFFFFFFF);
		}
		g.pose().popMatrix();

		// cinema bars and a way out
		int bar = (int) (h / 9 * Math.clamp(Math.min(age, LENGTH - age) / 300f, 0f, 1f));
		g.fill(0, 0, w, bar, 0xFF000000);
		g.fill(0, h - bar, w, h, 0xFF000000);
		g.drawString(Minecraft.getInstance().font, "/nnskip", 4, 4, 0xFF777777);
		return played;
	}

	private static void lines(GuiGraphics g, long age, int cx, int cy, int color) {
		Random random = new Random(age / 60);
		for (int i = 0; i < 60; i++) {
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().rotate(random.nextFloat() * 6.283f);
			int from = 70 + random.nextInt(90);
			g.fill(from, 0, from + cx * 2, 1 + random.nextInt(2), color);
			g.pose().popMatrix();
		}
	}

	private static void text(GuiGraphics g, String text, int x, int y, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(scale, scale);
		g.drawCenteredString(Minecraft.getInstance().font, text, 0, -4, color);
		g.pose().popMatrix();
	}
}
