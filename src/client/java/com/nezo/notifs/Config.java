package com.nezo.notifs;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Saved in config/nezosnotifs.json */
public class Config {
	public static class Entry {
		boolean enabled = true;
		String title, detail;

		Entry(String title, String detail) {
			this.title = title;
			this.detail = detail;
		}
	}

	int size = 100, seconds = 5, volume = 100;
	boolean leftSide = false, rain = true, slots = true, blackHole = true;
	String color = "4DFF88", bigColor = "FFC83D", background = "101418";
	Entry sell = new Entry("SOLD", "/sell");
	Entry pay = new Entry("PAYMENT", "from {player}");
	Entry auction = new Entry("AUCTION SALE", "{player} bought {item}");

	Entry entry(Money.Type type) {
		return switch (type) {
			case SELL -> sell;
			case PAY -> pay;
			case AUCTION -> auction;
		};
	}

	/** "RRGGBB" to a solid color; white while the text is still being typed. */
	static int color(String hex) {
		return hex.matches("[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(hex, 16) : 0xFFFFFFFF;
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("nezosnotifs.json");
	}

	static Config load() {
		try {
			Config loaded = GSON.fromJson(Files.readString(file()), Config.class);
			return loaded != null ? loaded : new Config();
		} catch (IOException | RuntimeException e) {
			return new Config();
		}
	}

	void save() {
		try {
			Files.writeString(file(), GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("Nezo'sNotifs could not save its settings: " + e);
		}
	}
}
