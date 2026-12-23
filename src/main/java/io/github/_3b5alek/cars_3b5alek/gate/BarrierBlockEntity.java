package io.github._3b5alek.cars_3b5alek.gate;

import io.github._3b5alek.cars_3b5alek.money.Coins;
import io.github._3b5alek.cars_3b5alek.registry.ModBlockEntities;
import io.github._3b5alek.cars_3b5alek.vehicle.CarEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The box of a barrier: whom it opens for, the toll, and the coins it has taken. */
public class BarrierBlockEntity extends BlockEntity {
    private static final int LOOK_EVERY = 4;
    private static final int LINGER = 30;
    /** What was paid for is good for one drive through, within this many ticks. */
    private static final int PASS_TICKS = 1200;
    /** How close a driver must be before the toll is taken from a car standing still or going slowly. */
    private static final double TOLL_REACH = 7;
    private static final int MOST_TAKINGS = 1_000_000;

    /** Paid: until when, and on which side of the arm the payer was. */
    private record Pass(long until, boolean front) {
    }

    private GateAccess access = GateAccess.NOBODY;
    private int toll;
    private int takings;
    /** Not saved: after leaving the game for the menu between paying and driving through, you pay again. */
    private final Map<UUID, Pass> passes = new HashMap<>();
    private long openUntil;

    /** Client only: how far up the arm is, from 0 to 1. */
    private float raised = -1;
    private float raisedBefore;

    public BarrierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BARRIER.get(), pos, state);
    }

    public GateAccess access() {
        return access;
    }

    void setAccess(GateAccess access) {
        this.access = access;
        this.setChanged();
    }

    public int toll() {
        return toll;
    }

    public int takings() {
        return takings;
    }

    /** The owner sets the toll to as many coins as they hold; anyone else pays it. */
    void useCoins(Player player, ItemStack held) {
        if (access.isOwner(player)) {
            toll = held.getCount();
            this.setChanged();
            player.sendOverlayMessage(GateAccess.text("toll_set", toll));
        } else if (toll == 0) {
            player.sendOverlayMessage(GateAccess.text("no_toll"));
        } else {
            charge(player, player.position());
        }
    }

    /** The owner takes the coins out, or by sneaking ends the toll; anyone else is told what it costs. */
    void useHand(Player player) {
        if (!access.isOwner(player)) {
            player.sendOverlayMessage(toll > 0 ? GateAccess.text("toll", toll) : GateAccess.text("owner_only"));
        } else if (player.isSecondaryUseActive()) {
            toll = 0;
            this.setChanged();
            player.sendOverlayMessage(GateAccess.text("toll_off"));
        } else if (takings > 0) {
            int coins = takings;
            takings = 0;
            this.setChanged();
            Coins.give(player, coins);
            player.sendOverlayMessage(GateAccess.text("collected", coins));
        } else {
            player.sendOverlayMessage(GateAccess.text("barrier_status", toll, access.keys().size()));
        }
    }

    private boolean inFront(Vec3 at) {
        Direction along = getBlockState().getValue(BarrierBlock.FACING).getClockWise();
        Vec3 from = at.subtract(Vec3.atCenterOf(getBlockPos()));
        return from.x * along.getStepX() + from.z * along.getStepZ() > 0;
    }

    /** Takes the toll once for the next drive through. False if the player cannot pay. */
    private boolean charge(Player player, Vec3 at) {
        if (passes.containsKey(player.getUUID())) {
            return true;
        }
        if (!player.hasInfiniteMaterials()) {
            if (!Coins.take(player, toll)) {
                player.sendOverlayMessage(GateAccess.text("too_few", toll, Coins.count(player)));
                return false;
            }
            takings = Math.min(MOST_TAKINGS, takings + toll);
            this.setChanged();
        }
        passes.put(player.getUUID(), new Pass(this.level.getGameTime() + PASS_TICKS, inFront(at)));
        player.sendOverlayMessage(GateAccess.text("paid", toll));
        return true;
    }

    /** Whether this driver is heading through the opening and close enough to pay now. */
    private static boolean drivingUp(CarEntity car, AABB opening) {
        Vec3 motion = car.getDeltaMovement();
        double speed = motion.horizontalDistance();
        // Standing: the way the car points. Moving: the way it goes, which may be backwards.
        Vec3 way = speed < 0.05 ? Vec3.directionFromRotation(0, car.getYRot()) : new Vec3(motion.x / speed, 0, motion.z / speed);
        return GateAccess.crosses(car.position(), way.scale(Math.max(TOLL_REACH, speed * (LOOK_EVERY + 10))),
                opening.inflate(0, 1.5, 0));
    }

    void tick(Level level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % LOOK_EVERY != 0) {
            return;
        }
        long now = level.getGameTime();
        AABB opening = BarrierBlock.opening(pos, state.getValue(BarrierBlock.FACING));
        boolean open = state.getValue(BarrierBlock.OPEN);
        boolean wanted = level.hasNeighborSignal(pos) || open && GateAccess.occupied(level, opening);
        passes.entrySet().removeIf(pass -> pass.getValue().until() < now);
        for (Player player : level.players()) {
            wanted |= opensFor(player, opening);
        }
        if (wanted) {
            openUntil = now + LINGER;
        }
        boolean up = now < openUntil;
        if (up != open) {
            ((BarrierBlock) state.getBlock()).setOpen(level, pos, state, up);
            level.playSound(null, pos, up ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                    SoundSource.BLOCKS, 0.7F, 0.7F);
        }
    }

    private boolean opensFor(Player player, AABB opening) {
        boolean coming = GateAccess.coming(player, opening, 5, LOOK_EVERY + 10);
        Vec3 at = player.getRootVehicle().position();
        Pass pass = passes.get(player.getUUID());
        if (pass != null && inFront(at) != pass.front()) {
            // Through: the next time costs again.
            passes.remove(player.getUUID());
            return false;
        }
        if (!coming) {
            return false;
        }
        if (pass != null || access.isOwner(player) || access.opensFor(player)) {
            return true;
        }
        return toll > 0 && player.getVehicle() instanceof CarEntity car && car.getDriver() == player
                && drivingUp(car, opening) && charge(player, at);
    }

    /** The arm takes about half a second to swing. */
    void swing(BlockState state) {
        float goal = state.getValue(BarrierBlock.OPEN) ? 1 : 0;
        raised = raised < 0 ? goal : raised;
        raisedBefore = raised;
        raised += Mth.clamp(goal - raised, -0.1F, 0.1F);
    }

    public float raised(float partialTicks) {
        return raised < 0 ? getBlockState().getValue(BarrierBlock.OPEN) ? 1 : 0 : Mth.lerp(partialTicks, raisedBefore, raised);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Access", GateAccess.CODEC, access);
        output.putInt("Toll", toll);
        output.putInt("Takings", takings);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        access = input.read("Access", GateAccess.CODEC).orElse(GateAccess.NOBODY);
        toll = Math.max(0, input.getIntOr("Toll", 0));
        takings = Math.clamp(input.getIntOr("Takings", 0), 0, MOST_TAKINGS);
    }

    /** The coins in it fall out, however it comes down. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null && !this.level.isClientSide()) {
            Coins.drop(this.level, pos.getX(), pos.getY(), pos.getZ(), takings);
            takings = 0;
        }
    }
}
