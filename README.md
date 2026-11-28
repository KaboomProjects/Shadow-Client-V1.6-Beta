# Shadow Client (Fabric, Minecraft 1.21.4)

Standalone Client-Mod mit Liquid-Glass-Menü.

## Bauen
- GitHub: Projekt pushen -> Tab **Actions** -> Artifact `ShadowClient` (fertige .jar).
- Lokal: `gradle build` (Gradle 8.12+, JDK 21) -> `build/libs/shadowclient-1.0.0.jar`.
- Release: Tag `v1.0.0` pushen -> die .jar hängt automatisch am GitHub-Release.

## Benutzen
- Menü: **Rechts-Shift** (in den Steuerungen unter "Shadow Client" änderbar) oder `/shadow`.
- Lyrics: `.lrc`-Dateien nach `.minecraft/shadowclient/lyrics/`. Im Menü Song wählen und **Start** genau mit dem Song drücken; Feintuning per Offset (`/shadow lyrics offset <ms>`).
- Pack Mixer: Packs als `.zip` in `resourcepacks/` legen, pro Kategorie ein Pack wählen, "ShadowMix.zip bauen", dann im Resource-Pack-Menü aktivieren.
- `/shadow alts` führt den Alt-Check aus.

## Andere Minecraft-Version
`gradle.properties` anpassen (minecraft_version, yarn_mappings, fabric_version) und `fabric.mod.json` (`minecraft`). Ab 1.21.5+ ändern sich einige GUI-APIs (DrawContext/KeyBinding), der Code muss dann angepasst werden.
