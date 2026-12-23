package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorBlockEntity;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorMenu;

public class SlagProcessorScreen extends MachineScreen<SlagProcessorMenu> {
    public static final int ARROW_X = 65;
    public static final int ARROW_Y = 52;

    public SlagProcessorScreen(SlagProcessorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SMALL_HEIGHT);
    }

    @Override
    Role role(int slot) {
        return switch (slot) {
            case SlagProcessorBlockEntity.INPUT -> Role.SLAG;
            case SlagProcessorBlockEntity.UPGRADE -> Role.UPGRADE;
            default -> Role.OUTPUT;
        };
    }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        GuiParts.crucible(g, x + ARROW_X, y + ARROW_Y - 4, this.menu.progress());
        this.drawEnergyUpright(g, this.menu.getEnergy(), this.menu.getEnergyCapacity(), -this.menu.getFePerTick());
    }
}
