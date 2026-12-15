package net.zhcmd.translate;

public record Translation(Kind kind, String command, String message, String configAction) {

	public enum Kind {

		COMMAND,

		HELP,

		INFO,

		POSITION,

		CLOCK,

		CLIMATE,

		FAIL,

		CONFIG
	}

	public static Translation command(String command) {
		return new Translation(Kind.COMMAND, command, "", "");
	}

	public static Translation commands(java.util.List<String> commands) {
		return new Translation(Kind.COMMAND, String.join("\n", commands), "", "");
	}

	public java.util.List<String> commandList() {
		return command.indexOf('\n') < 0
				? java.util.List.of(command)
				: java.util.Arrays.asList(command.split("\n"));
	}

	public static Translation command(String command, String note) {
		return new Translation(Kind.COMMAND, command, note, "");
	}

	public static Translation help(String message) {
		return new Translation(Kind.HELP, "", message, "");
	}

	public static Translation info(String message) {
		return new Translation(Kind.INFO, "", message, "");
	}

	public static Translation position() {
		return new Translation(Kind.POSITION, "", "", "");
	}

	public static Translation clock() {
		return new Translation(Kind.CLOCK, "", "", "");
	}

	public static Translation climate() {
		return new Translation(Kind.CLIMATE, "", "", "");
	}

	public static Translation fail(String message) {
		return new Translation(Kind.FAIL, "", message, "");
	}

	public static Translation config(String action) {
		return new Translation(Kind.CONFIG, "", "", action);
	}
}
