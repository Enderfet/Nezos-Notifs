package com.nezo.notifs;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a chat line into a money event. Edit the patterns here if DonutSMP changes its wording. */
public record Money(Type type, String player, String item, String amount, double value) {
	public enum Type { SELL, PAY, AUCTION }

	private static final String AMOUNT = "(\\$\\s?[\\d,]+(?:\\.\\d+)?\\s?[KkMmBbTt]?)";
	private static final String NAME = "(\\.?\\w{1,16})";

	// Each pattern must match the WHOLE line, so players can't fake one by typing it in chat.
	private static final Pattern SELL = Pattern.compile("\\+?" + AMOUNT);
	private static final Pattern PAY = Pattern.compile(NAME + " (?:payed|paid) you " + AMOUNT + "\\.?");
	private static final Pattern AUCTION = Pattern.compile(NAME + " bought your (.+) for " + AMOUNT + "\\.?");

	public static Money parse(String line) {
		String text = line.replaceAll("§.", "").trim();
		Matcher m;
		if ((m = SELL.matcher(text)).matches()) return of(Type.SELL, "", "", m.group(1));
		if ((m = PAY.matcher(text)).matches()) return of(Type.PAY, m.group(1), "", m.group(2));
		if ((m = AUCTION.matcher(text)).matches()) return of(Type.AUCTION, m.group(1), m.group(2), m.group(3));
		return null;
	}

	private static Money of(Type type, String player, String item, String amount) {
		String number = amount.replaceAll("[$,\\s]", "").toUpperCase();
		double scale = 1;
		int suffix = "KMBT".indexOf(number.charAt(number.length() - 1));
		if (suffix >= 0) {
			scale = Math.pow(1000, suffix + 1);
			number = number.substring(0, number.length() - 1);
		}
		try {
			return new Money(type, player, item, amount, Double.parseDouble(number) * scale);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
