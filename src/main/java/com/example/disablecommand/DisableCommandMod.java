package com.example.disablecommand;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import com.mojang.brigadier.CommandDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.loader.api.FabricLoader;

public class DisableCommandMod implements ModInitializer {
	public static final String MOD_ID = "disablecommand";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// Stop loudly (instead of silently leaving a command enabled) if command removal cannot work.
		CommandRemover.selfTest();

		Path configFile = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".txt");

		// The server builds its command tree at start-up and again on every /reload, and this event fires each
		// time, so the config file is re-read on /reload. The extra phase makes this run after every other mod
		// has added its commands, which lets the config disable commands that come from other mods as well.
		Identifier lastPhase = Identifier.fromNamespaceAndPath(MOD_ID, "last");
		CommandRegistrationCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, lastPhase);
		CommandRegistrationCallback.EVENT.register(lastPhase,
				(dispatcher, registryAccess, environment) -> disableConfiguredCommands(configFile, dispatcher));
	}

	private static <S> void disableConfiguredCommands(Path configFile, CommandDispatcher<S> dispatcher) {
		List<String> names;
		try {
			DisabledCommandsConfig.createIfMissing(configFile);
			names = DisabledCommandsConfig.load(configFile,
					problem -> LOGGER.warn("{}: {}", configFile.getFileName(), problem));
		} catch (IOException e) {
			LOGGER.error("Could not read {} - NO commands are being disabled.", configFile, e);
			return;
		}

		if (names.isEmpty()) {
			LOGGER.info("No commands are listed in {}, so nothing is disabled.", configFile);
			return;
		}

		CommandRemover.Result result = CommandRemover.remove(dispatcher, names);

		if (!result.removed().isEmpty()) {
			LOGGER.info("Disabled commands: /{}", String.join(", /", result.removed()));
		}
		for (String name : result.missing()) {
			LOGGER.warn("Cannot disable /{}: no command with that name is registered (names are case-sensitive).", name);
		}
	}
}
