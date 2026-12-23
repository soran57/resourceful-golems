package ua.soran57.resourcefulgolems.golemforge;

import java.util.Optional;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.GolemStatueItem;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineMenu;
import ua.soran57.resourcefulgolems.machine.UpgradeSlot;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public class AutoForgeMenu extends MachineMenu<AutoForgeBlockEntity> {
    public AutoForgeMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(AutoForgeBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.COMMON_DATA + AutoForgeBlockEntity.EXTRA_DATA), null);
    }

    public AutoForgeMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable AutoForgeBlockEntity forge) {
        super(ModRegistries.AUTO_FORGE_MENU.get(), containerId, inventory, container, AutoForgeBlockEntity.SLOTS, data, AutoForgeBlockEntity.EXTRA_DATA, forge);
        this.addSlot(new InputSlot(container, AutoForgeBlockEntity.PARENT_A, 24, 52, stack -> stack.getItem() instanceof GolemStatueItem, 1));
        this.addSlot(new InputSlot(container, AutoForgeBlockEntity.PARENT_B, 48, 52, stack -> stack.getItem() instanceof GolemStatueItem, 1));
        this.addSlot(new InputSlot(container, AutoForgeBlockEntity.CATALYST, 72, 52, ForgeRecipe::isCatalyst));
        this.addSlot(new OutputSlot(container, AutoForgeBlockEntity.OUTPUT, 133, 52));
        this.addSlot(new UpgradeSlot(container, AutoForgeBlockEntity.UPGRADE, AutoForgeBlockEntity.UPGRADES));
        this.addPlayerInventory(inventory, 8, 126);
    }

    @Override
    public int getEnergyCapacity() { return AutoForgeBlockEntity.CAPACITY; }
    public int getChancePercent() { return this.extra(0); }

    public Optional<ForgeRecipe> recipe() {
        int number = this.extra(1);
        return number > 0 && number <= ForgeRecipe.all().size() ? Optional.of(ForgeRecipe.all().get(number - 1)) : Optional.empty();
    }
}
