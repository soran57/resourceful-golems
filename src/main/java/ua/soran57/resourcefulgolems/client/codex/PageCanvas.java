package ua.soran57.resourcefulgolems.client.codex;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.golem.data.GolemType;

final class PageCanvas {
    static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "textures/gui/codex.png");

    static final int INK = 0xFF3B2A1C;
    static final int MUTED = 0xFF806A50;
    static final int ACCENT = 0xFF8A3B1D;
    private static final int LINE = 0xFFB0946C;
    private static final int SHADE = 0xFFEBDDBE;
    private static final int LIGHT = 0xFFFFFDF6;
    private static final int NOWHERE = Integer.MIN_VALUE;

    final GuiGraphicsExtractor g;
    final Font font;
    final CodexScreen screen;
    final int x;
    final int y;
    final boolean still;
    private final int mouseX;
    private final int mouseY;

    PageCanvas(GuiGraphicsExtractor g, Font font, CodexScreen screen, int x, int y, int mouseX, int mouseY, boolean still) {
        this.g = g;
        this.font = font;
        this.screen = screen;
        this.x = x;
        this.y = y;
        this.still = still;
        this.mouseX = still ? mouseX : NOWHERE;
        this.mouseY = still ? mouseY : NOWHERE;
    }

    static void sprite(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, u, v, w, h, 512, 256);
    }

    void sprite(int sx, int sy, int u, int v, int w, int h) {
        sprite(this.g, sx, sy, u, v, w, h);
    }

    boolean hovers(int hx, int hy, int w, int h) {
        return this.mouseX >= hx && this.mouseX < hx + w && this.mouseY >= hy && this.mouseY < hy + h;
    }

    void onClick(int cx, int cy, int w, int h, Runnable action) {
        if (!this.still) return;
        this.screen.addClickArea(cx, cy, w, h, action);
        if (this.hovers(cx, cy, w, h)) this.g.requestCursor(CursorTypes.POINTING_HAND);
    }

    void tooltip(int tx, int ty, int w, int h, Component text) {
        if (this.hovers(tx, ty, w, h)) this.g.setTooltipForNextFrame(this.font, text, this.mouseX, this.mouseY);
    }

    void text(Component text, int tx, int ty, int color) {
        this.g.text(this.font, text, tx, ty, color, false);
    }

    void textUpTo(Component text, int tx, int ty, int width, int color) {
        if (this.font.width(text) <= width) {
            this.text(text, tx, ty, color);
            return;
        }
        String cut = this.font.substrByWidth(text, width - this.font.width("...")).getString();
        this.text(Component.literal(cut.stripTrailing() + "..."), tx, ty, color);
        this.tooltip(tx, ty - 1, width, 10, text);
    }

    void slot(int sx, int sy) {
        this.panel(sx, sy, 18, 18);
    }

    void panel(int px, int py, int w, int h) {
        this.g.fill(px, py, px + w, py + h, SHADE);
        this.g.fill(px, py, px + w, py + 1, LINE);
        this.g.fill(px, py, px + 1, py + h, LINE);
        this.g.fill(px + 1, py + h - 1, px + w, py + h, LIGHT);
        this.g.fill(px + w - 1, py + 1, px + w, py + h, LIGHT);
    }

    void slotItem(List<ItemStack> stacks, int sx, int sy) {
        this.slot(sx, sy);
        if (!stacks.isEmpty()) this.item(stacks.get((int) (Util.getMillis() / 1500 % stacks.size())), sx + 1, sy + 1);
    }

    void slotItem(ItemStack stack, int sx, int sy) {
        this.slotItem(List.of(stack), sx, sy);
    }

    void item(ItemStack stack, int ix, int iy) {
        this.g.item(stack, ix, iy);
        this.g.itemDecorations(this.font, stack, ix, iy);
        this.about(stack, ix, iy, 16, 16);
    }

    void golem(GolemType type, int gx, int gy, int w, int h) {
        this.panel(gx, gy, w, h);
        ItemStack statue = new ItemStack(type.statue());
        if (this.still) this.screen.golemView().drawStill(this.g, type, gx + 1, gy + 1, w - 2, h - 2);
        else this.g.item(statue, gx + (w - 16) / 2, gy + (h - 16) / 2);
        this.about(statue, gx + 1, gy + 1, w - 2, h - 2);
    }

    private void about(ItemStack stack, int ix, int iy, int w, int h) {
        if (!this.still || stack.isEmpty()) return;
        @Nullable String target = this.screen.book().entryAbout(stack.getItem());
        if (target != null && target.equals(this.screen.openEntry())) target = null;
        if (this.hovers(ix, iy, w, h)) {
            this.g.fill(ix, iy, ix + w, iy + h, 0x40FFFFFF);
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
            if (target != null) lines.add(Component.translatable("codex.resourcefulgolems.click_to_open").withStyle(ChatFormatting.DARK_AQUA));
            this.g.setTooltipForNextFrame(this.font, lines, stack.getTooltipImage(), stack, this.mouseX, this.mouseY);
        }
        if (target != null) {
            String id = target;
            this.onClick(ix, iy, w, h, () -> this.screen.openEntry(id));
        }
    }

    void button(Component label, int bx, int by, int w, int h, boolean pressed, Runnable action) {
        boolean hovered = this.hovers(bx, by, w, h);
        this.g.fill(bx, by, bx + w, by + h, 0xFF59412A);
        this.g.fill(bx + 1, by + 1, bx + w - 1, by + h - 1, pressed ? 0xFFC98F5E : hovered ? 0xFFFFF6DF : 0xFFE6D3AC);
        this.g.fill(bx + 1, pressed ? by + 1 : by + h - 2, bx + w - 1, pressed ? by + 2 : by + h - 1, pressed ? 0xFFA56C42 : 0xFFC4A878);
        int width = this.font.width(label);
        if (width <= w - 4) this.text(label, bx + (w - width) / 2, by + (h - 8) / 2, INK);
        else this.textUpTo(label, bx + 3, by + (h - 8) / 2, w - 6, INK);
        this.onClick(bx, by, w, h, action);
    }
}
