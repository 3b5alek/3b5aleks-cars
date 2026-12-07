# 3b5alek's Cars

A transport mod for NeoForge (Minecraft 26.3): vehicles, highways, fuel and, later, trains.

- Mod ID: `cars_3b5alek`
- Needs JDK 25
- Plan and decisions: [PLAN.md](PLAN.md)
- Visual design: [DESIGN.md](DESIGN.md)

## Two mods

- `cars_3b5alek`: the car mod. Works on its own.
- `cars_3b5alek_world`: world generation add-on (`src/world`). Needs the car mod.

`build` makes both jars in `build/libs`. `runClient` and `runServer` load both; `runServerCarsOnly` loads only the car mod.

## Commands

```powershell
.\gradlew.bat build
```

```powershell
.\gradlew.bat runClient
```

## License

All Rights Reserved. The project was started from the NeoForge MDK template files, which are MIT licensed (see `TEMPLATE_LICENSE.txt`).
