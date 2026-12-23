package ua.soran57.resourcefulgolems.energy;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineMenu;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
import ua.soran57.resourcefulgolems.smelter.ShardSmelting;

public class GolemGeneratorMenu extends MachineMenu<GolemGeneratorBlockEntity> {
    public GolemGeneratorMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(GolemGeneratorBlockEntity.SLOTS), new SimpleContainerData(MachineBlockEntity.COMMON_DATA), null);
    }

    public GolemGeneratorMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable GolemGeneratorBlockEntity generator) {
        super(ModRegistries.GOLEM_GENERATOR_MENU.get(), containerId, inventory, container, GolemGeneratorBlockEntity.SLOTS, data, 0, generator);
        this.addSlot(new InputSlot(container, GolemGeneratorBlockEntity.FUEL, 80, 56, stack -> ShardSmelting.isFuel(inventory.player.level(), stack)));
        this.addPlayerInventory(inventory, 8, 126);
    }

    @Override
    public float progress() { return super.progress(); }

    @Override
    public boolean hasAutoEject() { return false; }

    public boolean isBurning() { return this.progress() > 0.0F; }

    @Override
    public int getEnergyCapacity() { return GolemGeneratorBlockEntity.CAPACITY; }
}
