package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.energy.EnergyCellMenu;

public class EnergyCellScreen extends PanelScreen<EnergyCellMenu> {
    private static final int BUTTON_X = 18;
    private static final int BUTTON_Y = 70;
    private static final int BUTTON_WIDTH = 140;
    private static final int BUTTON_HEIGHT = 20;

    public EnergyCellScreen(EnergyCellMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SMALL_HEIGHT);
    }

    private Component modeText() {
        return Component.translatable(this.menu.isPushOutput() ? "gui.resourcefulgolems.cell_push" : "gui.resourcefulgolems.cell_buffer");
    }

    @Override
    boolean click(double mouseX, double mouseY, boolean backwards) {
        if (backwards || !GuiParts.hit(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)) return false;
        this.sendButton(0);
        return true;
    }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        int stored = this.menu.getEnergy();
        int capacity = this.menu.getEnergyCapacity();
        int change = this.menu.getDeltaPerTick();
        this.drawEnergyUpright(g, stored, capacity, 0);
        GuiParts.button(g, this.font, x + BUTTON_X, y + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT, this.modeText(),
                GuiParts.hit(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT));
        g.text(this.font, Component.literal(100L * stored / capacity + "%"), x + BUTTON_X, y + 36, GuiParts.LIGHT, false);
        Component flow = Component.translatable("gui.resourcefulgolems.fe_per_tick", change > 0 ? "+" + change : Integer.toString(change));
        g.text(this.font, flow, x + WIDTH - BUTTON_X - this.font.width(flow), y + 36,
                change > 0 ? GuiParts.GOOD : change < 0 ? GuiParts.BAD : GuiParts.MUTED, false);
        g.text(this.font, Component.literal(GuiParts.number(stored) + " / " + GuiParts.number(capacity) + " FE"), x + BUTTON_X, y + 52, GuiParts.MUTED, false);
    }
}
