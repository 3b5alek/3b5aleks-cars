"""The vans, buses and trucks, taken out of the game on 2026-12-10 and planned for a later version.

Their drawings are still in design/drafts/v4/big.py. To bring them back, append these to VEHICLES
in vehicles.py (at the end, so saved cars keep their numbers) and run export-vehicles.py.
"""
from vehicles import VAN, TRUCK  # noqa: F401

LATER = [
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
