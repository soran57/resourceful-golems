package ua.soran57.resourcefulgolems.foundry;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineMenu;
import ua.soran57.resourcefulgolems.machine.UpgradeSlot;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class FoundryMenu extends MachineMenu<FoundryControllerBlockEntity> {
    public static final int HEIGHT = 208;
    public static final int BUTTON_VOID_SLAG = BUTTON_CUSTOM;

    public FoundryMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(FoundryControllerBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.COMMON_DATA + FoundryControllerBlockEntity.EXTRA_DATA), null);
    }

    public FoundryMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable FoundryControllerBlockEntity foundry) {
        super(ModRegistries.FOUNDRY_MENU.get(), containerId, inventory, container, FoundryControllerBlockEntity.SLOTS, data,
                FoundryControllerBlockEntity.EXTRA_DATA, foundry);
        for (int i = 0; i < FoundryControllerBlockEntity.INPUT_SLOTS; i++) {
            this.addSlot(new InputSlot(container, i, 8 + i * 18, 22, stack -> GolemType.byShardOrBlock(stack) != null));
        }
        for (int i = 0; i < FoundryControllerBlockEntity.OUTPUT_SLOTS; i++) {
            this.addSlot(new OutputSlot(container, FoundryControllerBlockEntity.INPUT_SLOTS + i, 8 + i % 9 * 18, 58 + i / 9 * 18));
        }
        for (int i = 0; i < FoundryControllerBlockEntity.UPGRADE_SLOTS; i++) {
            this.addSlot(new UpgradeSlot(container, FoundryControllerBlockEntity.UPGRADE_START + i, i,
                    FoundryControllerBlockEntity.UPGRADE_START, FoundryControllerBlockEntity.SLOTS, FoundryControllerBlockEntity.UPGRADES, () -> Integer.MAX_VALUE));
        }
        this.addPlayerInventory(inventory, 8, HEIGHT - 82);
    }

    @Override
    protected boolean machineButton(FoundryControllerBlockEntity foundry, Player player, int id) {
        if (id != BUTTON_VOID_SLAG) return false;
        foundry.toggleVoidSlag();
        return true;
    }

    @Override
    public int getEnergyCapacity() { return FoundryControllerBlockEntity.CAPACITY; }
    public boolean isVoidSlag() { return this.extra(0) != 0; }
    public boolean isGreat() { return this.extra(1) != 0; }
}
