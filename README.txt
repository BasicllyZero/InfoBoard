InfoBoard - Spigot/Paper 1.12.2

PROJECT CONTENTS
- pom.xml
- src/main/resources/plugin.yml
- src/main/resources/config.yml
- src/main/java/com/example/infoboard/InfoBoardPlugin.java

BUILDING
This project targets Java 8 bytecode and the Spigot 1.12.2 API.
Install a JDK and Apache Maven, open a terminal in this folder, and run:
    mvn package

The plugin jar will be created at:
    target/InfoBoard-1.0.jar

INSTALLING
1. Stop your Minecraft server.
2. Copy target/InfoBoard-1.0.jar into the server's plugins folder.
3. Start the server.
4. Edit plugins/InfoBoard/config.yml to customize the sidebar.
5. Restart the server after changing the configuration.

NOTES
- Compatible with Spigot and Paper 1.12.2.
- Kills and deaths are held in memory and reset on server restart.
- Up to 15 sidebar lines are supported.
- Placeholders: {server}, {name}, {health}, {world}, {online}, {max},
  {x}, {y}, {z}, {kills}, {deaths}.

