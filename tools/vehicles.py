"""
Every vehicle after the first five, in the order the game numbers them (NUMBERS): only ever add at the
end, and put the number of one that is taken out in RETIRED, or cars already in a world turn into
other vehicles. RetiredVehicle.java says what the retired ones become.

Read by export-vehicles.py (models, icons, CarBody.java, stats) and make-car-recipes.py.

(id = drawing function, name, drawing module, category, top speed, pull, fuel use, boot levels,
 rows of nine slots per level)
"""
MOTORBIKE, SMALL, FAST, OFFROAD, VAN, TRUCK = "MOTORBIKE", "SMALL", "FAST", "OFFROAD", "VAN_AND_BUS", "TRUCK"

VEHICLES = [
    ("scooter", "Scooter", "others", MOTORBIKE, 0.70, 1.10, 0.35, 0, 1),
    ("street_bike", "Street Bike", "others", MOTORBIKE, 1.03, 1.35, 0.50, 0, 1),
    ("sport_bike", "Sport Bike", "others", MOTORBIKE, 1.18, 1.60, 0.65, 0, 1),
    ("dirt_bike", "Dirt Bike", "others", MOTORBIKE, 0.95, 1.45, 0.50, 0, 1),
    ("touring_bike", "Touring Bike", "others", MOTORBIKE, 1.06, 1.10, 0.60, 1, 1),
    ("quad", "Quad Bike", "others", MOTORBIKE, 0.85, 1.20, 0.55, 1, 1),

    ("city_mini", "City Mini", "road", SMALL, 0.85, 1.05, 0.70, 1, 1),
    ("hot_hatch", "Hot Hatch", "road", SMALL, 1.07, 1.20, 0.95, 2, 1),
    ("estate", "Estate", "road", SMALL, 0.98, 0.90, 1.05, 3, 1),
    ("taxi", "Taxi", "road", SMALL, 1.00, 0.95, 0.85, 3, 1),
    ("police", "Police Car", "road", SMALL, 1.13, 1.20, 1.10, 2, 1),

    ("muscle", "Muscle Car", "road", FAST, 1.15, 1.25, 1.45, 2, 1),
    ("grand_tourer", "Grand Tourer", "road", FAST, 1.17, 1.10, 1.20, 2, 1),
    ("supercar", "Supercar", "road", FAST, 1.24, 1.45, 1.30, 1, 1),
    # The very expensive one: the fastest, and it hardly drinks.
    ("hypercar", "Hypercar", "road", FAST, 1.36, 1.65, 0.45, 1, 1),
    ("rally", "Rally Car", "road", FAST, 1.12, 1.40, 1.15, 1, 1),
    ("drag", "Drag Car", "road", FAST, 1.27, 1.80, 1.90, 0, 1),
    ("formula", "Formula Car", "road", FAST, 1.30, 1.70, 1.40, 0, 1),

    ("compact_suv", "Compact SUV", "road", OFFROAD, 0.98, 0.95, 1.05, 3, 1),
    ("large_suv", "Large SUV", "road", OFFROAD, 0.98, 0.85, 1.30, 3, 2),
    ("jeep", "Jeep", "road", OFFROAD, 0.92, 1.05, 1.20, 2, 1),
    ("pickup", "Pickup", "road", OFFROAD, 0.95, 0.90, 1.20, 3, 1),
    ("double_cab", "Double-Cab Pickup", "road", OFFROAD, 0.95, 0.85, 1.30, 3, 1),
    ("buggy", "Buggy", "road", OFFROAD, 1.03, 1.40, 0.80, 1, 1),
    ("monster", "Monster Truck", "road", OFFROAD, 0.90, 1.10, 2.00, 1, 1),
    ("safari", "Safari Truck", "road", OFFROAD, 0.88, 0.80, 1.35, 3, 2),

    # Pulls the tank trailer (2026-12-10); no boot of its own.
    ("semi_tractor", "Semi Tractor", "big", TRUCK, 0.85, 0.55, 1.70, 0, 1),
    # Lifts one end of any car and pulls it (2026-12-23); no boot, its lockers are part of the drawing.
    ("tow_truck", "Tow Truck", "big", TRUCK, 0.80, 0.60, 1.55, 0, 1),
]
# The tank trailer is its own entity (TankTrailerEntity), not a vehicle here; the box trailer still waits.

# Numbers of vehicles that are gone (the two electric ones); worlds may still hold them.
RETIRED = {11, 24}
FIRST_FIVE = ("roadster", "hatchback", "sedan", "coupe", "classic")
NUMBERS = dict(zip([*FIRST_FIVE, *(v[0] for v in VEHICLES)],
                   (n for n in range(256) if n not in RETIRED)))
