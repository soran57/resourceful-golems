package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterMenu;
import ua.soran57.resourcefulgolems.smelter.ShardSmelting;

public class GolemSmelterScreen extends MachineScreen<GolemSmelterMenu> {
    public static final int ARROW_X = 58;
    public static final int ARROW_Y = 52;

    public GolemSmelterScreen(GolemSmelterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SMALL_HEIGHT);
    }

    @Override
    Role role(int slot) {
        return switch (slot) {
            case 0 -> Role.SHARD;
            case 1 -> Role.UPGRADE;
            case 2 -> Role.OUTPUT;
            default -> Role.SLAG;
        };
    }

    @Override
    boolean isBigSlot(int slot) { return slot == 2; }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        GuiParts.crucible(g, x + ARROW_X, y + ARROW_Y - 4, this.menu.progress());
        GuiParts.centered(g, this.font, Component.literal(Math.round(ShardSmelting.SLAG_CHANCE * 100) + "%"), x + 134, y + 72, GuiParts.MUTED);
        this.drawEnergyUpright(g, this.menu.getEnergy(), this.menu.getEnergyCapacity(), -this.menu.getFePerTick());
    }
}
