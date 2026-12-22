package com.nezo.notifs;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.sounds.SoundEvents;

/** Big payment effects. Over $100M: black hole. Over $5M: slot machine. $1M+: donut rain. */
class Effects {
	private enum Kind { NONE, RAIN, SLOTS, HOLE, CUTSCENE }

	private Kind kind = Kind.NONE;
	private long start;
	private String amount = "";
	private int stopped;
	private String player = "";

	void stop() {
		kind = Kind.NONE;
	}

	void start(Money money) {
		Config c = NezosNotifs.config;
		double v = money.value();
		Kind next = c.cutscene && v >= Config.amount(c.cutsceneAt) ? Kind.CUTSCENE
				: c.blackHole && v >= Config.amount(c.holeAt) ? Kind.HOLE
				: c.slots && v >= Config.amount(c.slotsAt) ? Kind.SLOTS
				: c.rain && v >= Config.amount(c.rainAt) ? Kind.RAIN : Kind.NONE;
		// a smaller payment never cuts off a bigger effect
		if (next == Kind.NONE || (next.ordinal() < kind.ordinal() && age() < length())) return;
		kind = next;
		start = System.currentTimeMillis();
		amount = money.amount();
		stopped = 0;
		player = money.player();
		if (kind == Kind.HOLE) NezosNotifs.sound(SoundEvents.END_PORTAL_SPAWN, 0.8f, 0.8f);
	}

	private long age() {
		return System.currentTimeMillis() - start;
	}

	private long length() {
		return kind == Kind.CUTSCENE ? Cutscene.LENGTH : kind == Kind.HOLE ? 6000 : kind == Kind.SLOTS ? 4500 : 3000;
	}

	void render(GuiGraphics g) {
		long age = age();
		if (kind == Kind.NONE || age >= length()) return;
		if (kind == Kind.CUTSCENE) {
			// stopped counts which cutscene sounds have played
			stopped = Cutscene.render(g, age, stopped, player, amount);
		} else if (kind == Kind.RAIN) rain(g, age);
		else if (kind == Kind.SLOTS) slots(g, age);
		else hole(g, age);
	}

	static void donut(GuiGraphics g, float x, float y, float size, float angle) {
		int s = Math.round(size);
		if (s < 1) return;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate(angle);
		g.blit(RenderPipelines.GUI_TEXTURED, NezosNotifs.DONUT, -s / 2, -s / 2, 0f, 0f, s, s, 128, 128, 128, 128);
		g.pose().popMatrix();
	}

	private void rain(GuiGraphics g, long age) {
		int w = g.guiWidth(), h = g.guiHeight();
		int gold = Config.color(NezosNotifs.config.bigColor) & 0x00FFFFFF;
		float fade = Math.min(1f, (3000 - age) / 800f);
		for (int i = 0; i < 8; i++) {
			int color = ((int) (100 * fade * (8 - i) / 8) << 24) | gold;
			int in = i * 2;
			g.fill(in, in, w - in, in + 2, color);
			g.fill(in, h - in - 2, w - in, h - in, color);
			g.fill(in, in + 2, in + 2, h - in - 2, color);
			g.fill(w - in - 2, in + 2, w - in, h - in - 2, color);
		}
		for (int i = 0; i < 24; i++) {
			float y = (age - i * 70) * (h + 40) / 1600f - 20;
			int x = 10 + i * 17 % 36;
			if (age >= i * 70 && y < h + 20) donut(g, i % 2 == 0 ? x : w - x, y, 8 + i % 3 * 3, age / 200f + i);
		}
	}

	private void slots(GuiGraphics g, long age) {
		Font font = Minecraft.getInstance().font;
		int mid = g.guiWidth() / 2, left = mid - 66;
		// drops in from above, leaves the same way
		float t = Math.clamp(Math.min(age, 4500 - age) / 300f, 0f, 1f);
		int top = Math.round(-90 + 96 * t);
		int gold = Config.color(NezosNotifs.config.bigColor);

		g.fill(left - 3, top - 3, left + 135, top + 69, gold);
		g.fill(left, top, left + 132, top + 66, 0xFF7A1020);
		for (int i = 0; i < 11; i++) { // chasing lights
			int color = (i + age / 120) % 2 == 0 ? 0xFFFFF3A0 : 0xFF8A6A10;
			g.fill(left + 4 + i * 12, top + 3, left + 8 + i * 12, top + 7, color);
		}

		int done = 0;
		for (int reel = 0; reel < 3; reel++) {
			int x = left + 6 + reel * 42, y = top + 11;
			long stopAt = 1400 + reel * 500L;
			g.fill(x, y, x + 36, y + 36, 0xFFF4F4F4);
			g.enableScissor(x, y, x + 36, y + 36);
			if (age >= stopAt) {
				done++;
				donut(g, x + 18, y + 18, 30, 0);
			} else {
				int scroll = (int) ((age / 3 + reel * 29) % 36);
				for (int k = -1; k <= 1; k++) {
					long symbol = (age / 108 + reel + k + 3) % 3;
					int cy = y + 18 + k * 36 + scroll;
					if (symbol == 0) donut(g, x + 18, cy, 30, 0);
					else g.drawCenteredString(font, symbol == 1 ? "$$$" : "777", x + 18, cy - 4, 0xFFC02030);
				}
			}
			g.disableScissor();
		}
		if (done > stopped) {
			stopped = done;
			NezosNotifs.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.8f + done * 0.3f, 1f);
			if (done == 3) NezosNotifs.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
		}
		String text = done == 3 ? "JACKPOT! +" + amount : "Spinning...";
		g.drawCenteredString(font, text, mid, top + 53, done == 3 && age / 200 % 2 == 0 ? gold : 0xFFFFFFFF);
	}

	private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.sqrt(r * r - dy * dy);
			g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
		}
	}

	private void hole(GuiGraphics g, long age) {
		int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
		float grow = Math.clamp(Math.min(age / 1200f, (6000 - age) / 600f), 0f, 1f);
		float time = age / 1000f;
		int r = Math.round(h * 0.17f * grow);

		g.fill(0, 0, w, h, (int) (170 * grow) << 24);
		for (int i = 6; i >= 1; i--) disc(g, cx, cy, r + i * 4, 0x228A3CFF); // purple glow

		// accretion disk: far half behind the hole, near half in front
		ring(g, cx, cy, r, time, grow, false);
		disc(g, cx, cy, r + 2, 0xFFFFB347);
		disc(g, cx, cy, r, 0xFF000000);
		ring(g, cx, cy, r, time, grow, true);

		for (int i = 0; i < 18; i++) { // donuts spiralling in
			float p = (time * 0.5f + i / 18f) % 1f;
			float dist = r + (1 - p) * w * 0.45f;
			double a = i * 2.4 + p * p * 7;
			donut(g, cx + (float) Math.cos(a) * dist, cy + (float) Math.sin(a) * dist * 0.6f,
					18 * (1 - p * 0.8f) * grow, (float) a * 3);
		}
		if (grow > 0.5f) {
			g.drawCenteredString(Minecraft.getInstance().font, "+" + amount, cx, cy + r + 34, 0xFFFFD75E);
		}
	}

	private static void ring(GuiGraphics g, int cx, int cy, int r, float time, float grow, boolean front) {
		for (int i = 0; i < 360; i++) {
			float lane = 1.25f + (i * 37 % 100) / 90f;
			double a = i * 0.618 * Math.PI * 2 + time * 4 / lane;
			if (Math.sin(a) > 0 != front) continue;
			int x = cx + (int) (Math.cos(a) * r * lane * 1.3);
			int y = cy + (int) (Math.sin(a) * r * lane * 0.32 + Math.cos(a) * r * 0.12);
			int color = lane < 1.6f ? 0xFFFFF1C1 : lane < 2f ? 0xFFFF9A3C : 0xFFB04CFF;
			if (grow > 0) g.fill(x, y, x + 3, y + 2, color);
		}
	}
}
