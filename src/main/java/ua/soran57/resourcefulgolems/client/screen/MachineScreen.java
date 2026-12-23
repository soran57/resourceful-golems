package ua.soran57.resourcefulgolems.client.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.machine.MachineMenu;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.RedstoneMode;
import ua.soran57.resourcefulgolems.machine.RelativeSide;
import ua.soran57.resourcefulgolems.machine.UpgradeSlot;

public abstract class MachineScreen<T extends MachineMenu<?>> extends PanelScreen<T> {
    enum Role {
        STATUE("statue", "golem"), UPGRADE("upgrades", "upgrade"), FUEL("fuel", "fuel"), SHARD("input", "shard"),
        SLAG("slag", "slag"), CATALYST("catalyst", "catalyst"), OUTPUT("output", "output");

        final Component label;
        private final String sign;

        Role(String key, String sign) {
            this.label = Component.translatable("gui.resourcefulgolems." + key);
            this.sign = sign;
        }
    }

    record Tab(String icon, int id, Component tooltip) {}

    private static final int SIDES_TAB = -1;
    private static final int TAB_X = -GuiParts.FRAME - 23;
    private static final int TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 22;
    private static final int TAB_STEP = 23;
    private static final int TABS_Y = 20;
    private static final int UPGRADES_X = WIDTH + GuiParts.FRAME - 4;
    private static final int UPGRADES_WIDTH = 31;
    private static final int SIDES_SIZE = 3 * 18 + 12;
    private static final int SIDES_X = -GuiParts.FRAME + 4 - SIDES_SIZE;
    private static final int[][] SIDE_PLACES = {{1, 1}, {2, 2}, {0, 1}, {2, 1}, {1, 0}, {1, 2}};

    private boolean sidesOpen;
    private int upgradeSlots;

    MachineScreen(T menu, Inventory inventory, Component title, int height) {
        super(menu, inventory, title, height);
        for (Slot slot : menu.slots) {
            if (slot instanceof UpgradeSlot) this.upgradeSlots++;
        }
    }

    abstract Role role(int slot);

    boolean isBigSlot(int slot) { return false; }

    void addTabs(List<Tab> tabs) {}

    private List<Tab> tabs() {
        List<Tab> tabs = new ArrayList<>();
        if (this.menu.hasAutoEject()) {
            boolean on = this.menu.isAutoEject();
            tabs.add(new Tab(on ? "eject" : "eject_off", MachineMenu.BUTTON_EJECT,
                    Component.translatable("gui.resourcefulgolems." + (on ? "eject_on" : "eject_off"))));
        }
        RedstoneMode mode = this.menu.redstoneMode();
        tabs.add(new Tab(switch (mode) {
            case IGNORED -> "redstone_ignored";
            case NEEDS_SIGNAL -> "redstone_needs";
            case STOPS_ON_SIGNAL -> "redstone_stops";
        }, MachineMenu.BUTTON_REDSTONE, mode.label()));
        tabs.add(new Tab("sides", SIDES_TAB, Component.translatable("gui.resourcefulgolems.sides")));
        this.addTabs(tabs);
        return tabs;
    }

    private int sidesY() { return TABS_Y + this.tabs().size() * TAB_STEP; }

    private @Nullable RelativeSide sideAt(double mouseX, double mouseY) {
        if (!this.sidesOpen) return null;
        for (RelativeSide side : RelativeSide.VALUES) {
            if (GuiParts.hit(mouseX, mouseY, this.sideX(side), this.sideY(side), 18, 18)) return side;
        }
        return null;
    }

    private int sideX(RelativeSide side) { return SIDES_X + 5 + SIDE_PLACES[side.ordinal()][0] * 18; }
    private int sideY(RelativeSide side) { return this.sidesY() + 6 + SIDE_PLACES[side.ordinal()][1] * 18; }

    final int[] middleOf(RelativeSide side) { return new int[] {this.sideX(side) + 9, this.sideY(side) + 9}; }

    @Override
    void drawSidePanels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int left = this.leftPos;
        int top = this.topPos;
        if (this.upgradeSlots > 0) GuiParts.side(g, left + UPGRADES_X, top + TABS_Y, UPGRADES_WIDTH, this.upgradeSlots * 18 + 14);

        List<Tab> tabs = this.tabs();
        for (int i = 0; i < tabs.size(); i++) {
            Tab tab = tabs.get(i);
            int y = TABS_Y + i * TAB_STEP;
            boolean open = tab.id == SIDES_TAB && this.sidesOpen;
            boolean hovered = GuiParts.hit(mouseX, mouseY, TAB_X, y, -TAB_X - GuiParts.FRAME, TAB_HEIGHT);
            GuiParts.tab(g, left + TAB_X, top + y, TAB_WIDTH, TAB_HEIGHT);
            if (hovered || open) g.fill(left + TAB_X + 3, top + y + 3, left + TAB_X + 23, top + y + TAB_HEIGHT - 3, 0x50FFFFFF);
            GuiParts.icon(g, tab.icon, left + TAB_X + 5, top + y + 3);
        }
        if (!this.sidesOpen) return;
        GuiParts.side(g, left + SIDES_X, top + this.sidesY(), SIDES_SIZE, SIDES_SIZE);
        RelativeSide hovered = this.sideAt(mouseX, mouseY);
        for (RelativeSide side : RelativeSide.VALUES) {
            GuiParts.sideMode(g, this.menu.sideMode(side).ordinal(), left + this.sideX(side), top + this.sideY(side), side == hovered);
        }
    }

    @Override
    public List<Rect2i> sidePanels() {
        List<Rect2i> panels = super.sidePanels();
        panels.add(new Rect2i(this.leftPos + TAB_X, this.topPos + TABS_Y, -TAB_X - GuiParts.FRAME, this.tabs().size() * TAB_STEP));
        if (this.sidesOpen) panels.add(new Rect2i(this.leftPos + SIDES_X, this.topPos + this.sidesY(), SIDES_SIZE, SIDES_SIZE));
        if (this.upgradeSlots > 0) {
            panels.add(new Rect2i(this.leftPos + WIDTH, this.topPos + TABS_Y, UPGRADES_X + UPGRADES_WIDTH - WIDTH, this.upgradeSlots * 18 + 14));
        }
        return panels;
    }

    @Override
    void drawSlot(GuiGraphicsExtractor g, Slot slot) {
        int x = this.leftPos + slot.x;
        int y = this.topPos + slot.y;
        if (slot.index >= this.menu.machineSlots()) {
            GuiParts.slot(g, x, y);
            return;
        }
        if (this.isBigSlot(slot.index)) GuiParts.bigSlot(g, x, y);
        else GuiParts.slot(g, this.role(slot.index).sign, x, y);
    }

    @Override
    Component statusText() { return this.menu.status().label(); }

    @Override
    String statusKind() {
        MachineStatus status = this.menu.status();
        return status == MachineStatus.WORKING ? "good" : status.isProblem() ? "bad" : "idle";
    }

    @Override
    boolean click(double mouseX, double mouseY, boolean backwards) {
        RelativeSide side = this.sideAt(mouseX, mouseY);
        if (side != null) {
            this.sendButton((backwards ? MachineMenu.BUTTON_SIDE_BACK : MachineMenu.BUTTON_SIDE_NEXT) + side.ordinal());
            return true;
        }
        if (backwards) return false;
        List<Tab> tabs = this.tabs();
        for (int i = 0; i < tabs.size(); i++) {
            if (!GuiParts.hit(mouseX, mouseY, TAB_X, TABS_Y + i * TAB_STEP, -TAB_X - GuiParts.FRAME, TAB_HEIGHT)) continue;
            if (tabs.get(i).id == SIDES_TAB) this.toggleSides();
            else this.sendButton(tabs.get(i).id);
            return true;
        }
        return false;
    }

    private void slotTooltip(GuiGraphicsExtractor g, Slot slot, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        lines.add(this.role(slot.index).label);
        if (slot instanceof UpgradeSlot upgrade && !slot.hasItem()) {
            upgrade.allowed().stream().sorted().forEach(kind ->
                    lines.add(new ItemStack(kind.item()).getHoverName().copy().withStyle(ChatFormatting.GRAY)));
        }
        g.setComponentTooltipForNextFrame(this.font, lines, this.leftPos + mouseX, this.topPos + mouseY);
    }

    void toggleSides() {
        this.sidesOpen = !this.sidesOpen;
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (this.hoveredSlot != null) {
            if (this.hoveredSlot.index < this.menu.machineSlots()) this.slotTooltip(g, this.hoveredSlot, mouseX, mouseY);
            return;
        }
        RelativeSide side = this.sideAt(mouseX, mouseY);
        if (side != null) {
            g.setComponentTooltipForNextFrame(this.font,
                    List.of(side.label(), this.menu.sideMode(side).label().copy().withStyle(ChatFormatting.GRAY)), this.leftPos + mouseX, this.topPos + mouseY);
            return;
        }
        List<Tab> tabs = this.tabs();
        for (int i = 0; i < tabs.size(); i++) {
            if (GuiParts.hit(mouseX, mouseY, TAB_X, TABS_Y + i * TAB_STEP, -TAB_X - GuiParts.FRAME, TAB_HEIGHT)) this.tooltip(g, tabs.get(i).tooltip, mouseX, mouseY);
        }
    }
}
