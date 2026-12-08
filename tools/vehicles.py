"""
Every vehicle after the first five, in the order the game numbers them: only ever add at the end,
or cars already in a world turn into other vehicles.

Read by export-vehicles.py (models, icons, CarBody.java, stats) and make-car-recipes.py.

(id = drawing function, name, drawing module, category, top speed, pull, fuel use, boot levels,
 rows of nine slots per level)
"""
MOTORBIKE, SMALL, FAST, OFFROAD, VAN, TRUCK = "MOTORBIKE", "SMALL", "FAST", "OFFROAD", "VAN_AND_BUS", "TRUCK"

VEHICLES = [
    ("scooter", "Scooter", "others", MOTORBIKE, 0.70, 1.10, 0.35, 0, 1),
    ("street_bike", "Street Bike", "others", MOTORBIKE, 1.03, 1.35, 0.50, 0, 1),
    ("sport_bike", "Sport Bike", "others", MOTORBIKE, 1.18, 1.60, 0.65, 0, 1),
    ("chopper", "Chopper", "others", MOTORBIKE, 1.00, 1.05, 0.60, 0, 1),
    ("dirt_bike", "Dirt Bike", "others", MOTORBIKE, 0.95, 1.45, 0.50, 0, 1),
    ("touring_bike", "Touring Bike", "others", MOTORBIKE, 1.06, 1.10, 0.60, 1, 1),
    ("quad", "Quad Bike", "others", MOTORBIKE, 0.85, 1.20, 0.55, 1, 1),
    ("electric_bike", "Electric Bike", "others", MOTORBIKE, 1.00, 1.55, 0.25, 0, 1),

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
    ("electric_sports", "Electric Sports Car", "road", FAST, 1.18, 1.60, 0.40, 2, 1),

    ("compact_suv", "Compact SUV", "road", OFFROAD, 0.98, 0.95, 1.05, 3, 1),
    ("large_suv", "Large SUV", "road", OFFROAD, 0.98, 0.85, 1.30, 3, 2),
    ("jeep", "Jeep", "road", OFFROAD, 0.92, 1.05, 1.20, 2, 1),
    ("pickup", "Pickup", "road", OFFROAD, 0.95, 0.90, 1.20, 3, 1),
    ("double_cab", "Double-Cab Pickup", "road", OFFROAD, 0.95, 0.85, 1.30, 3, 1),
    ("buggy", "Buggy", "road", OFFROAD, 1.03, 1.40, 0.80, 1, 1),
    ("monster", "Monster Truck", "road", OFFROAD, 0.90, 1.10, 2.00, 1, 1),
    ("safari", "Safari Truck", "road", OFFROAD, 0.88, 0.80, 1.35, 3, 2),

    ("small_van", "Small Van", "big", VAN, 0.90, 0.85, 1.00, 3, 1),
    ("cargo_van", "Cargo Van", "big", VAN, 0.86, 0.75, 1.20, 3, 2),
    ("camper", "Camper Van", "big", VAN, 0.82, 0.70, 1.30, 3, 2),
    ("ambulance", "Ambulance", "big", VAN, 1.06, 0.95, 1.30, 2, 1),
    ("ice_cream", "Ice Cream Van", "big", VAN, 0.70, 0.70, 1.15, 2, 1),
    ("minibus", "Minibus", "big", VAN, 0.85, 0.70, 1.30, 2, 1),
    ("school_bus", "School Bus", "big", VAN, 0.72, 0.50, 1.60, 2, 1),
    ("city_bus", "City Bus", "big", VAN, 0.75, 0.55, 1.65, 1, 1),
    ("coach", "Coach", "big", VAN, 0.95, 0.55, 1.70, 3, 2),
    ("double_decker", "Double-Decker Bus", "big", VAN, 0.68, 0.45, 1.80, 1, 1),

    ("box_truck", "Box Truck", "big", TRUCK, 0.78, 0.55, 1.60, 3, 2),
    ("flatbed", "Flatbed Truck", "big", TRUCK, 0.78, 0.58, 1.55, 3, 2),
    ("dump_truck", "Dump Truck", "big", TRUCK, 0.70, 0.50, 1.80, 3, 2),
    ("tanker", "Tanker", "big", TRUCK, 0.74, 0.50, 1.75, 1, 1),
    ("fire_truck", "Fire Truck", "big", TRUCK, 0.92, 0.65, 1.80, 3, 1),
    ("tow_truck", "Tow Truck", "big", TRUCK, 0.80, 0.60, 1.55, 2, 1),
    ("garbage_truck", "Garbage Truck", "big", TRUCK, 0.62, 0.45, 1.70, 3, 2),
    ("cement_mixer", "Cement Mixer", "big", TRUCK, 0.62, 0.42, 1.90, 1, 1),
    ("tractor", "Tractor", "big", TRUCK, 0.45, 0.70, 1.10, 1, 1),
    ("semi_tractor", "Semi Tractor", "big", TRUCK, 0.85, 0.55, 1.70, 2, 1),
]
# The two trailers are drawn but wait for towing, which does not exist yet.
