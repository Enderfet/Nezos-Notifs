package com.nezo.notifs;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns a chat line into a money event. Edit the patterns here if DonutSMP changes its wording. */
public record Money(String source, String detail, String amount, double value) {
	private static final String AMOUNT = "(\\$\\s?[\\d,]+(?:\\.\\d+)?\\s?[KkMmBbTt]?)";
	private static final String NAME = "(\\.?\\w{1,16})";

	// Each pattern must match the WHOLE line, so players can't fake one by typing it in chat.
	private static final Pattern SELL = Pattern.compile("\\+?" + AMOUNT);
	private static final Pattern PAY = Pattern.compile(NAME + " (?:payed|paid) you " + AMOUNT + "\\.?");
	private static final Pattern AUCTION = Pattern.compile(NAME + " bought your (.+) for " + AMOUNT + "\\.?");

	public static Money parse(String line) {
		String text = line.replaceAll("§.", "").trim();
		Matcher m;
		if ((m = SELL.matcher(text)).matches()) return of("SOLD", "/sell", m.group(1));
		if ((m = PAY.matcher(text)).matches()) return of("PAYMENT", "from " + m.group(1), m.group(2));
		if ((m = AUCTION.matcher(text)).matches()) return of("AUCTION SALE", m.group(1) + " bought " + m.group(2), m.group(3));
		return null;
	}

	private static Money of(String source, String detail, String amount) {
		String number = amount.replaceAll("[$,\\s]", "").toUpperCase();
		double scale = 1;
		int suffix = "KMBT".indexOf(number.charAt(number.length() - 1));
		if (suffix >= 0) {
			scale = Math.pow(1000, suffix + 1);
			number = number.substring(0, number.length() - 1);
		}
		try {
			return new Money(source, detail, amount, Double.parseDouble(number) * scale);
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
