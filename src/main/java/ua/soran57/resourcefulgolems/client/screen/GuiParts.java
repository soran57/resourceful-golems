package ua.soran57.resourcefulgolems.client.screen;

import java.util.Locale;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import ua.soran57.resourcefulgolems.ResourcefulGolems;

final class GuiParts {
    static final int TEXT = 0xFF404040;
    static final int LIGHT = 0xFFF2F0EA;
    static final int GOOD = 0xFF8CFF6A;
    static final int BAD = 0xFFFF7264;
    static final int MUTED = 0xFFD9A08C;
    static final int PLATE_TEXT = 0xFF3A160C;
    static final int DEEP = 0x34160F;

    static final int FRAME = 22;

    private static final Identifier SHEET = Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "textures/gui/machine.png");
    private static final Identifier PANEL = Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "panel");
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");

    private GuiParts() {}

    private static void sheet(GuiGraphicsExtractor g, int x, int y, int u, int v, int w, int h) {
        if (w > 0 && h > 0) g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, u, v, w, h, 256, 256);
    }

    static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, x, y, w, h);
    }

    private static Identifier art(String name) {
        return Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "machine/" + name);
    }

    private static void sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h);
    }

    private static void part(GuiGraphicsExtractor g, Identifier id, int width, int height, int u, int v, int x, int y, int w, int h) {
        if (w > 0 && h > 0) g.blitSprite(RenderPipelines.GUI_TEXTURED, id, width, height, u, v, x, y, w, h);
    }

    static void body(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        int left = x - FRAME;
        int right = x + width + FRAME;
        sprite(g, art("body"), left, y, width + 2 * FRAME, height);
        sprite(g, art("claw_top_left"), left - 2, y - 2, 18, 18);
        sprite(g, art("claw_top_right"), right - 16, y - 2, 18, 18);
        sprite(g, art("claw_bottom_left"), left - 2, y + height - 16, 18, 18);
        sprite(g, art("claw_bottom_right"), right - 16, y + height - 16, 18, 18);
    }

    static void feet(GuiGraphicsExtractor g, int x, int bottom, int width) {
        sprite(g, art("foot_left"), x - 21, bottom - 4, 22, 13);
        sprite(g, art("foot_right"), x + width - 1, bottom - 4, 22, 13);
    }

    static void nameplate(GuiGraphicsExtractor g, int x, int y, int w) {
        sprite(g, art("title"), x, y, w, 13);
    }

    static void statusPlate(GuiGraphicsExtractor g, int x, int y, int w) {
        sprite(g, art("status"), x, y, w, 13);
    }

    static void lamp(GuiGraphicsExtractor g, String kind, int x, int y) {
        sprite(g, art("lamp_" + kind), x, y, 5, 5);
    }

    static void side(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        sprite(g, art("side"), x, y, w, h);
    }

    static void button(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, Component label, boolean hovered) {
        sprite(g, art(hovered ? "button_hovered" : "button"), x, y, w, h);
        g.text(font, upTo(font, label, w - 8), x + (w - Math.min(w - 8, font.width(label))) / 2, y + (h - 7) / 2, LIGHT, true);
    }

    static void slot(GuiGraphicsExtractor g, int x, int y) {
        g.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x - 1, y - 1, 18, 18);
    }

    static void slot(GuiGraphicsExtractor g, String mark, int x, int y) {
        sprite(g, art("slot_" + mark), x - 1, y - 1, 18, 18);
    }

    static void bigSlot(GuiGraphicsExtractor g, int x, int y) {
        sprite(g, art("big_slot"), x - 5, y - 5, 26, 26);
    }

    static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        sprite(g, art("tab"), x, y, w, h);
    }

    static void icon(GuiGraphicsExtractor g, String name, int x, int y) {
        sprite(g, art("icon_" + name), x, y, 16, 16);
    }

    static void rod(GuiGraphicsExtractor g, int x, int y) {
        sprite(g, art("rod"), x, y, 8, 10);
    }

    static void sideMode(GuiGraphicsExtractor g, int mode, int x, int y, boolean hovered) {
        sheet(g, x, y, mode * 18, hovered ? 102 : 84, 18, 18);
    }

    private static void centrepiece(GuiGraphicsExtractor g, String name, int x, int y, float progress, int from, int to) {
        sprite(g, art(name + "_shadow"), x, y + 3, 24, 24);
        sprite(g, art(name), x, y, 24, 24);
        int h = Math.clamp((int) Math.ceil(progress * (from - to + 1)), 0, from - to + 1);
        part(g, art(name + "_lit"), 24, 24, 0, from + 1 - h, x, y + from + 1 - h, 24, h);
    }

    static void crucible(GuiGraphicsExtractor g, int x, int y, float progress) {
        centrepiece(g, "crucible", x, y, progress, 16, 9);
    }

    static void heart(GuiGraphicsExtractor g, int x, int y, float progress) {
        centrepiece(g, "heart", x, y, progress, 14, 4);
    }

    static void arrowDown(GuiGraphicsExtractor g, int x, int y, float progress) {
        sprite(g, art("arrow_down_empty"), x, y, 16, 12);
        part(g, art("arrow_down_full"), 16, 12, 0, 0, x, y, 16, Math.clamp((int) Math.ceil(progress * 12), 0, 12));
    }

    static void flame(GuiGraphicsExtractor g, int x, int y, float left) {
        sprite(g, art("flame_empty"), x, y, 14, 14);
        int h = Math.clamp((int) Math.ceil(left * 14), 0, 14);
        part(g, art("flame_full"), 14, 14, 0, 14 - h, x, y + 14 - h, 14, h);
    }

    static void energy(GuiGraphicsExtractor g, int x, int y, int stored, int capacity) {
        sprite(g, art("lightning"), x, y, 7, 9);
        sprite(g, art("tube"), x + 9, y, 153, 10);
        int w = (int) Math.clamp((long) stored * 151 / Math.max(1, capacity), stored > 0 ? 1 : 0, 151);
        part(g, art("energy_along"), 151, 8, 0, 0, x + 10, y + 1, w, 8);
    }

    static final int UPRIGHT_HEIGHT = 74;

    static void energyUpright(GuiGraphicsExtractor g, int x, int y, int stored, int capacity) {
        sprite(g, art("tube"), x, y, 12, UPRIGHT_HEIGHT);
        int full = UPRIGHT_HEIGHT - 2;
        int h = (int) Math.clamp((long) stored * full / Math.max(1, capacity), stored > 0 ? 1 : 0, full);
        part(g, art("energy_up"), 10, full, 0, full - h, x + 1, y + 1 + full - h, 10, h);
    }

    static void golemProgress(GuiGraphicsExtractor g, int x, int y, float progress, boolean waiting) {
        sheet(g, x, y, 88, 0, 62, 4);
        sheet(g, x + 1, y + 1, 88, waiting ? 10 : 5, Math.clamp(Math.round(progress * 60), 0, 60), 2);
    }

    static void field(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int edge = 0xFFB06046;
        g.fill(x, y, x + w, y + h, 0xFF1A0905);
        g.fill(x + 1, y + h - 1, x + w, y + h, edge);
        g.fill(x + w - 1, y + 1, x + w, y + h, edge);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000 | DEEP);
    }

    static void scroller(GuiGraphicsExtractor g, int x, int y, boolean enabled) {
        sprite(g, art(enabled ? "knob" : "knob_disabled"), x, y, 12, 15);
    }

    static void centered(GuiGraphicsExtractor g, Font font, Component text, int middle, int y, int color) {
        g.text(font, text, middle - font.width(text) / 2, y, color, false);
    }

    static Component upTo(Font font, Component text, int width) {
        if (font.width(text) <= width) return text;
        return Component.literal(font.substrByWidth(text, width - font.width("...")).getString().stripTrailing() + "...");
    }

    static boolean hit(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    static String number(int value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }

    static void shift(GuiGraphicsExtractor g, int x, int y, int percent) {
        g.fill(x + 2, y + 13, x + 15, y + 15, 0xFF000000);
        g.fill(x + 2, y + 13, x + 2 + 13 * percent / 100, y + 14, percent >= 100 ? 0xFFE59A2A : 0xFF6FC12B);
    }
}
