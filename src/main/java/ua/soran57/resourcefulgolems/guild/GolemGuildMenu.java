package ua.soran57.resourcefulgolems.guild;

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

public class GolemGuildMenu extends MachineMenu<GolemGuildBlockEntity> {
    public static final int HEIGHT = 218;
    public static final int BUTTON_COMPACT = BUTTON_CUSTOM;

    public GolemGuildMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(GolemGuildBlockEntity.SLOTS),
                new SimpleContainerData(MachineBlockEntity.COMMON_DATA + GolemGuildBlockEntity.EXTRA_DATA), null);
    }

    public GolemGuildMenu(int id, Inventory inv, Container container, ContainerData data, @Nullable GolemGuildBlockEntity guild) {
        super(ModRegistries.GOLEM_GUILD_MENU.get(), id, inv, container, GolemGuildBlockEntity.SLOTS, data, GolemGuildBlockEntity.EXTRA_DATA, guild);
        for (int i = 0; i < GolemGuildBlockEntity.OUTPUT_SLOTS; i++) {
            this.addSlot(new OutputSlot(container, i, 8 + i % 9 * 18, 72 + i / 9 * 18));
        }
        for (int i = 0; i < GolemGuildBlockEntity.UPGRADE_SLOTS; i++) {
            this.addSlot(new UpgradeSlot(container, GolemGuildBlockEntity.OUTPUT_SLOTS + i, i,
                    GolemGuildBlockEntity.OUTPUT_SLOTS, GolemGuildBlockEntity.SLOTS, GolemGuildBlockEntity.UPGRADES, () -> Integer.MAX_VALUE));
        }
        this.addPlayerInventory(inv, 8, HEIGHT - 82);
    }

    @Override
    protected boolean machineButton(GolemGuildBlockEntity guild, Player player, int id) {
        if (id == BUTTON_COMPACT) {
            guild.toggleCompact();
            return true;
        }
        int index = golemIndex(id);
        GolemType type = golemType(id);
        return type != null && guild.extractGolemAt(index, type, player);
    }

    @Override
    public int getEnergyCapacity() { return GolemGuildBlockEntity.CAPACITY; }
    public int getGolemCount() { return this.extra(0); }
    public int getMaxGolems() { return Math.max(1, this.extra(1)); }
    public boolean isCompact() { return this.extra(2) != 0; }
    public int getRodBoost() { return this.extra(3); }

    public @Nullable GolemType getGolemAt(int index) {
        if (index < 0 || index >= GolemGuildBlockEntity.MAX_GOLEMS) return null;
        int golem = this.extra(GolemGuildBlockEntity.DATA_HEADER + index);
        return golem < 0 ? null : GolemType.byOrdinal(golem / 128);
    }

    public int getGolemProgress(int index) {
        return Math.max(0, this.extra(GolemGuildBlockEntity.DATA_HEADER + index)) % 128;
    }
}
