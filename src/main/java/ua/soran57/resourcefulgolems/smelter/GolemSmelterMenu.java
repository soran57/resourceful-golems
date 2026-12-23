package ua.soran57.resourcefulgolems.smelter;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineMenu;
import ua.soran57.resourcefulgolems.machine.UpgradeSlot;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class GolemSmelterMenu extends MachineMenu<GolemSmelterBlockEntity> {
    public GolemSmelterMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(GolemSmelterBlockEntity.SLOTS), new SimpleContainerData(MachineBlockEntity.COMMON_DATA), null);
    }

    public GolemSmelterMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable GolemSmelterBlockEntity smelter) {
        super(ModRegistries.GOLEM_SMELTER_MENU.get(), containerId, inventory, container, GolemSmelterBlockEntity.SLOTS, data, 0, smelter);
        this.addSlot(new InputSlot(container, GolemSmelterBlockEntity.INPUT, 34, 52, stack -> GolemType.byShardOrBlock(stack) != null));
        this.addSlot(new UpgradeSlot(container, GolemSmelterBlockEntity.UPGRADE, GolemSmelterBlockEntity.UPGRADES));
        this.addSlot(new OutputSlot(container, GolemSmelterBlockEntity.OUTPUT, 94, 52));
        this.addSlot(new OutputSlot(container, GolemSmelterBlockEntity.SLAG, 126, 52));
        this.addPlayerInventory(inventory, 8, 126);
    }

    @Override
    public int getEnergyCapacity() { return GolemSmelterBlockEntity.CAPACITY; }
}
