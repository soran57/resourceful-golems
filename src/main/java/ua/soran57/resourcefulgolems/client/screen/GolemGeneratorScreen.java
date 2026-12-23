package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.energy.GolemGeneratorMenu;

public class GolemGeneratorScreen extends MachineScreen<GolemGeneratorMenu> {
    public static final int FLAME_X = 81;
    public static final int FLAME_Y = 38;

    public GolemGeneratorScreen(GolemGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SMALL_HEIGHT);
    }

    @Override
    Role role(int slot) { return Role.FUEL; }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        GuiParts.flame(g, x + FLAME_X, y + FLAME_Y, this.menu.progress());
        int perTick = this.menu.getFePerTick();
        GuiParts.centered(g, this.font, Component.translatable("gui.resourcefulgolems.fe_per_tick", "+" + perTick), x + WIDTH / 2, y + 78,
                perTick > 0 ? GuiParts.GOOD : GuiParts.MUTED);
        Component time = this.menu.isBurning() ? Component.translatable("gui.resourcefulgolems.burns_for", this.secondsLeft())
                : this.menu.status().label();
        GuiParts.centered(g, this.font, GuiParts.upTo(this.font, time, 140), x + WIDTH / 2, y + 91, GuiParts.MUTED);
        this.drawEnergyUpright(g, this.menu.getEnergy(), this.menu.getEnergyCapacity(), perTick);
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.drawTooltips(g, mouseX, mouseY);
        if (this.menu.isBurning() && GuiParts.hit(mouseX, mouseY, FLAME_X, FLAME_Y, 14, 14)) {
            this.tooltip(g, Component.translatable("gui.resourcefulgolems.burns_for", this.secondsLeft()), mouseX, mouseY);
        }
    }

    private int secondsLeft() { return Math.round(this.menu.progress() * this.menu.progressTotal() / 20); }
}
