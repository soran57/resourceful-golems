package ua.soran57.resourcefulgolems.vault;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class ShardVaultMenu extends AbstractContainerMenu {
    public static final int HEIGHT = 208;
    public static final int BUTTON_STORE_ALL = 0;
    public static final int BUTTON_STORE_CARRIED = 1;
    public static final int BUTTON_STORE_ONE = 2;
    private static final int BUTTON_TAKE = 8;
    private static final int TYPES = GolemType.values().length;

    private final @Nullable ShardVaultBlockEntity vault;
    private final ContainerData data;

    public ShardVaultMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, null, new SimpleContainerData(2 * TYPES));
    }

    ShardVaultMenu(int containerId, Inventory inventory, ShardVaultBlockEntity vault) {
        this(containerId, inventory, vault, new ContainerData() {
            @Override
            public int get(int index) {
                int count = vault.storage.count(GolemType.values()[index / 2]);
                return index % 2 == 0 ? count & 0xFFFF : count >>> 16;
            }

            @Override public void set(int index, int value) {}
            @Override public int getCount() { return 2 * TYPES; }
        });
    }

    private ShardVaultMenu(int containerId, Inventory inventory, @Nullable ShardVaultBlockEntity vault, ContainerData data) {
        super(ModRegistries.SHARD_VAULT_MENU.get(), containerId);
        this.vault = vault;
        this.data = data;
        this.addStandardInventorySlots(inventory, 8, HEIGHT - 82);
        this.addDataSlots(data);
    }

    public int count(GolemType type) {
        return this.data.get(2 * type.ordinal()) & 0xFFFF | (this.data.get(2 * type.ordinal() + 1) & 0xFFFF) << 16;
    }

    public static int takeButton(GolemType type, boolean blocks, boolean intoInventory) {
        return BUTTON_TAKE + 4 * type.ordinal() + (blocks ? 1 : 0) + (intoInventory ? 2 : 0);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.vault == null) return false;
        VaultStorage storage = this.vault.storage;
        if (id == BUTTON_STORE_ALL) {
            for (Slot slot : this.slots) this.store(slot);
            return true;
        }
        ItemStack carried = this.getCarried();
        if (id == BUTTON_STORE_CARRIED || id == BUTTON_STORE_ONE) {
            return storage.store(carried, id == BUTTON_STORE_ONE ? 1 : carried.getCount()) > 0;
        }
        GolemType type = GolemType.byOrdinal(Math.floorDiv(id - BUTTON_TAKE, 4));
        if (type == null) return false;
        boolean blocks = (id - BUTTON_TAKE & 1) != 0;
        if ((id - BUTTON_TAKE & 2) == 0) {
            if (!carried.isEmpty()) return false;
            this.setCarried(storage.take(type, blocks));
            return true;
        }
        ItemStack taken = storage.take(type, blocks);
        if (taken.isEmpty()) return false;
        this.moveItemStackTo(taken, 0, this.slots.size(), true);
        storage.store(taken, taken.getCount());
        return true;
    }

    private boolean store(Slot slot) {
        ItemStack stack = slot.getItem();
        if (this.vault == null || this.vault.storage.store(stack, stack.getCount()) == 0) return false;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        this.store(this.slots.get(index));
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.vault == null || this.vault.stillValid(player);
    }
}
