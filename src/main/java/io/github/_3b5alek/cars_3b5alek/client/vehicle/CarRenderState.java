package io.github._3b5alek.cars_3b5alek.client.vehicle;

import io.github._3b5alek.cars_3b5alek.vehicle.CarBody;
import io.github._3b5alek.cars_3b5alek.vehicle.CarBuild;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** What the renderer remembers about one car for one frame. */
public class CarRenderState extends EntityRenderState {
    public float yRot;
    /** The lean on a slope: radians nose up, and how far the middle is lowered. */
    public float pitch;
    public float drop;
    /** How far the wheels have rolled, in blocks, and the front wheels' angle in degrees. */
    public double rolled;
    public float steer;
    /** Which end hangs on a tow truck's hook: 1 the front, -1 the back, 0 neither. */
    public int lifted;
    /** How far the front doors are open, 0 to 1. */
    public float door;
    public boolean lights;
    /** The paint shop's colour (0 for the factory paint), the CarEntity signal bits, and whether blinkers are lit now. */
    public int paint;
    public int signals;
    public boolean blink;
    /** How strongly the headlight beams show in the air: 0 by day, up to 1 at night or in rain. */
    public float beam;
    /** The wiper blades: 0 parked, 1 at the far end of their sweep. */
    public float wipe;
    public CarBuild build = CarBuild.basic(CarBody.ROADSTER);
    String plate = "";
}
