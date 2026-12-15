package net.zhcmd.translate;

import java.util.HashMap;
import java.util.Map;

public final class ChineseNumbers {

	private static final Map<Character, Integer> DIGITS = new HashMap<>();

	static {
		String chars = "零一二三四五六七八九";
		for (int i = 0; i < chars.length(); i++) {
			DIGITS.put(chars.charAt(i), i);
		}
		DIGITS.put('〇', 0);
		DIGITS.put('两', 2);
		DIGITS.put('俩', 2);
		DIGITS.put('仨', 3);
	}

	private ChineseNumbers() {
	}

	public static double parse(String text) {
		if (text == null || text.isEmpty()) {
			return Double.NaN;
		}
		if ("半".equals(text)) {
			return 0.5;
		}
		boolean ascii = true;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			if ((c < '0' || c > '9') && c != '.') {
				ascii = false;
				break;
			}
		}
		if (ascii) {
			try {
				return Double.parseDouble(text);
			} catch (NumberFormatException e) {
				return Double.NaN;
			}
		}

		long total = 0;
		long section = 0;
		long number = 0;
		boolean any = false;
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			Integer d = DIGITS.get(c);
			if (d != null) {
				number = d;
				any = true;
				continue;
			}
			long unit = switch (c) {
				case '十' -> 10L;
				case '百' -> 100L;
				case '千' -> 1000L;
				case '万' -> 10_000L;
				case '亿' -> 100_000_000L;
				default -> 0L;
			};
			if (unit == 0) {
				return Double.NaN;
			}
			any = true;
			if (unit >= 10_000L) {
				section = (section + number) * unit;
				total += section;
				section = 0;
			} else {
				if (number == 0) {
					number = 1;
				}
				section += number * unit;
			}
			number = 0;
		}
		if (!any) {
			return Double.NaN;
		}
		return total + section + number;
	}
}
