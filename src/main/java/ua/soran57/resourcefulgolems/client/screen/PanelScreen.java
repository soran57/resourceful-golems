package ua.soran57.resourcefulgolems.client.screen;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;

public abstract class PanelScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    static final int WIDTH = 176;
    private static final int ENERGY_ABOVE_LABEL = 13;

    private static final int UPRIGHT_X = -6;
    static final int UPRIGHT_Y = 22;
    static final int SMALL_HEIGHT = 208;
    private static final int PLATE = 10;

    private int energyY = -1;
    private boolean energyUpright;
    private int energyStored;
    private int energyCapacity;
    private int energyPerTick;

    PanelScreen(T menu, Inventory inventory, Component title, int height) {
        super(menu, inventory, title, WIDTH, height);
    }

    @Override
    protected void init() {
        super.init();
        this.topPos = (this.height - this.imageHeight + PLATE - 1) / 2;
    }

    private int bodyHeight() { return this.imageHeight - 90; }
    int statusY() { return this.bodyHeight() - 5; }

    void drawSidePanels(GuiGraphicsExtractor g, int mouseX, int mouseY) {}
    void drawSlot(GuiGraphicsExtractor g, Slot slot) { GuiParts.slot(g, this.leftPos + slot.x, this.topPos + slot.y); }
    @Nullable Component statusText() { return null; }
    String statusKind() { return "idle"; }
    abstract void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY);
    boolean click(double mouseX, double mouseY, boolean backwards) { return false; }
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {}

    public List<Rect2i> sidePanels() {
        List<Rect2i> panels = new ArrayList<>();
        panels.add(new Rect2i(this.leftPos - GuiParts.FRAME - 2, this.topPos, WIDTH + 2 * GuiParts.FRAME + 4, this.bodyHeight() + 16));
        panels.add(new Rect2i(this.leftPos, this.topPos - PLATE, WIDTH, PLATE));
        return panels;
    }

    final void tooltip(GuiGraphicsExtractor g, Component text, int mouseX, int mouseY) {
        g.setTooltipForNextFrame(this.font, text, this.leftPos + mouseX, this.topPos + mouseY);
    }

    final void sendButton(int id) {
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    final void drawEnergy(GuiGraphicsExtractor g, int stored, int capacity, int perTick) {
        this.drawEnergy(g, this.inventoryLabelY - ENERGY_ABOVE_LABEL, stored, capacity, perTick);
    }

    final void drawEnergy(GuiGraphicsExtractor g, int y, int stored, int capacity, int perTick) {
        this.setEnergy(y, false, stored, capacity, perTick);
        GuiParts.energy(g, this.leftPos + 7, this.topPos + y, stored, capacity);
    }

    final void drawEnergyUpright(GuiGraphicsExtractor g, int stored, int capacity, int perTick) {
        this.setEnergy(UPRIGHT_Y, true, stored, capacity, perTick);
        GuiParts.energyUpright(g, this.leftPos + UPRIGHT_X, this.topPos + UPRIGHT_Y, stored, capacity);
    }

    private void setEnergy(int y, boolean upright, int stored, int capacity, int perTick) {
        this.energyY = y;
        this.energyUpright = upright;
        this.energyStored = stored;
        this.energyCapacity = capacity;
        this.energyPerTick = perTick;
    }

    private boolean isOverEnergy(int x, int y) {
        if (this.energyY < 0) return false;
        return this.energyUpright ? GuiParts.hit(x, y, UPRIGHT_X, this.energyY, 12, GuiParts.UPRIGHT_HEIGHT) : GuiParts.hit(x, y, 7, this.energyY, 162, 10);
    }

    final void drawCorner(GuiGraphicsExtractor g, Component text) {
        g.text(this.font, text, this.leftPos + WIDTH - 12 - this.font.width(text), this.topPos + this.titleLabelY + 3, GuiParts.LIGHT, true);
    }

    Component heading() { return this.title; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        this.energyY = -1;
        this.drawSidePanels(g, mouseX - this.leftPos, mouseY - this.topPos);
        GuiParts.body(g, this.leftPos, this.topPos, this.imageWidth, this.bodyHeight());
        int inventory = this.imageHeight - 86;
        GuiParts.panel(g, this.leftPos, this.topPos + inventory, this.imageWidth, this.imageHeight + 1 - inventory);
        GuiParts.feet(g, this.leftPos, this.topPos + this.bodyHeight(), this.imageWidth);
        this.drawPlates(g);
        for (Slot slot : this.menu.slots) this.drawSlot(g, slot);
        this.drawMachine(g, this.leftPos, this.topPos, mouseX - this.leftPos, mouseY - this.topPos);
    }

    private Component shownTitle() { return GuiParts.upTo(this.font, this.heading(), WIDTH - 26); }

    private @Nullable Component shownStatus() {
        Component status = this.statusText();
        return status == null ? null : GuiParts.upTo(this.font, status, 108);
    }

    private int statusWidth(@Nullable Component status) { return status == null ? 50 : this.font.width(status) + 23; }

    private void drawPlates(GuiGraphicsExtractor g) {
        int plate = Math.max(100, this.font.width(this.shownTitle()) + 28);
        GuiParts.nameplate(g, this.leftPos + (WIDTH - plate) / 2, this.topPos - PLATE, plate);

        Component status = this.shownStatus();
        int width = this.statusWidth(status);
        int left = this.leftPos + (WIDTH - width) / 2;
        int top = this.topPos + this.statusY();
        GuiParts.statusPlate(g, left, top, width);
        if (status != null) GuiParts.lamp(g, this.statusKind(), left + 7, top + 4);
        else for (int i = 0; i < 4; i++) GuiParts.lamp(g, "good", left + 8 + i * 10, top + 4);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Component title = this.shownTitle();
        g.text(this.font, title, (WIDTH - this.font.width(title)) / 2, 3 - PLATE, GuiParts.PLATE_TEXT, false);
        Component status = this.shownStatus();
        if (status == null) return;
        int color = switch (this.statusKind()) {
            case "good" -> GuiParts.GOOD;
            case "bad" -> GuiParts.BAD;
            default -> GuiParts.MUTED;
        };
        g.text(this.font, status, (WIDTH - this.statusWidth(status)) / 2 + 16, this.statusY() + 3, color, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractTooltip(g, mouseX, mouseY);
        if (!this.menu.getCarried().isEmpty() || this.hoveredSlot != null && this.hoveredSlot.hasItem()) return;
        int x = mouseX - this.leftPos;
        int y = mouseY - this.topPos;
        if (this.isOverEnergy(x, y)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal(GuiParts.number(this.energyStored) + " / " + GuiParts.number(this.energyCapacity) + " FE"));
            if (this.energyPerTick != 0) {
                lines.add(Component.translatable("gui.resourcefulgolems." + (this.energyPerTick > 0 ? "energy_made" : "energy_used"),
                        GuiParts.number(Math.abs(this.energyPerTick))).withStyle(ChatFormatting.GRAY));
            }
            g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
            return;
        }
        this.drawTooltips(g, x, y);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean left = event.button() == InputConstants.MOUSE_BUTTON_LEFT;
        if ((left || event.button() == InputConstants.MOUSE_BUTTON_RIGHT)
                && this.click(event.x() - this.leftPos, event.y() - this.topPos, !left)) return true;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
        for (Rect2i panel : this.sidePanels()) {
            if (panel.contains((int) mouseX, (int) mouseY)) return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, left, top);
    }
}
