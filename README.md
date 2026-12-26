# Disable Command

A **server-side** Fabric mod for **Minecraft Java Edition 1.21.11** that disables the commands you list in a text file.
Players do not need to install anything.

A disabled command is removed from the server's command tree. It stops working for everyone (operators, the server
console, command blocks and functions) and disappears from tab-completion. Players who try it get the normal
"Unknown or incomplete command" message.

## Requirements

- To build: **JDK 25**. Fabric's Gradle plugin (Loom) needs it to run. The mod itself is compiled for Java 21.
- To run: a Fabric server for Minecraft 1.21.11 on Java 21 or newer, plus Fabric API.

## Build

    ./gradlew build            (Windows: gradlew.bat build)

The mod is `build/libs/disablecommand-1.0.0.jar` (ignore the `-sources` jar).

No JDK 25? Push this project to GitHub. The included workflow (`.github/workflows/build.yml`) builds it on every push and
attaches the jar as a downloadable artifact.

## Install

1. Set up a Fabric server for 1.21.11 and put the Fabric API jar in its `mods` folder.
2. Copy `disablecommand-1.0.0.jar` into `mods`.
3. Start the server once. It creates `config/disablecommand.txt`.
4. Add the commands to disable, one per line and without the slash, save the file, then run `/reload` (or restart).

## Config (`config/disablecommand.txt`)

    # lines starting with # are comments
    gamemode
    op

- One whole command per line (`gamemode`, not `gamemode creative`).
- Aliases go too: disabling `teleport` also disables `tp`.
- Names are case-sensitive. Commands added by other mods can be disabled as well.
- The server log lists what was disabled, and warns about names that do not exist.

## Try it locally

    ./gradlew runServer

Accept the EULA in `run/eula.txt`, start again, then edit `run/config/disablecommand.txt`.

## License

CC0-1.0 (inherited from the Fabric example mod template). Change it if you like.
