LEVEL 1 LOBBY PLUGIN - SOURCE PROJECT
Version: 1.1.0
Target: PaperMC 26.3 API (confirm exact host build/API availability)
Java: 25

FEATURES
- New players default to Level 1.
- Redstone Dust named LOBBY is placed in player inventory slot 17 (main inventory, top row, last slot).
- Clicking the special item teleports the player to the spawn of lobby-world (default: world).
- Item is removed when /level set <player> 2 or 3 is used.
- Special item cannot be dropped, moved, shift-clicked, dragged, swapped, or duplicated through normal inventory interactions.
- Item is removed from death drops and restored on respawn.
- Existing item in reserved slot is moved to an empty slot; if none exists, plugin does not overwrite it.
- Admin command: /level set <player> <1|2|3> (online players only).
- Player level data is saved in plugins/Level1Lobby/config.yml.

INSTALL
1. Build this source project using Java 25 and a compatible Gradle 9.x installation, or use the included GitHub Actions workflow.
2. Download the compiled JAR artifact.
3. Put the JAR in the server plugins folder and restart.

CONFIG (created on first start)
lobby-world: world
lobby-slot: 17

IMPORTANT
- This is a source project ZIP, not a compiled JAR.
- This Level 1 plugin currently stores level data in its own config.yml. It is not yet connected to future Level 2/Level 3 plugins; we will add a shared API/data contract when those are designed.
- Test on a backup/test server before using it on your main server.
