package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeMenu;
import ua.soran57.resourcefulgolems.golem.Discoveries;
import ua.soran57.resourcefulgolems.machine.MachineStatus;

public class AutoForgeScreen extends MachineScreen<AutoForgeMenu> {
    public static final int ARROW_X = 93;
    public static final int ARROW_Y = 52;

    public AutoForgeScreen(AutoForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, SMALL_HEIGHT);
    }

    @Override
    Role role(int slot) {
        return switch (slot) {
            case AutoForgeBlockEntity.PARENT_A, AutoForgeBlockEntity.PARENT_B -> Role.STATUE;
            case AutoForgeBlockEntity.CATALYST -> Role.CATALYST;
            case AutoForgeBlockEntity.UPGRADE -> Role.UPGRADE;
            default -> Role.OUTPUT;
        };
    }

    @Override
    boolean isBigSlot(int slot) { return slot == AutoForgeBlockEntity.OUTPUT; }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        GuiParts.centered(g, this.font, Component.literal("+"), x + 44, y + 56, GuiParts.MUTED);
        GuiParts.centered(g, this.font, Component.literal("+"), x + 68, y + 56, GuiParts.MUTED);
        GuiParts.heart(g, x + ARROW_X + 1, y + ARROW_Y - 4, this.menu.progress());
        if (this.menu.getChancePercent() > 0) {
            GuiParts.centered(g, this.font, Component.literal(this.menu.getChancePercent() + "%"), x + ARROW_X + 13, y + ARROW_Y - 14, GuiParts.LIGHT);
        }
        this.menu.recipe().filter(recipe -> recipe.autoForgeCatalysts() > 1).ifPresent(recipe -> GuiParts.centered(g, this.font,
                Component.literal("x" + recipe.autoForgeCatalysts()), x + 80, y + 74, GuiParts.MUTED));
        this.drawEnergyUpright(g, this.menu.getEnergy(), this.menu.getEnergyCapacity(), -this.menu.getFePerTick());
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.drawTooltips(g, mouseX, mouseY);
        if (this.menu.getChancePercent() > 0 && GuiParts.hit(mouseX, mouseY, ARROW_X, ARROW_Y - 16, 26, 11)) {
            this.tooltip(g, Component.translatable("gui.resourcefulgolems.chance"), mouseX, mouseY);
        }
        if (GuiParts.hit(mouseX, mouseY, WIDTH / 2 - 60, this.statusY(), 120, 14)) {
            MachineStatus status = this.menu.status();
            this.menu.recipe().ifPresent(recipe -> {
                if (status == MachineStatus.WRONG_PLACE) {
                    this.tooltip(g, Component.translatable("gui.resourcefulgolems.forge.needs",
                            Discoveries.conditions(this.minecraft.player, recipe)), mouseX, mouseY);
                } else if (status == MachineStatus.NEED_CATALYST) {
                    this.tooltip(g, Component.translatable("gui.resourcefulgolems.forge.catalysts", recipe.autoForgeCatalysts(),
                            new ItemStack(recipe.catalyst()).getHoverName()), mouseX, mouseY);
                }
            });
        }
    }
}
