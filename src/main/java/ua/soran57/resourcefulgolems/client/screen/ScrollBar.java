package ua.soran57.resourcefulgolems.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class ScrollBar {
    static final int WIDTH = 14;
    private static final int KNOB = 15;

    private final int x;
    private final int y;
    private final int height;
    private int rows;
    private int row;
    private boolean dragging;

    ScrollBar(int x, int y, int height) {
        this.x = x;
        this.y = y;
        this.height = height;
    }

    int row() { return this.row; }

    void setHiddenRows(int rows) {
        this.rows = Math.max(0, rows);
        this.row = Math.clamp(this.row, 0, this.rows);
    }

    void draw(GuiGraphicsExtractor g, int left, int top) {
        GuiParts.field(g, left + this.x, top + this.y, WIDTH, this.height);
        int room = this.height - 2 - KNOB;
        int offset = this.rows == 0 ? 0 : room * this.row / this.rows;
        GuiParts.scroller(g, left + this.x + 1, top + this.y + 1 + offset, this.rows > 0);
    }

    boolean press(double mouseX, double mouseY) {
        this.dragging = this.rows > 0 && GuiParts.hit(mouseX, mouseY, this.x, this.y, WIDTH, this.height);
        if (this.dragging) this.moveTo(mouseY);
        return this.dragging;
    }

    boolean drag(double mouseY) {
        if (this.dragging) this.moveTo(mouseY);
        return this.dragging;
    }

    void release() { this.dragging = false; }

    void scroll(double by) {
        this.row = Math.clamp(this.row - (int) Math.signum(by), 0, this.rows);
    }

    private void moveTo(double mouseY) {
        double part = (mouseY - this.y - 1 - KNOB / 2.0) / Math.max(1, this.height - 2 - KNOB);
        this.row = Math.clamp(Math.round(part * this.rows), 0, this.rows);
    }
}
