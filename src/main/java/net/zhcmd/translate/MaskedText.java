package net.zhcmd.translate;

final class MaskedText {

	final String text;
	private final boolean[] masked;

	MaskedText(String text) {
		this.text = text;
		this.masked = new boolean[text.length()];
	}

	boolean isFree(int start, int end) {
		if (start < 0 || end > masked.length || start >= end) {
			return false;
		}
		for (int i = start; i < end; i++) {
			if (masked[i]) {
				return false;
			}
		}
		return true;
	}

	void mask(int start, int end) {
		for (int i = Math.max(0, start); i < Math.min(masked.length, end); i++) {
			masked[i] = true;
		}
	}

	int indexOfFree(String needle) {
		return indexOfFree(needle, 0);
	}

	int indexOfFree(String needle, int from) {
		if (needle.isEmpty()) {
			return -1;
		}
		int at = text.indexOf(needle, from);
		while (at >= 0) {
			if (isFree(at, at + needle.length())) {
				return at;
			}
			at = text.indexOf(needle, at + 1);
		}
		return -1;
	}

	int firstMasked(int from) {
		for (int i = Math.max(0, from); i < masked.length; i++) {
			if (masked[i]) {
				return i;
			}
		}
		return text.length();
	}

	String leftovers() {
		StringBuilder b = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			b.append(masked[i] ? ' ' : text.charAt(i));
		}
		return b.toString().replaceAll(" +", " ").trim();
	}
}
