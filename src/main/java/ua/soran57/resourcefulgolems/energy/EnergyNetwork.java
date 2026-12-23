package ua.soran57.resourcefulgolems.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public final class EnergyNetwork {
    public static final int MAX_CONDUITS = 1024;
    private static final int LIFETIME = 100;
    public static final int DRY_AFTER = 30;

    public static final class Index {
        private final Map<BlockPos, EnergyNetwork> byConduit = new HashMap<>();
    }

    private record Outlet(BlockPos machine, BlockCapabilityCache<EnergyHandler, @Nullable Direction> energy) {}

    private final Set<BlockPos> conduits = new HashSet<>();
    private final List<Outlet> outlets = new ArrayList<>();
    private final long expires;
    private boolean forgotten;
    private boolean busy;
    private int first;
    private long fed = -DRY_AFTER;
    private boolean lit;

    private EnergyNetwork(ServerLevel level, BlockPos start) {
        this.expires = level.getGameTime() + LIFETIME;
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        this.conduits.add(start);
        while (!open.isEmpty()) {
            BlockPos conduit = open.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = conduit.relative(direction);
                if (this.conduits.contains(next) || !level.isLoaded(next)) continue;
                if (isConduit(level, next)) {
                    if (this.conduits.size() < MAX_CONDUITS) {
                        this.conduits.add(next);
                        open.add(next);
                    }
                } else if (level.getCapability(Capabilities.Energy.BLOCK, next, direction.getOpposite()) != null) {
                    this.outlets.add(new Outlet(next, BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level, next,
                            direction.getOpposite(), () -> !this.forgotten, () -> {})));
                }
            }
        }
    }

    private static boolean isConduit(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModRegistries.ENERGY_CONDUIT.get());
    }

    private static EnergyNetwork at(ServerLevel level, BlockPos conduit) {
        Map<BlockPos, EnergyNetwork> known = level.getData(ModRegistries.ENERGY_NETWORKS).byConduit;
        EnergyNetwork network = known.get(conduit);
        if (network != null && level.getGameTime() < network.expires) return network;
        if (network != null) network.forget(known);
        EnergyNetwork explored = new EnergyNetwork(level, conduit.immutable());
        if (network != null) explored.fed = network.fed;
        for (BlockPos pos : explored.conduits) {
            EnergyNetwork before = known.get(pos);
            if (before != null) before.forget(known);
            known.put(pos, explored);
        }
        return explored;
    }

    private void forget(Map<BlockPos, EnergyNetwork> known) {
        this.forgotten = true;
        for (BlockPos pos : this.conduits) known.remove(pos, this);
    }

    private void feed(ServerLevel level) {
        this.fed = level.getGameTime();
        if (this.lit) return;
        this.lit = true;
        for (BlockPos pos : this.conduits) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof EnergyConduitBlock && !state.getValue(EnergyConduitBlock.POWERED)) {
                level.setBlock(pos, state.setValue(EnergyConduitBlock.POWERED, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, state.getBlock(), DRY_AFTER);
            }
        }
    }

    static boolean isFed(ServerLevel level, BlockPos conduit) {
        EnergyNetwork network = at(level, conduit);
        boolean live = level.getGameTime() - network.fed < DRY_AFTER;
        if (!live) network.lit = false;
        return live;
    }

    static void changed(ServerLevel level, BlockPos conduit) {
        Map<BlockPos, EnergyNetwork> known = level.getData(ModRegistries.ENERGY_NETWORKS).byConduit;
        if (known.isEmpty()) return;
        EnergyNetwork here = known.get(conduit);
        if (here != null) here.forget(known);
        for (Direction direction : Direction.values()) {
            EnergyNetwork beside = known.get(conduit.relative(direction));
            if (beside != null) beside.forget(known);
        }
    }

    public static int pushFrom(ServerLevel level, BlockPos origin, EnergyHandler source, int limit, boolean skipStorage) {
        int left = Math.min(limit, source.getAmountAsInt());
        if (left <= 0) return 0;
        int moved = 0;
        List<EnergyNetwork> networks = new ArrayList<>(2);
        for (Direction direction : Direction.values()) {
            BlockPos next = origin.relative(direction);
            if (!level.isLoaded(next)) continue;
            if (isConduit(level, next)) {
                EnergyNetwork network = at(level, next);
                if (!networks.contains(network)) networks.add(network);
            } else if (moved < left && !(skipStorage && isStorage(level, next))) {
                moved += move(source, level.getCapability(Capabilities.Energy.BLOCK, next, direction.getOpposite()), left - moved);
            }
        }
        for (EnergyNetwork network : networks) {
            network.feed(level);
            if (moved >= left) continue;
            moved += network.pushFrom(level, source, left - moved, skipStorage);
        }
        return moved;
    }

    private int pushFrom(ServerLevel level, EnergyHandler source, int limit, boolean skipStorage) {
        if (this.busy || this.forgotten || this.outlets.isEmpty()) return 0;
        this.busy = true;
        try {
            int moved = 0;
            int start = this.nextStart();
            for (int i = 0; i < this.outlets.size() && moved < limit; i++) {
                Outlet outlet = this.outlets.get((start + i) % this.outlets.size());
                EnergyHandler target = outlet.energy.getCapability();
                if (target == null || target == source || skipStorage && isStorage(level, outlet.machine)) continue;
                moved += move(source, target, limit - moved);
            }
            return moved;
        } finally {
            this.busy = false;
        }
    }

    private int nextStart() {
        this.first = (this.first + 1) % this.outlets.size();
        return this.first;
    }

    private static boolean isStorage(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModRegistries.ENERGY_CELL.get());
    }

    private static int move(EnergyHandler source, @Nullable EnergyHandler target, int limit) {
        if (target == null || target == source) return 0;
        try (Transaction transaction = Transaction.open(null)) {
            int moved = EnergyHandlerUtil.move(source, target, limit, transaction);
            if (moved > 0) transaction.commit();
            return moved;
        }
    }

    public record Inlet(ServerLevel level, BlockPos conduit, @Nullable Direction side) implements EnergyHandler {
        private static final int LIMIT = 10_000;

        @Override public long getAmountAsLong() { return 0; }
        @Override public long getCapacityAsLong() { return LIMIT; }
        @Override public int extract(int amount, TransactionContext transaction) { return 0; }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (amount <= 0 || !this.level.isLoaded(this.conduit) || !isConduit(this.level, this.conduit)) return 0;
            BlockPos giver = this.side == null ? null : this.conduit.relative(this.side);
            EnergyNetwork network = at(this.level, this.conduit);
            network.feed(this.level);
            return network.insert(Math.min(amount, LIMIT), giver, transaction);
        }
    }

    private int insert(int amount, @Nullable BlockPos giver, TransactionContext transaction) {
        if (this.busy || this.forgotten || this.outlets.isEmpty()) return 0;
        this.busy = true;
        try {
            int given = 0;
            int start = this.nextStart();
            for (int i = 0; i < this.outlets.size() && given < amount; i++) {
                Outlet outlet = this.outlets.get((start + i) % this.outlets.size());
                EnergyHandler target = outlet.machine.equals(giver) ? null : outlet.energy.getCapability();
                if (target != null) given += target.insert(amount - given, transaction);
            }
            return given;
        } finally {
            this.busy = false;
        }
    }
}
