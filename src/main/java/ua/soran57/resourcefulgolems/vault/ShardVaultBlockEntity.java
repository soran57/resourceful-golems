package ua.soran57.resourcefulgolems.vault;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class ShardVaultBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CAPACITY = 32_768;
    private static final String TAG = "shards";

    public final VaultStorage storage = new VaultStorage(this::setChanged);

    public ShardVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.SHARD_VAULT_BE.get(), pos, state);
    }

    public int comparatorSignal() {
        int fullest = this.storage.fullest();
        return fullest == 0 ? 0 : 1 + fullest * 14 / CAPACITY;
    }

    public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override public Component getDisplayName() { return this.getBlockState().getBlock().getName(); }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ShardVaultMenu(containerId, inventory, this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.storage.load(input.read(TAG, VaultContents.CODEC).orElse(VaultContents.EMPTY).counts());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(TAG, VaultContents.CODEC, VaultContents.of(this.storage.counts()));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.storage.load(components.getOrDefault(ModRegistries.VAULT_CONTENTS.get(), VaultContents.EMPTY).counts());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        VaultContents contents = VaultContents.of(this.storage.counts());
        if (!contents.isEmpty()) components.set(ModRegistries.VAULT_CONTENTS.get(), contents);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(TAG);
    }
}
