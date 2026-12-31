# Uranium for Minecraft 1.20.1 and 1.21.1

> [!NOTE]
> Unofficial backports of [zogey/Uranium](https://github.com/zogey/Uranium), which is made for Minecraft 26.4.1. All credit for Uranium goes to its team. Please don't report problems with these versions to them.

| Minecraft | Loader | Folder |
|---|---|---|
| 1.20.1 | Forge 47 | [uranium-1.20.1](uranium-1.20.1) |
| 1.21.1 | NeoForge 21.1 | [uranium-1.21.1](uranium-1.21.1) |
| 1.20.1 and 1.21.1 | Fabric, with Fabric API | [uranium-fabric](uranium-fabric), which only holds what differs from the two above |

[CHANGES.md](CHANGES.md) explains what is different from the original. Our version for Minecraft 26.4.1 is on the branch [nightly](https://github.com/sheeno123/Uranium/tree/nightly).

**Distant land and Uranium's own shaders are off when you start for the first time.** Turn them on in the video settings.

## What it works with

Made to run beside Embeddium or Sodium, and Oculus or Iris. Distant land is also drawn inside shader packs. Tried with MakeUp Ultra Fast, Complementary Unbound and Eclipse.

## Build

The scripts are for Windows and PowerShell.

- **Forge 1.20.1:** Gradle 8.8 and a JDK 17 in `JAVA_HOME`, in `uranium-1.20.1`: `gradle build`. The jar to use is the one that ends in `-all.jar`.
- **NeoForge 1.21.1:** `uranium-1.21.1\build.ps1` with a JDK 21 in `JAVA_HOME`. It compiles against NeoForge 21.1.262 as the CurseForge app installs it, so that has to be installed.
- **Fabric:** `uranium-fabric\build.ps1 -Gradle <path to gradle.bat>` with Gradle 8.8 and a JDK 21. It needs the two other folders beside it.

`selftest.ps1` in each folder starts the real game with a second mod that checks the first one. It needs the same version installed with the CurseForge app.

## License

[LGPL-3.0-only](LICENSE), like Uranium. What comes from others is in [NOTICE.md](NOTICE.md).
