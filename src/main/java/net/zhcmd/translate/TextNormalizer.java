package net.zhcmd.translate;

import java.text.Normalizer;
import java.util.Locale;

public final class TextNormalizer {

	private static final String[][] TYPOS = {
			{"风利", "锋利"},
			{"峰利", "锋利"},
			{"锋莉", "锋利"},
			{"风莉", "锋利"},
			{"付魔", "附魔"},
			{"付加", "附加"}
	};

	private TextNormalizer() {
	}

	public static boolean hasChinese(String text) {
		if (text == null) {
			return false;
		}
		return text.codePoints().anyMatch(cp ->
				(cp >= 0x4E00 && cp <= 0x9FFF)
						|| (cp >= 0x3400 && cp <= 0x4DBF)
						|| (cp >= 0xF900 && cp <= 0xFAFF));
	}

	public static String normalize(String raw) {
		if (raw == null) {
			return "";
		}
		String s = Normalizer.normalize(raw, Normalizer.Form.NFKC);
		s = s.toLowerCase(Locale.ROOT);
		StringBuilder out = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (Character.isWhitespace(c)) {
				out.append(' ');
			} else if (",.;:!?\"'()[]{}<>".indexOf(c) >= 0) {
				out.append(' ');
			} else if ("，。、；：！？“”‘’（）【】《》「」『』".indexOf(c) >= 0) {
				out.append(' ');
			} else {
				out.append(c);
			}
		}
		String result = out.toString().replaceAll(" +", " ").trim();

		result = result.replaceAll("(?<=[\\u4e00-\\u9fff]) +(?=[a-z0-9_])", "");
		result = result.replaceAll("(?<=[a-z0-9_]) +(?=[\\u4e00-\\u9fff])", "");
		for (String[] typo : TYPOS) {
			result = result.replace(typo[0], typo[1]);
		}
		return result;
	}

	public static String compact(String normalized) {
		return normalized.replace(" ", "");
	}
}
