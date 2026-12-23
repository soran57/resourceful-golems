package ua.soran57.resourcefulgolems.energy;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class EnergyCellMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final @Nullable EnergyCellBlockEntity cell;

    public EnergyCellMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainerData(6), null);
    }

    public EnergyCellMenu(int containerId, Inventory inventory, ContainerData data, @Nullable EnergyCellBlockEntity cell) {
        super(ModRegistries.ENERGY_CELL_MENU.get(), containerId);
        checkContainerDataCount(data, 6);
        this.data = data;
        this.cell = cell;
        this.addStandardInventorySlots(inventory, 8, 126);
        this.addDataSlots(data);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && this.cell != null) {
            this.cell.togglePushOutput();
            return true;
        }
        return false;
    }

    public int getEnergy() {
        return (this.data.get(0) & 0xFFFF) | ((this.data.get(1) & 0xFFFF) << 16);
    }

    public int getEnergyCapacity() {
        int cap = (this.data.get(2) & 0xFFFF) | ((this.data.get(3) & 0xFFFF) << 16);
        return Math.max(1, cap);
    }

    public boolean isPushOutput() {
        return this.data.get(4) != 0;
    }

    public int getDeltaPerTick() {
        return this.data.get(5);
    }

    @Override
    public boolean stillValid(Player player) {
        return this.cell == null || Container.stillValidBlockEntity(this.cell, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
