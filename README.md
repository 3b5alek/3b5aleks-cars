# 3b5alek's Cars

A transport mod for NeoForge (Minecraft 26.3): 34 vehicles built from parts, roads, and a fuel industry to run them.

- **Vehicles:** scooters, bikes, city cars, SUVs, off-roaders, supercars, a police car and a semi tractor with a tank trailer. Better engines, gearboxes, turbos, spoilers and light panels change how each one drives.
- **Garage Workbench:** put a frame and parts in, and the car is assembled on the floor beside it. Drive a car back in to swap its parts.
- **Paint Shop:** 16 dye colours for every vehicle.
- **Roads:** asphalt, curbs, sidewalks, painted lines, street lamps and signs you write yourself.
- **Fuel:** pump oil and lava, refine them, store fuel in tanks of any size, and move it by pipe or by tanker.
- **World add-on (optional):** highways, village streets and building lots in newly made land.

This is an early test version. Expect bugs and changes.

## Install

You need Minecraft 26.3 and NeoForge 26.3.0.119 or newer. Put `cars_3b5alek-<version>.jar` in the `mods` folder; add `cars_3b5alek_world-<version>.jar` for the generated roads. On a server, the server and every player need the same files.

## Keys while driving

| Key | What it does |
|---|---|
| W / S / A / D | Go, reverse, steer |
| Space | Brake |
| H | Headlights |
| B | Horn |
| Z / X | Left / right indicator |
| C | Hazard lights |
| G | Hitch or unhitch the trailer (semi tractor) |
| V | Change seat |
| E | Car screen |
| Left Shift | Get out |

All of the mod's own keys can be changed in Options > Controls.

## Build it yourself

Needs JDK 25.

```powershell
.\gradlew.bat build
```

```powershell
.\gradlew.bat runClient
```

The project holds two mods: `cars_3b5alek`, which works on its own, and the add-on `cars_3b5alek_world` (`src/world`), which needs it. `build` puts both jars in `build/libs`. The scripts in `tools` made the models and textures; several need drawings that are not part of this repository.

## License

All Rights Reserved: you may read the code here, but not reuse or redistribute it without permission. The project was started from the NeoForge MDK template files, which are MIT licensed (see `TEMPLATE_LICENSE.txt`).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
