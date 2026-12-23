package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import ua.soran57.resourcefulgolems.client.render.GolemView;
import ua.soran57.resourcefulgolems.machine.MachineMenu;

abstract class GolemListScreen<T extends MachineMenu<?>> extends MachineScreen<T> {
    private static final int ROD_SIZE = 10;
    final ScrollBar scrollBar;
    final GolemView golemView = new GolemView();

    GolemListScreen(T menu, Inventory inventory, Component title, int height, ScrollBar scrollBar) {
        super(menu, inventory, title, height);
        this.scrollBar = scrollBar;
    }

    abstract int golems();
    abstract int maxGolems();
    abstract int rodBoost();
    abstract int hiddenRows();
    abstract boolean isOverList(double mouseX, double mouseY);

    private Component count() { return Component.literal(this.golems() + " / " + this.maxGolems()); }
    private int rodX() { return WIDTH - 12 - this.font.width(this.count()) - ROD_SIZE - 3; }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        this.drawCorner(g, this.count());
        if (this.rodBoost() > 0) GuiParts.rod(g, x + this.rodX() + 1, y + 6);
        this.scrollBar.setHiddenRows(this.hiddenRows());
        this.scrollBar.draw(g, x, y);
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.drawTooltips(g, mouseX, mouseY);
        if (this.rodBoost() > 0 && GuiParts.hit(mouseX, mouseY, this.rodX(), 4, ROD_SIZE + 2, 12)) {
            this.tooltip(g, Component.translatable("gui.resourcefulgolems." + (this.rodBoost() == 2 ? "rod_storm" : "rod_passive")), mouseX, mouseY);
        } else if (GuiParts.hit(mouseX, mouseY, this.rodX() + ROD_SIZE + 2, 4, WIDTH, 12)) {
            this.tooltip(g, Component.translatable("gui.resourcefulgolems.golem_count"), mouseX, mouseY);
        }
    }

    @Override
    boolean click(double mouseX, double mouseY, boolean backwards) {
        return !backwards && this.scrollBar.press(mouseX, mouseY) || super.click(mouseX, mouseY, backwards);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        return this.scrollBar.drag(event.y() - this.topPos) || super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.scrollBar.release();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (this.isOverList(x - this.leftPos, y - this.topPos)) {
            this.scrollBar.scroll(scrollY);
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }
}
