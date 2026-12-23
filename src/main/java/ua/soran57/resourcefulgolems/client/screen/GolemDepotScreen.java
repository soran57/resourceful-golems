package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlockEntity;
import ua.soran57.resourcefulgolems.depot.GolemDepotMenu;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.MachineStatus;

public class GolemDepotScreen extends GolemListScreen<GolemDepotMenu> {
    private static final int LIST_X = 66;
    private static final int LIST_Y = 22;
    private static final int LIST_WIDTH = 88;
    private static final int ROWS = 3;
    private static final int ROW_HEIGHT = 27;

    public GolemDepotScreen(GolemDepotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SMALL_HEIGHT, new ScrollBar(LIST_X + LIST_WIDTH + 1, LIST_Y, ROWS * ROW_HEIGHT));
    }

    @Override
    Role role(int slot) { return slot < GolemDepotBlockEntity.OUTPUT_SLOTS ? Role.OUTPUT : Role.UPGRADE; }

    @Override int golems() { return this.menu.getOccupants(); }
    @Override int maxGolems() { return this.menu.getMaxOccupants(); }
    @Override int rodBoost() { return this.menu.getRodBoost(); }
    @Override int hiddenRows() { return this.golems() - ROWS; }

    @Override
    boolean isOverList(double mouseX, double mouseY) {
        return GuiParts.hit(mouseX, mouseY, LIST_X, LIST_Y, LIST_WIDTH + 1 + ScrollBar.WIDTH, ROWS * ROW_HEIGHT);
    }

    private int golemAt(double mouseX, double mouseY) {
        if (!GuiParts.hit(mouseX, mouseY, LIST_X, LIST_Y, LIST_WIDTH, ROWS * ROW_HEIGHT)) return -1;
        int index = this.scrollBar.row() + (int) (mouseY - LIST_Y) / ROW_HEIGHT;
        return index < this.golems() && this.menu.getOccupantType(index) != null ? index : -1;
    }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        super.drawMachine(g, x, y, mouseX, mouseY);
        GuiParts.field(g, x + LIST_X, y + LIST_Y, LIST_WIDTH, ROWS * ROW_HEIGHT);
        if (this.golems() == 0) {
            GuiParts.centered(g, this.font, Component.translatable("gui.resourcefulgolems.empty_depot"),
                    x + LIST_X + LIST_WIDTH / 2, y + LIST_Y + 36, GuiParts.MUTED);
            return;
        }
        int hovered = this.golemAt(mouseX, mouseY);
        boolean waiting = this.menu.status() != MachineStatus.WORKING;
        for (int i = 0; i < ROWS; i++) {
            int index = this.scrollBar.row() + i;
            GolemType type = index < this.golems() ? this.menu.getOccupantType(index) : null;
            if (type == null) continue;
            int rowY = y + LIST_Y + i * ROW_HEIGHT;
            if (index == hovered) g.fill(x + LIST_X + 1, rowY + 1, x + LIST_X + LIST_WIDTH - 1, rowY + ROW_HEIGHT - 1, 0x50FFFFFF);
            this.golemView.drawStill(g, type, x + LIST_X + 1, rowY + 1, 21, 25);
            Component name = Component.translatable("golemtype.resourcefulgolems." + type.id());
            g.text(this.font, GuiParts.upTo(this.font, name, 63), x + LIST_X + 23, rowY + 6, 0xFFFFFFFF, true);
            GuiParts.golemProgress(g, x + LIST_X + 23, rowY + 17, this.menu.getOccupantProgress(index) / 100.0F, waiting);
        }
    }

    @Override
    boolean click(double mouseX, double mouseY, boolean backwards) {
        int index = backwards ? -1 : this.golemAt(mouseX, mouseY);
        if (index < 0) return super.click(mouseX, mouseY, backwards);
        this.sendButton(GolemDepotMenu.golemButton(index, this.menu.getOccupantType(index)));
        return true;
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.drawTooltips(g, mouseX, mouseY);
        int index = this.golemAt(mouseX, mouseY);
        if (index < 0) return;
        this.tooltip(g, Component.translatable("gui.resourcefulgolems.depot_release",
                Component.translatable("entity.resourcefulgolems.resource_golem." + this.menu.getOccupantType(index).id()),
                this.menu.getOccupantProgress(index)), mouseX, mouseY);
    }
}
