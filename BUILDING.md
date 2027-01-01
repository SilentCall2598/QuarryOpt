# Building QuarryOpt

## Setup

1. Install **JDK 25** and set `JAVA_HOME` to its installation folder.
2. Create a `libs` folder in the project root. Copy [Extra Utilities 2](https://www.curseforge.com/minecraft/mc-mods/extra-utilities) 1.9.9 into it using the exact path `libs/extrautils2-1.12-1.9.9.jar`.

The first build needs an internet connection. Gradle downloads any missing Java 8 and 21 toolchains automatically. The mod runs on Java 8.

## Build

Run the command for your system from the project root.

| System | Command |
| --- | --- |
| Windows (PowerShell) | `.\gradlew.bat build` |
| Linux or macOS | `./gradlew build` |

## Install

Copy **`build/libs/quarryopt-1.1.0.jar`** to your `mods` folder. The `-dev.jar` is for development only.

See the [README](README.md#installation) for required mods.
