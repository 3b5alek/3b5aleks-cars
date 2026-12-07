package io.github._3b5alek.cars_3b5alek.world;

import java.util.List;

/**
 * Where a village will stand, as far as roads care.
 *
 * @param buildings parts a road must never touch
 * @param paths the village's own streets, where a road may join
 */
public record Village(int x, int z, Area bounds, List<Area> buildings, List<Area> paths) {
}
