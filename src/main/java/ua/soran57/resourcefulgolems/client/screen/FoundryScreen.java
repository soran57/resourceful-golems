package ua.soran57.resourcefulgolems.client.screen;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.foundry.FoundryControllerBlockEntity;
import ua.soran57.resourcefulgolems.foundry.FoundryMenu;

public class FoundryScreen extends MachineScreen<FoundryMenu> {
    public static final int ARROW_X = 80;
    public static final int ARROW_Y = 42;

    public FoundryScreen(FoundryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.translatable("codex.resourcefulgolems.entry.foundry"), FoundryMenu.HEIGHT);
    }

    @Override
    Component heading() {
        return this.menu.isGreat() ? Component.translatable("codex.resourcefulgolems.entry.great_foundry") : super.heading();
    }

    @Override
    Role role(int slot) {
        if (slot < FoundryControllerBlockEntity.INPUT_SLOTS) return Role.SHARD;
        return slot >= FoundryControllerBlockEntity.UPGRADE_START ? Role.UPGRADE : Role.OUTPUT;
    }

    @Override
    void addTabs(List<Tab> tabs) {
        boolean burns = this.menu.isVoidSlag();
        tabs.add(new Tab(burns ? "void" : "void_off", FoundryMenu.BUTTON_VOID_SLAG,
                Component.translatable("gui.resourcefulgolems." + (burns ? "void_on" : "void_off"))));
    }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        GuiParts.arrowDown(g, x + ARROW_X, y + ARROW_Y, this.menu.progress());
        this.drawEnergy(g, this.menu.getEnergy(), this.menu.getEnergyCapacity(), -this.menu.getFePerTick());
    }
}
