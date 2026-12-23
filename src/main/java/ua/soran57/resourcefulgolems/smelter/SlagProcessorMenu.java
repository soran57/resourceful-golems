package ua.soran57.resourcefulgolems.smelter;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineMenu;
import ua.soran57.resourcefulgolems.machine.UpgradeSlot;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class SlagProcessorMenu extends MachineMenu<SlagProcessorBlockEntity> {
    public SlagProcessorMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(SlagProcessorBlockEntity.SLOTS), new SimpleContainerData(MachineBlockEntity.COMMON_DATA), null);
    }

    public SlagProcessorMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable SlagProcessorBlockEntity proc) {
        super(ModRegistries.SLAG_PROCESSOR_MENU.get(), containerId, inventory, container, SlagProcessorBlockEntity.SLOTS, data, 0, proc);
        this.addSlot(new InputSlot(container, SlagProcessorBlockEntity.INPUT, 41, 52, stack -> stack.is(ModRegistries.GOLEM_SLAG.get())));
        for (int i = 0; i < 4; i++) {
            this.addSlot(new OutputSlot(container, 1 + i, 101 + i % 2 * 18, 43 + i / 2 * 18));
        }
        this.addSlot(new UpgradeSlot(container, SlagProcessorBlockEntity.UPGRADE, SlagProcessorBlockEntity.UPGRADES));
        this.addPlayerInventory(inventory, 8, 126);
    }

    @Override
    public int getEnergyCapacity() { return SlagProcessorBlockEntity.CAPACITY; }
}
