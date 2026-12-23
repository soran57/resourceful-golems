package ua.soran57.resourcefulgolems.client.codex;

import static net.minecraft.world.item.Items.CLOCK;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.client.render.MultiblockHologram;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;
import ua.soran57.resourcefulgolems.golem.Discoveries;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.Blueprint;

final class Blocks {
    private static final int LINE_HEIGHT = 9;

    private Blocks() {}

    record Title(List<FormattedCharSequence> lines) implements PageBlock {
        static Title of(Font font, Component text) {
            return new Title(font.split(text, Page.WIDTH - 8));
        }

        @Override public int height() { return this.lines.size() * 10 + 9; }
        @Override public boolean keepWithNext() { return true; }

        @Override
        public void draw(PageCanvas page, int y) {
            for (FormattedCharSequence line : this.lines) {
                page.g.text(page.font, line, page.x + (Page.WIDTH - page.font.width(line)) / 2, y, PageCanvas.ACCENT, false);
                y += 10;
            }
            page.sprite(page.x + 9, y, 0, 200, 112, 5);
        }
    }

    record Label(Component text) implements PageBlock {
        @Override public int height() { return 11; }
        @Override public boolean keepWithNext() { return true; }
        @Override public void draw(PageCanvas page, int y) { page.textUpTo(this.text, page.x, y, Page.WIDTH, PageCanvas.ACCENT); }
    }

    record Line(FormattedCharSequence text, int color, boolean keepWithNext) implements PageBlock {
        @Override public int height() { return LINE_HEIGHT; }
        @Override public void draw(PageCanvas page, int y) { page.g.text(page.font, this.text, page.x, y, this.color, false); }
    }

    record Gap(int height) implements PageBlock {
        @Override public boolean isGap() { return true; }
        @Override public void draw(PageCanvas page, int y) {}
    }

    record NewPage() implements PageBlock {
        @Override public int height() { return 0; }
        @Override public void draw(PageCanvas page, int y) {}
    }

    record ItemText(ItemStack icon, List<FormattedCharSequence> lines) implements PageBlock {
        static final int INDENT = 22;

        @Override public int height() { return Math.max(18, this.lines.size() * LINE_HEIGHT) + 3; }

        @Override
        public void draw(PageCanvas page, int y) {
            page.slotItem(this.icon, page.x, y);
            int textY = y + Math.max(0, (18 - this.lines.size() * LINE_HEIGHT) / 2 + 1);
            for (FormattedCharSequence line : this.lines) {
                page.g.text(page.font, line, page.x + INDENT, textY, PageCanvas.INK, false);
                textY += LINE_HEIGHT;
            }
        }
    }

    record Items(List<List<ItemStack>> slots) implements PageBlock {
        static final int PER_ROW = 7;

        static List<PageBlock> rows(List<List<ItemStack>> slots) {
            List<PageBlock> rows = new ArrayList<>();
            for (int i = 0; i < slots.size(); i += PER_ROW) {
                rows.add(new Items(List.copyOf(slots.subList(i, Math.min(slots.size(), i + PER_ROW)))));
            }
            return rows;
        }

        static List<PageBlock> of(List<ItemStack> stacks) {
            return rows(stacks.stream().map(List::of).toList());
        }

        @Override public int height() { return 18; }

        @Override
        public void draw(PageCanvas page, int y) {
            for (int i = 0; i < this.slots.size(); i++) page.slotItem(this.slots.get(i), page.x + 2 + i * 18, y);
        }
    }

    record Crafting(List<List<ItemStack>> grid, List<ItemStack> result) implements PageBlock {
        static Crafting of(RecipeDisplay display, ContextMap context) {
            List<List<ItemStack>> grid = new ArrayList<>();
            for (int i = 0; i < 9; i++) grid.add(List.of());
            if (display instanceof ShapedCraftingRecipeDisplay shaped) {
                int left = (3 - shaped.width()) / 2;
                int top = (3 - shaped.height()) / 2;
                for (int i = 0; i < shaped.ingredients().size(); i++) {
                    int slot = (top + i / shaped.width()) * 3 + left + i % shaped.width();
                    grid.set(slot, stacks(shaped.ingredients().get(i), context));
                }
            } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
                for (int i = 0; i < shapeless.ingredients().size() && i < 9; i++) grid.set(i, stacks(shapeless.ingredients().get(i), context));
            }
            return new Crafting(List.copyOf(grid), stacks(display.result(), context));
        }

        private static List<ItemStack> stacks(SlotDisplay slot, ContextMap context) {
            return slot.resolveForStacks(context).stream().filter(stack -> !stack.isEmpty()).toList();
        }

        @Override public int height() { return 58; }

        @Override
        public void draw(PageCanvas page, int y) {
            int x = page.x + 10;
            for (int i = 0; i < 9; i++) page.slotItem(this.grid.get(i), x + i % 3 * 18, y + 1 + i / 3 * 18);
            page.sprite(x + 60, y + 21, 182, 200, 22, 15);
            page.panel(x + 86, y + 15, 26, 26);
            if (!this.result.isEmpty()) page.item(this.result.getFirst(), x + 91, y + 20);
        }
    }

    record Fusion(ForgeRecipe recipe) implements PageBlock {
        @Override public int height() { return 34 + 10 * Math.max(1, this.rows().size()); }

        private List<FormattedCharSequence> rows() {
            Minecraft minecraft = Minecraft.getInstance();
            return Discoveries.conditionLines(minecraft.player, this.recipe).stream()
                    .flatMap(line -> minecraft.font.split(line, Page.WIDTH - 28).stream()).toList();
        }

        @Override
        public void draw(PageCanvas page, int y) {
            int x = page.x;
            page.golem(this.recipe.parentA(), x, y, 24, 29);
            page.golem(this.recipe.parentB(), x + 26, y, 24, 29);
            page.text(Component.literal("+"), x + 51, y + 11, PageCanvas.MUTED);
            page.slotItem(new ItemStack(this.recipe.catalyst()), x + 58, y + 6);
            page.sprite(x + 79, y + 8, 182, 200, 22, 15);
            page.golem(this.recipe.result(), x + 104, y, 26, 29);
            Component chance = Component.literal(Math.round(this.recipe.chance() * 100) + "%");
            page.text(chance, x + 1, y + 32, PageCanvas.INK);
            List<FormattedCharSequence> rows = this.rows();
            for (int i = 0; i < rows.size(); i++) {
                page.g.text(page.font, rows.get(i), x + 28, y + 32 + i * 10, PageCanvas.MUTED, false);
            }
        }
    }

    record Change(ItemStack from, ItemStack to, Component note, @Nullable GolemType by) implements PageBlock {
        Change(ItemStack from, ItemStack to, Component note) {
            this(from, to, note, null);
        }

        @Override public int height() { return this.by == null ? 19 : 32; }

        @Override
        public void draw(PageCanvas page, int y) {
            int top = this.by == null ? y : y + 6;
            page.slotItem(this.from, page.x, top);
            page.sprite(page.x + 20, top + 2, 182, 200, 22, 15);
            page.slotItem(this.to, page.x + 44, top);
            page.textUpTo(this.note, page.x + 66, top + 5, Page.WIDTH - 66, PageCanvas.MUTED);
            if (this.by != null) page.golem(this.by, page.x + 104, y, 26, 29);
        }
    }

    record Link(ItemStack icon, Component title, int height, Runnable action) implements PageBlock {
        @Override
        public void draw(PageCanvas page, int y) {
            boolean hovered = page.hovers(page.x, y, Page.WIDTH, this.height);
            if (hovered) page.g.fill(page.x, y, page.x + Page.WIDTH, y + this.height, 0x28B0733C);
            page.g.item(this.icon, page.x + 2, y + (this.height - 16) / 2);
            page.textUpTo(this.title, page.x + 23, y + (this.height - 8) / 2, Page.WIDTH - 25, hovered ? PageCanvas.ACCENT : PageCanvas.INK);
            page.onClick(page.x, y, Page.WIDTH, this.height, this.action);
        }
    }

    record Portrait(GolemType type, boolean withNumbers) implements PageBlock {
        private static final Identifier HEART_BACK = Identifier.withDefaultNamespace("hud/heart/container");
        private static final Identifier HEART = Identifier.withDefaultNamespace("hud/heart/full");
        private static final Identifier ARMOR = Identifier.withDefaultNamespace("hud/armor_full");

        @Override public int height() { return 78; }

        @Override
        public void draw(PageCanvas page, int y) {
            int x = this.withNumbers ? page.x : page.x + (Page.WIDTH - 60) / 2;
            page.panel(x, y, 60, 74);
            if (page.still) page.screen.golemView().draw(page.g, this.type, x + 1, y + 1, 58, 72);
            if (!this.withNumbers) return;

            int tx = page.x + 68;
            page.text(Component.translatable("codex.resourcefulgolems.tier", this.type.tier()), tx, y + 4, PageCanvas.ACCENT);
            page.g.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_BACK, tx, y + 19, 9, 9);
            page.g.blitSprite(RenderPipelines.GUI_TEXTURED, HEART, tx, y + 19, 9, 9);
            page.text(Component.literal(Integer.toString((int) this.type.maxHealth())), tx + 13, y + 20, PageCanvas.INK);
            page.tooltip(tx, y + 18, 60, 11, Component.translatable("codex.resourcefulgolems.health"));
            page.g.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR, tx, y + 32, 9, 9);
            page.text(Component.literal(Integer.toString((int) this.type.armor())), tx + 13, y + 33, PageCanvas.INK);
            page.tooltip(tx, y + 31, 60, 11, Component.translatable("codex.resourcefulgolems.armor"));
            page.text(Component.literal("×" + String.format(Locale.ROOT, "%.2f", this.type.workTimeMultiplier()).replaceAll("\\.?0+$", "")),
                    tx + 13, y + 46, PageCanvas.INK);
            page.g.item(new ItemStack(CLOCK), tx - 4, y + 42);
            page.tooltip(tx - 4, y + 43, 64, 13, Component.translatable("codex.resourcefulgolems.work_time"));
        }
    }

    record Structure(Blueprint blueprint) implements PageBlock {
        private static final int VIEW_HEIGHT = 100;

        @Override public int height() { return VIEW_HEIGHT + 38; }

        @Override
        public void draw(PageCanvas page, int y) {
            CodexScreen screen = page.screen;
            page.panel(page.x, y, Page.WIDTH, VIEW_HEIGHT);
            if (page.still) {
                screen.addDragArea(page.x, y, Page.WIDTH, VIEW_HEIGHT);
                float scale = 19.0F * 3 / Math.max(Blueprint.WIDTH, this.blueprint.height());
                page.g.submitPictureInPictureRenderState(new StructureView.State(this.blueprint, screen.layer(), screen.yaw(), screen.pitch(),
                        page.x + 1, y + 1, Page.WIDTH - 2, VIEW_HEIGHT - 2, scale, page.g.peekScissorStack()));
            }
            int size = this.blueprint.height();
            int buttonY = y + VIEW_HEIGHT + 4;
            int all = Page.WIDTH - size * 18;
            page.button(Component.translatable("codex.resourcefulgolems.all_layers"), page.x, buttonY, all - 2, 14,
                    screen.layer() == StructureView.ALL_LAYERS, () -> screen.showLayer(StructureView.ALL_LAYERS));
            for (int i = 0; i < size; i++) {
                int layer = i;
                page.button(Component.literal(Integer.toString(i + 1)), page.x + all + i * 18, buttonY, 18 - (i + 1 < size ? 2 : 0), 14,
                        screen.layer() == layer, () -> screen.showLayer(layer));
            }
            boolean shown = MultiblockHologram.isActive(this.blueprint);
            page.button(Component.translatable(shown ? "codex.resourcefulgolems.hide_in_world" : "codex.resourcefulgolems.show_in_world"),
                    page.x, buttonY + 17, Page.WIDTH, 14, shown, () -> {
                        if (shown) {
                            MultiblockHologram.clear();
                        } else {
                            MultiblockHologram.activate(this.blueprint);
                            screen.onClose();
                        }
                    });
        }
    }
}
