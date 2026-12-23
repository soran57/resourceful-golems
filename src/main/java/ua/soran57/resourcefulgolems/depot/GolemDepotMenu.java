package ua.soran57.resourcefulgolems.depot;

import net.minecraft.network.chat.Component;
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

public class GolemDepotMenu extends MachineMenu<GolemDepotBlockEntity> {
    public GolemDepotMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(GolemDepotBlockEntity.TOTAL_SLOTS),
                new SimpleContainerData(MachineBlockEntity.COMMON_DATA + GolemDepotBlockEntity.EXTRA_DATA), null);
    }

    public GolemDepotMenu(int containerId, Inventory inventory, Container container, ContainerData data, @Nullable GolemDepotBlockEntity depot) {
        super(ModRegistries.GOLEM_DEPOT_MENU.get(), containerId, inventory, container, GolemDepotBlockEntity.TOTAL_SLOTS, data,
                GolemDepotBlockEntity.EXTRA_DATA, depot);
        for (int i = 0; i < GolemDepotBlockEntity.OUTPUT_SLOTS; i++) {
            this.addSlot(new OutputSlot(container, i, 8 + i % 3 * 18, 36 + i / 3 * 18));
        }
        for (int i = 0; i < GolemDepotBlockEntity.UPGRADE_SLOTS; i++) {
            this.addSlot(new UpgradeSlot(container, GolemDepotBlockEntity.OUTPUT_SLOTS + i, i,
                    GolemDepotBlockEntity.OUTPUT_SLOTS, GolemDepotBlockEntity.TOTAL_SLOTS, GolemDepotBlockEntity.UPGRADES, this::getMaxUpgrades));
        }
        this.addPlayerInventory(inventory, 8, 126);
    }

    @Override
    protected boolean machineButton(GolemDepotBlockEntity depot, Player player, int id) {
        GolemType type = golemType(id);
        if (type == null) return false;
        if (!depot.releaseOccupantAt(golemIndex(id), type)) {
            player.sendOverlayMessage(Component.translatable("message.resourcefulgolems.depot_no_exit"));
        }
        return true;
    }

    @Override
    public int getEnergyCapacity() { return 0; }
    public int getOccupants() { return this.extra(0); }
    public int getMaxOccupants() { return Math.max(1, this.extra(1)); }
    public int getMaxUpgrades() { return Math.max(1, this.extra(3)); }
    public int getRodBoost() { return this.extra(4); }

    private int packed(int index) {
        return index < 0 || index >= GolemDepotBlockEntity.MAX_SYNCED_OCCUPANTS ? -1 : this.extra(GolemDepotBlockEntity.DATA_HEADER + index);
    }

    public @Nullable GolemType getOccupantType(int index) {
        int packed = this.packed(index);
        return packed < 0 ? null : GolemType.byOrdinal(packed & 0xFF);
    }

    public int getOccupantProgress(int index) {
        int packed = this.packed(index);
        return packed < 0 ? 0 : Math.clamp(packed >>> 8, 0, 100);
    }
}
