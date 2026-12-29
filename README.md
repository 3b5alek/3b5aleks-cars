# 3b5alek's Cars

A transport mod for NeoForge (Minecraft 26.3): 33 vehicles built from parts, roads, and a fuel industry to run them.

- **Vehicles:** scooters, bikes, city cars, SUVs, off-roaders, supercars, a police car with a working siren, a semi tractor with a tank trailer and a tow truck that moves any car. Better engines, gearboxes, turbos, spoilers and light panels change how each one drives.
- **Garage Workbench:** put a frame and parts in, and the car is assembled on the floor beside it. Drive a car back in to swap its parts.
- **Paint Shop:** 16 dye colours for every vehicle.
- **Car keys:** fit a key to a car and nobody else can drive, open or damage it, though a tow truck can still move it. Copies for friends.
- **Roads:** asphalt, curbs, sidewalks, painted lines, street lamps, traffic lights, and signs you write yourself.
- **Traffic lights:** they change by themselves and count down the seconds. Use one with an empty hand to set its whole crossing: green times, by hand, blinking yellow or off.
- **Races:** flag posts make a finish line and checkpoints, with a lap timer and best laps.
- **Garage doors and barriers:** use your car key on one once, and it opens whenever you come near with that key. A barrier can also ask a toll in coins.
- **Car dealer:** buy and sell cars and parts at a dealer desk, and earn coins with its jobs: bring parts, or a tanker of fuel to a far station.
- **Radio:** put a music disc in your car, and everyone near hears it.
- **Tyres:** wet roads, snow and ice are slippery, snow wheels hold on, and tyres wear with the distance until you change them.
- **Fuel:** pump oil and lava, refine them, store fuel in tanks of any size, and move it by pipe or by tanker.
- **World add-on (optional):** highways, village streets, building lots, and working fuel stations beside the highways, in newly made land.

Works together with [3b5alek's Trains](https://github.com/3b5alek/3b5aleks-trains): with both installed the trains are built from this mod's parts and run on its fuel.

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
| N | Siren (police car) |
| G | Hitch or unhitch: the trailer (semi tractor), or a car (tow truck) |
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
