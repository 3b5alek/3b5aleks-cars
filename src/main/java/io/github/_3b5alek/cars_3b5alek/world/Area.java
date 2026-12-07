package io.github._3b5alek.cars_3b5alek.world;

/** A rectangle of columns, edges included. */
public record Area(int minX, int minZ, int maxX, int maxZ) {
    public Area grow(int by) {
        return new Area(this.minX - by, this.minZ - by, this.maxX + by, this.maxZ + by);
    }

    public boolean contains(double x, double z) {
        return x >= this.minX && x <= this.maxX + 1 && z >= this.minZ && z <= this.maxZ + 1;
    }

    public boolean intersects(Area other) {
        return this.maxX >= other.minX && this.minX <= other.maxX && this.maxZ >= other.minZ
                && this.minZ <= other.maxZ;
    }

    public Area include(Area other) {
        return new Area(Math.min(this.minX, other.minX), Math.min(this.minZ, other.minZ),
                Math.max(this.maxX, other.maxX), Math.max(this.maxZ, other.maxZ));
    }
}
