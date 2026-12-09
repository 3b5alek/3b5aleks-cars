package io.github._3b5alek.cars_3b5alek.fluid;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * One tank of one fluid, in millibuckets (1000 is a bucket). The machine itself changes it with
 * {@link #add} and {@link #remove}; other blocks and pipes only ever see a {@link #view}, which
 * says which way fluid may go.
 */
public class Tank extends FluidStacksResourceHandler {
    private final Predicate<Fluid> accepts;
    private final Runnable changed;

    public Tank(int capacity, Predicate<Fluid> accepts, Runnable changed) {
        super(1, capacity);
        this.accepts = accepts;
        this.changed = changed;
    }

    public int amount() {
        return getAmountAsInt(0);
    }

    public int capacity() {
        return this.capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public Fluid fluid() {
        return getResource(0).getFluid();
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return accepts.test(resource.getFluid());
    }

    @Override
    protected void onContentsChanged(int index, FluidStack previous) {
        changed.run();
    }

    /** Puts fluid in, returns how much fitted. */
    public int add(Fluid fluid, int amount) {
        try (Transaction transaction = Transaction.openRoot()) {
            int used = insert(0, FluidResource.of(fluid), amount, transaction);
            transaction.commit();
            return used;
        }
    }

    /** Takes fluid out, returns how much came. */
    public int remove(int amount) {
        FluidResource resource = getResource(0);
        if (resource.isEmpty()) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int taken = extract(0, resource, amount, transaction);
            transaction.commit();
            return taken;
        }
    }

    public void fill(Fluid fluid, int amount) {
        set(0, amount <= 0 ? FluidResource.EMPTY : FluidResource.of(fluid), Math.max(amount, 0));
    }

    /** What the outside sees: fluid may go in, out, or both. */
    public ResourceHandler<FluidResource> view(boolean in, boolean out) {
        return new View(this, in, out);
    }

    /** Hands out a tank's slot with only the allowed directions. */
    public static class View implements ResourceHandler<FluidResource> {
        private final ResourceHandler<FluidResource> tank;
        private final boolean in;
        private final boolean out;

        public View(ResourceHandler<FluidResource> tank, boolean in, boolean out) {
            this.tank = tank;
            this.in = in;
            this.out = out;
        }

        @Override
        public int size() {
            return tank.size();
        }

        @Override
        public FluidResource getResource(int index) {
            return tank.getResource(index);
        }

        @Override
        public long getAmountAsLong(int index) {
            return tank.getAmountAsLong(index);
        }

        @Override
        public long getCapacityAsLong(int index, FluidResource resource) {
            return tank.getCapacityAsLong(index, resource);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return tank.isValid(index, resource);
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return in ? tank.insert(index, resource, amount, transaction) : 0;
        }

        @Override
        public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return out ? tank.extract(index, resource, amount, transaction) : 0;
        }
    }

    /** Several tanks behind one door: slot n is tank n. The refinery's two inlets use it. */
    public static ResourceHandler<FluidResource> group(List<ResourceHandler<FluidResource>> parts) {
        return new ResourceHandler<>() {
            @Override
            public int size() {
                return parts.size();
            }

            @Override
            public FluidResource getResource(int index) {
                return parts.get(index).getResource(0);
            }

            @Override
            public long getAmountAsLong(int index) {
                return parts.get(index).getAmountAsLong(0);
            }

            @Override
            public long getCapacityAsLong(int index, FluidResource resource) {
                return parts.get(index).getCapacityAsLong(0, resource);
            }

            @Override
            public boolean isValid(int index, FluidResource resource) {
                return parts.get(index).isValid(0, resource);
            }

            @Override
            public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
                return parts.get(index).insert(0, resource, amount, transaction);
            }

            @Override
            public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
                return parts.get(index).extract(0, resource, amount, transaction);
            }
        };
    }
}
