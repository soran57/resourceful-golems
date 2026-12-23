package ua.soran57.resourcefulgolems.client.screen;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlockEntity;
import ua.soran57.resourcefulgolems.guild.GolemGuildMenu;

public class GolemGuildScreen extends GolemListScreen<GolemGuildMenu> {
    private static final int LIST_X = 7;
    private static final int LIST_Y = 17;
    private static final int COLUMNS = 8;
    private static final int ROWS = 2;

    public GolemGuildScreen(GolemGuildMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("codex.resourcefulgolems.entry.guild"), GolemGuildMenu.HEIGHT, new ScrollBar(LIST_X + COLUMNS * 18 + 4, LIST_Y, ROWS * 18));
    }

    @Override
    Role role(int slot) { return slot < GolemGuildBlockEntity.OUTPUT_SLOTS ? Role.OUTPUT : Role.UPGRADE; }

    @Override int golems() { return this.menu.getGolemCount(); }
    @Override int maxGolems() { return this.menu.getMaxGolems(); }
    @Override int rodBoost() { return this.menu.getRodBoost(); }
    @Override int hiddenRows() { return (Math.max(this.golems(), this.maxGolems()) + COLUMNS - 1) / COLUMNS - ROWS; }

    @Override
    boolean isOverList(double mouseX, double mouseY) {
        return GuiParts.hit(mouseX, mouseY, LIST_X, LIST_Y, COLUMNS * 18 + 4 + ScrollBar.WIDTH, ROWS * 18);
    }

    private int golemAt(double mouseX, double mouseY) {
        if (!GuiParts.hit(mouseX, mouseY, LIST_X, LIST_Y, COLUMNS * 18, ROWS * 18)) return -1;
        int index = (this.scrollBar.row() + (int) (mouseY - LIST_Y) / 18) * COLUMNS + (int) (mouseX - LIST_X) / 18;
        return this.menu.getGolemAt(index) != null ? index : -1;
    }

    @Override
    void addTabs(List<Tab> tabs) {
        boolean on = this.menu.isCompact();
        tabs.add(new Tab(on ? "compact" : "compact_off", GolemGuildMenu.BUTTON_COMPACT,
                Component.translatable("gui.resourcefulgolems." + (on ? "compact_on" : "compact_off"))));
    }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        super.drawMachine(g, x, y, mouseX, mouseY);
        int hovered = this.golemAt(mouseX, mouseY);
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int index = this.scrollBar.row() * COLUMNS + i;
            GolemType type = this.menu.getGolemAt(index);
            if (type == null && index >= this.maxGolems()) continue;
            int slotX = x + LIST_X + 1 + i % COLUMNS * 18;
            int slotY = y + LIST_Y + 1 + i / COLUMNS * 18;
            GuiParts.slot(g, type == null ? "golem" : "plain", slotX, slotY);
            if (type == null) continue;
            this.golemView.drawStill(g, type, slotX, slotY - 1, 16, 15);
            GuiParts.shift(g, slotX, slotY, this.menu.getGolemProgress(index));
            if (index == hovered) g.fill(slotX, slotY, slotX + 16, slotY + 16, 0x80FFFFFF);
        }
        GuiParts.arrowDown(g, x + 80, y + 56, this.menu.progress());
        this.drawEnergy(g, this.menu.getEnergy(), this.menu.getEnergyCapacity(), -this.menu.getFePerTick());
    }

    @Override
    boolean click(double mouseX, double mouseY, boolean backwards) {
        int index = backwards ? -1 : this.golemAt(mouseX, mouseY);
        if (index < 0) return super.click(mouseX, mouseY, backwards);
        this.sendButton(GolemGuildMenu.golemButton(index, this.menu.getGolemAt(index)));
        return true;
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.drawTooltips(g, mouseX, mouseY);
        int index = this.golemAt(mouseX, mouseY);
        if (index < 0) return;
        this.tooltip(g, Component.translatable("gui.resourcefulgolems.guild_extract",
                Component.translatable("entity.resourcefulgolems.resource_golem." + this.menu.getGolemAt(index).id()),
                this.menu.getGolemProgress(index)), mouseX, mouseY);
    }
}
