package com.example.disablecommand;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Reads the list of commands to disable from a plain text file: one command per line. */
final class DisabledCommandsConfig {
	/** What a newly created config file contains. It lists no commands: the admin chooses them. */
	static final List<String> DEFAULT_LINES = List.of(
			"# Disable Command - the commands to disable on this server.",
			"#",
			"# Write one command per line, WITHOUT the leading slash.",
			"# Blank lines, and everything after a # sign, are ignored.",
			"#",
			"# Example: a line containing only the word below disables /gamemode for everyone.",
			"#   gamemode",
			"#",
			"# Notes:",
			"#  - Only whole commands can be disabled (\"gamemode\", not \"gamemode creative\").",
			"#  - Aliases go too: disabling \"teleport\" also disables \"tp\".",
			"#  - Operators, the server console, command blocks and functions are all affected.",
			"#  - Command names are case-sensitive.",
			"#",
			"# Apply changes with /reload (in game or in the server console), or restart the server.",
			"");

	private DisabledCommandsConfig() {
	}

	/** Creates the file, with the explanation above and no commands listed, if it does not exist yet. */
	static void createIfMissing(Path file) throws IOException {
		if (Files.exists(file)) {
			return;
		}

		Files.createDirectories(file.toAbsolutePath().getParent());

		try {
			Files.writeString(file, String.join(System.lineSeparator(), DEFAULT_LINES),
					StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
		} catch (FileAlreadyExistsException ignored) {
			// Created by someone else in the meantime - that is fine.
		}
	}

	static List<String> load(Path file, Consumer<String> warn) throws IOException {
		// Decoding by hand means odd bytes (e.g. a file saved in a legacy encoding) are replaced, not fatal.
		String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
		return parse(text.lines().toList(), warn);
	}

	static List<String> parse(List<String> lines, Consumer<String> warn) {
		Set<String> names = new LinkedHashSet<>();

		for (int i = 0; i < lines.size(); i++) {
			String line = lines.get(i);

			if (i == 0 && line.startsWith("\uFEFF")) {
				line = line.substring(1); // UTF-8 byte order mark added by some Windows editors
			}

			int comment = line.indexOf('#');
			if (comment >= 0) {
				line = line.substring(0, comment);
			}

			line = line.strip();
			if (line.startsWith("/")) {
				line = line.substring(1).strip();
			}
			if (line.isEmpty()) {
				continue;
			}

			if (line.chars().anyMatch(Character::isWhitespace)) {
				warn.accept("line " + (i + 1) + " ignored (\"" + line + "\"): only whole commands, written as a single word, can be disabled.");
				continue;
			}

			names.add(line);
		}

		return List.copyOf(names);
	}
}
