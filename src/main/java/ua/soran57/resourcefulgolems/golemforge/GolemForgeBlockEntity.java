package ua.soran57.resourcefulgolems.golemforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemForgeBlockEntity extends BlockEntity {
    public static final int CAPACITY = 20_000;
    public static final int BOOST_COST = 1_000;

    private final PityCounter pity = new PityCounter();
    private @Nullable GolemType preferredA;
    private @Nullable GolemType preferredB;

    public final SimpleEnergyHandler energy = new SimpleEnergyHandler(CAPACITY, 400, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            GolemForgeBlockEntity.this.setChanged();
        }
    };

    public GolemForgeBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.GOLEM_FORGE_BE.get(), pos, state);
    }

    public PityCounter pity() {
        return this.pity;
    }

    public boolean consumeBoostEnergy() {
        if (this.energy.getAmountAsInt() >= BOOST_COST) {
            this.energy.set(this.energy.getAmountAsInt() - BOOST_COST);
            this.setChanged();
            return true;
        }
        return false;
    }

    public int getEnergyStored() {
        return this.energy.getAmountAsInt();
    }

    public @Nullable GolemType getPreferredA() { return this.preferredA; }
    public @Nullable GolemType getPreferredB() { return this.preferredB; }

    public void setPreferredPair(@Nullable GolemType a, @Nullable GolemType b) {
        this.preferredA = a;
        this.preferredB = b;
        this.setChanged();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy.deserialize(input.childOrEmpty("energy"));
        this.pity.load(input);
        String a = input.getStringOr("pref_a", "");
        String b = input.getStringOr("pref_b", "");
        this.preferredA = a.isEmpty() ? null : GolemType.findById(a);
        this.preferredB = b.isEmpty() ? null : GolemType.findById(b);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.energy.serialize(output.child("energy"));
        this.pity.save(output);
        if (this.preferredA != null) output.putString("pref_a", this.preferredA.id());
        if (this.preferredB != null) output.putString("pref_b", this.preferredB.id());
    }
}
