# Lowercase Commands (Fabric, client-side)

Type `/GAMEMODE CREATIVE` and it is sent as `/gamemode creative`. The command name and keywords
are corrected; player names, messages and other arguments keep their capitalization.
Works on any server, including vanilla and Paper.

## Supported versions
| Jar built with  | Loads on                       |
|-----------------|--------------------------------|
| `-Pmc=26.1`     | 26.1, 26.1.1, 26.1.2           |
| `-Pmc=26.2`     | 26.2                           |
| `-Pmc=26.3`     | 26.3                           |
| `-Pmc=26.4`     | 26.4, 26.4.x (test on 26.4.1)  |

## Build
- One version:  `./gradlew build -Pmc=26.2`   (jar in build/libs, use the one without -sources)
- All versions: `.\build-all.ps1`            (jars end up in dist/)

## Adding a new Minecraft version
1. Copy a file in `versions/` to e.g. `versions/26.5.properties`.
2. Fill in the Minecraft, Fabric API and Mod Menu versions (Mod Menu has a separate major
   version per Minecraft line) and the `mc_range`.
3. Add `26.5` to `$Targets` in build-all.ps1, then build and test.

## Mod Menu
If Mod Menu is installed, open it, select Lowercase Commands and click the config button to
toggle the mod. The setting is saved in config/lowercasecommands.json. Mod Menu is optional.
