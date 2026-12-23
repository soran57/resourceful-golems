package ua.soran57.resourcefulgolems.machine;

import java.util.function.Predicate;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

public abstract class MachineMenu<M extends MachineBlockEntity> extends AbstractContainerMenu {
    public static final int BUTTON_EJECT = 0;
    public static final int BUTTON_REDSTONE = 1;
    public static final int BUTTON_SIDE_NEXT = 10;
    public static final int BUTTON_SIDE_BACK = 20;
    public static final int BUTTON_CUSTOM = 50;

    protected final Container container;
    protected final ContainerData data;
    protected final @Nullable M machine;
    private int machineSlots;

    protected MachineMenu(MenuType<?> type, int containerId, Inventory inventory, Container container, int slots,
                          ContainerData data, int extraData, @Nullable M machine) {
        super(type, containerId);
        checkContainerSize(container, slots);
        checkContainerDataCount(data, MachineBlockEntity.COMMON_DATA + extraData);
        this.container = container;
        this.data = data;
        this.machine = machine;
        container.startOpen(inventory.player);
    }

    protected final void addPlayerInventory(Inventory inventory, int x, int y) {
        this.machineSlots = this.slots.size();
        this.addStandardInventorySlots(inventory, x, y);
        this.addDataSlots(this.data);
    }

    public boolean hasAutoEject() { return true; }

    public final int machineSlots() {
        return this.machineSlots;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.machine == null) return false;
        if (id == BUTTON_EJECT) {
            this.machine.toggleAutoEject();
            return true;
        }
        if (id == BUTTON_REDSTONE) {
            this.machine.setRedstoneMode(this.machine.redstoneMode().next());
            return true;
        }
        for (RelativeSide side : RelativeSide.VALUES) {
            if (id == BUTTON_SIDE_NEXT + side.ordinal() || id == BUTTON_SIDE_BACK + side.ordinal()) {
                this.machine.setSideMode(side, this.machine.sideMode(side).next(id >= BUTTON_SIDE_BACK));
                return true;
            }
        }
        return id >= BUTTON_CUSTOM && this.machineButton(this.machine, player, id);
    }

    protected boolean machineButton(M machine, Player player, int id) {
        return false;
    }

    private static final int BUTTON_GOLEM = 100;
    private static final int MAX_LISTED_GOLEMS = 64;

    public static int golemButton(int index, GolemType type) {
        return BUTTON_GOLEM + index + type.ordinal() * MAX_LISTED_GOLEMS;
    }

    protected static int golemIndex(int button) {
        return (button - BUTTON_GOLEM) % MAX_LISTED_GOLEMS;
    }

    protected static @Nullable GolemType golemType(int button) {
        return button < BUTTON_GOLEM ? null : GolemType.byOrdinal((button - BUTTON_GOLEM) / MAX_LISTED_GOLEMS);
    }

    protected final int extra(int index) {
        return this.data.get(MachineBlockEntity.COMMON_DATA + index);
    }

    public float progress() {
        int total = this.data.get(MachineBlockEntity.DATA_TOTAL);
        return total <= 0 ? 0.0F : Math.clamp((float) this.data.get(MachineBlockEntity.DATA_PROGRESS) / total, 0.0F, 1.0F);
    }

    public int progressTotal() { return this.data.get(MachineBlockEntity.DATA_TOTAL); }

    public int getEnergy() {
        return this.data.get(MachineBlockEntity.DATA_ENERGY_LOW) & 0xFFFF | (this.data.get(MachineBlockEntity.DATA_ENERGY_HIGH) & 0xFFFF) << 16;
    }

    public abstract int getEnergyCapacity();

    public int getFePerTick() { return this.data.get(MachineBlockEntity.DATA_FE_PER_TICK); }
    public boolean isAutoEject() { return (this.data.get(MachineBlockEntity.DATA_FLAGS) & 1) != 0; }
    public RedstoneMode redstoneMode() { return RedstoneMode.byOrdinal(this.data.get(MachineBlockEntity.DATA_FLAGS) >>> 1 & 3); }
    public MachineStatus status() { return MachineStatus.byOrdinal(this.data.get(MachineBlockEntity.DATA_STATUS)); }

    public SideMode sideMode(RelativeSide side) {
        int index = side.ordinal();
        int packed = this.data.get(index < 3 ? MachineBlockEntity.DATA_SIDES_A : MachineBlockEntity.DATA_SIDES_B);
        return SideMode.byOrdinal(packed >>> 3 * (index % 3) & 7);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < this.machineSlots
                ? this.moveItemStackTo(stack, this.machineSlots, this.slots.size(), true)
                : this.moveIntoMachine(stack);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    private boolean moveIntoMachine(ItemStack stack) {
        boolean moved = false;
        for (boolean fillEmpty : new boolean[] {false, true}) {
            for (int i = 0; i < this.machineSlots && !stack.isEmpty(); i++) {
                Slot target = this.slots.get(i);
                if (target.hasItem() != fillEmpty && target.mayPlace(stack)) {
                    moved |= this.moveItemStackTo(stack, i, i + 1, false);
                }
            }
        }
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }

    protected static class OutputSlot extends Slot {
        public OutputSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    protected static class InputSlot extends Slot {
        private final Predicate<ItemStack> accepts;
        private final int limit;

        public InputSlot(Container container, int slot, int x, int y, Predicate<ItemStack> accepts) {
            this(container, slot, x, y, accepts, Integer.MAX_VALUE);
        }

        public InputSlot(Container container, int slot, int x, int y, Predicate<ItemStack> accepts, int limit) {
            super(container, slot, x, y);
            this.accepts = accepts;
            this.limit = limit;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return this.accepts.test(stack);
        }

        @Override
        public int getMaxStackSize() {
            return Math.min(this.limit, super.getMaxStackSize());
        }
    }
}
