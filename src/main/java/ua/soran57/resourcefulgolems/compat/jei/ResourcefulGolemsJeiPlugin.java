package ua.soran57.resourcefulgolems.compat.jei;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.inputs.IJeiInputHandler;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ItemLike;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.Config;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.client.screen.AutoForgeScreen;
import ua.soran57.resourcefulgolems.client.screen.FoundryScreen;
import ua.soran57.resourcefulgolems.client.screen.GolemGeneratorScreen;
import ua.soran57.resourcefulgolems.client.screen.GolemSmelterScreen;
import ua.soran57.resourcefulgolems.client.render.GolemView;
import ua.soran57.resourcefulgolems.client.screen.PanelScreen;
import ua.soran57.resourcefulgolems.client.screen.SlagProcessorScreen;
import ua.soran57.resourcefulgolems.client.codex.StructureView;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeMenu;
import ua.soran57.resourcefulgolems.golemforge.ForgeRecipe;
import ua.soran57.resourcefulgolems.foundry.FoundryControllerBlockEntity;
import ua.soran57.resourcefulgolems.foundry.FoundryMenu;
import ua.soran57.resourcefulgolems.golem.BlockMutation;
import ua.soran57.resourcefulgolems.golem.Discoveries;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.machine.Blueprint;
import ua.soran57.resourcefulgolems.registry.ModRegistries;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterBlockEntity;
import ua.soran57.resourcefulgolems.smelter.GolemSmelterMenu;
import ua.soran57.resourcefulgolems.smelter.ShardSmelting;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorBlockEntity;
import ua.soran57.resourcefulgolems.smelter.SlagProcessorMenu;

@JeiPlugin
public final class ResourcefulGolemsJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "jei_plugin");

    public record SmeltEntry(GolemType type, boolean shardBlock, ItemStack input, ItemStack smelterOut, ItemStack foundryOut, int ticks) {}
    public record SlagDrop(ItemStack stack, String chanceText) {}
    public record SlagEntry(List<SlagDrop> drops) {}
    public record FuelEntry(ItemStack fuel, int burnTicks, int totalFe) {}

    public static final IRecipeType<ForgeRecipe> MUTATION_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "golem_mutation", ForgeRecipe.class);
    public static final IRecipeType<GolemType> GATHER_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "golem_gathering", GolemType.class);
    public static final IRecipeType<SmeltEntry> SMELT_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "shard_smelting", SmeltEntry.class);
    public static final IRecipeType<SlagEntry> SLAG_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "slag_processing", SlagEntry.class);
    public static final IRecipeType<BlockMutation> BLOCK_MUT_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "block_mutation", BlockMutation.class);
    public static final IRecipeType<FuelEntry> FUEL_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "generator_fuel", FuelEntry.class);
    public static final IRecipeType<Blueprint> MULTIBLOCK_TYPE =
            IRecipeType.create(ResourcefulGolems.MODID, "multiblock", Blueprint.class);

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerFromDataComponentTypes(ModRegistries.GOLEM_GREASE.get(), ModRegistries.GREASE_ADDITIVE.get());
    }

    static @Nullable IJeiRuntime runtime;

    @Override
    public void onRuntimeAvailable(IJeiRuntime jei) { runtime = jei; }

    private static final IIngredientRenderer<ItemStack> GOLEM = new IIngredientRenderer<>() {
        private final GolemView view = new GolemView();

        @Override
        public void render(GuiGraphicsExtractor g, ItemStack statue) {
            GolemType type = GolemType.byStatue(statue);
            if (type == null) return;
            Vector2f at = g.pose().transformPosition(new Vector2f());
            this.view.drawStill(g, type, Math.round(at.x), Math.round(at.y), this.getWidth(), this.getHeight());
        }

        @Override
        public List<Component> getTooltip(ItemStack statue, TooltipFlag flag) {
            return Screen.getTooltipFromItem(Minecraft.getInstance(), statue);
        }

        @Override public int getWidth() { return 26; }
        @Override public int getHeight() { return 32; }
    };

    private static void golem(IRecipeSlotBuilder slot, GolemType type) {
        slot.setCustomRenderer(VanillaTypes.ITEM_STACK, GOLEM).add(new ItemStack(type.statue()));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new MutationCategory(gui),
                new GatherCategory(gui),
                new SmeltCategory(gui),
                new SlagCategory(gui),
                new BlockMutationCategory(gui),
                new FuelCategory(gui),
                new MultiblockCategory(gui)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(MUTATION_TYPE, ForgeRecipe.all());
        registration.addRecipes(GATHER_TYPE, GolemType.available());
        registration.addRecipes(BLOCK_MUT_TYPE, BlockMutation.all());
        registration.addRecipes(MULTIBLOCK_TYPE, List.of(Blueprint.values()));

        List<SmeltEntry> smelts = new ArrayList<>();
        for (GolemType t : GolemType.available()) {
            ItemStack out1 = t.smeltResult();
            ItemStack out2 = t.smeltResult();
            out2.setCount(Math.min(out2.getMaxStackSize(), out2.getCount() * FoundryControllerBlockEntity.OUTPUT_MULTIPLIER));
            smelts.add(new SmeltEntry(t, false, new ItemStack(t.shard(), t.smeltInput()), out1, out2, ShardSmelting.smeltTicks(t)));

            ItemStack bOut1 = t.smeltResult();
            bOut1.setCount(Math.min(bOut1.getMaxStackSize(), bOut1.getCount() * 9));
            ItemStack bOut2 = t.smeltResult();
            bOut2.setCount(Math.min(bOut2.getMaxStackSize(), bOut2.getCount() * 9 * FoundryControllerBlockEntity.OUTPUT_MULTIPLIER));
            smelts.add(new SmeltEntry(t, true, new ItemStack(t.shardBlock(), t.smeltInput()), bOut1, bOut2, (int) (ShardSmelting.smeltTicks(t) * 3.5)));
        }
        registration.addRecipes(SMELT_TYPE, smelts);

        registration.addRecipes(SLAG_TYPE, List.of(new SlagEntry(List.of(
                new SlagDrop(new ItemStack(Items.IRON_NUGGET, 2), "25% (2-3)"),
                new SlagDrop(new ItemStack(Items.COPPER_NUGGET, 2), "23% (2-4)"),
                new SlagDrop(new ItemStack(Items.COAL, 1), "16%"),
                new SlagDrop(new ItemStack(Items.REDSTONE, 1), "12% (1-2)"),
                new SlagDrop(new ItemStack(Items.GOLD_NUGGET, 1), "10% (1-2)"),
                new SlagDrop(new ItemStack(Items.QUARTZ, 1), "7%"),
                new SlagDrop(new ItemStack(Items.LAPIS_LAZULI, 2), "5%"),
                new SlagDrop(new ItemStack(Items.DIAMOND, 1), "1%"),
                new SlagDrop(new ItemStack(Items.EMERALD, 1), "1%")
        ))));

        int feRate = Config.GENERATOR_FE_PER_TICK.getAsInt();
        registration.addRecipes(FUEL_TYPE, List.of(
                new FuelEntry(new ItemStack(GolemType.COAL.shard()), 800, 800 * feRate),
                new FuelEntry(new ItemStack(ModRegistries.GOLEM_SLAG.get()), 400, 400 * feRate),
                new FuelEntry(new ItemStack(Items.COAL), 1600, 1600 * feRate),
                new FuelEntry(new ItemStack(Items.CHARCOAL), 1600, 1600 * feRate),
                new FuelEntry(new ItemStack(Items.BLAZE_ROD), 2400, 2400 * feRate),
                new FuelEntry(new ItemStack(Items.COAL_BLOCK), 16000, 16000 * feRate),
                new FuelEntry(new ItemStack(Items.LAVA_BUCKET), 20000, 20000 * feRate)
        ));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        reg.addCraftingStation(MUTATION_TYPE, ModRegistries.GOLEM_FORGE_ITEM.get(), ModRegistries.AUTO_FORGE_ITEM.get());
        reg.addCraftingStation(GATHER_TYPE,
                ModRegistries.GOLEM_DEPOT_ITEM.get(), ModRegistries.IRON_GOLEM_DEPOT_ITEM.get(),
                ModRegistries.GOLD_GOLEM_DEPOT_ITEM.get(), ModRegistries.DIAMOND_GOLEM_DEPOT_ITEM.get(),
                ModRegistries.GOLEM_GUILD_CONTROLLER_ITEM.get());
        reg.addCraftingStation(SMELT_TYPE, ModRegistries.GOLEM_SMELTER_ITEM.get(), ModRegistries.FOUNDRY_CONTROLLER_ITEM.get());
        reg.addCraftingStation(SLAG_TYPE, ModRegistries.SLAG_PROCESSOR_ITEM.get());
        reg.addCraftingStation(BLOCK_MUT_TYPE,
                ModRegistries.GOLEM_DEPOT_ITEM.get(), ModRegistries.IRON_GOLEM_DEPOT_ITEM.get(),
                ModRegistries.GOLD_GOLEM_DEPOT_ITEM.get(), ModRegistries.DIAMOND_GOLEM_DEPOT_ITEM.get());
        reg.addCraftingStation(FUEL_TYPE, ModRegistries.GOLEM_GENERATOR_ITEM.get());
        reg.addCraftingStation(MULTIBLOCK_TYPE, ModRegistries.FOUNDRY_CONTROLLER_ITEM.get(), ModRegistries.GOLEM_GUILD_CONTROLLER_ITEM.get());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration reg) {
        reg.addRecipeClickArea(AutoForgeScreen.class, AutoForgeScreen.ARROW_X, AutoForgeScreen.ARROW_Y - 4, 24, 24, MUTATION_TYPE);
        reg.addRecipeClickArea(GolemSmelterScreen.class, GolemSmelterScreen.ARROW_X, GolemSmelterScreen.ARROW_Y - 4, 24, 24, SMELT_TYPE);
        reg.addRecipeClickArea(FoundryScreen.class, FoundryScreen.ARROW_X, FoundryScreen.ARROW_Y, 16, 12, SMELT_TYPE);
        reg.addRecipeClickArea(SlagProcessorScreen.class, SlagProcessorScreen.ARROW_X, SlagProcessorScreen.ARROW_Y - 4, 24, 24, SLAG_TYPE);
        reg.addRecipeClickArea(GolemGeneratorScreen.class, GolemGeneratorScreen.FLAME_X, GolemGeneratorScreen.FLAME_Y, 14, 14, FUEL_TYPE);
        reg.addGenericGuiContainerHandler(PanelScreen.class, new IGuiContainerHandler<PanelScreen<?>>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(PanelScreen<?> screen) {
                return screen.sidePanels();
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration reg) {
        reg.addRecipeTransferHandler(AutoForgeMenu.class, ModRegistries.AUTO_FORGE_MENU.get(),
                MUTATION_TYPE, 0, 3, AutoForgeBlockEntity.SLOTS, 36);
        reg.addRecipeTransferHandler(GolemSmelterMenu.class, ModRegistries.GOLEM_SMELTER_MENU.get(),
                SMELT_TYPE, 0, 1, GolemSmelterBlockEntity.SLOTS, 36);
        reg.addRecipeTransferHandler(FoundryMenu.class, ModRegistries.FOUNDRY_MENU.get(),
                SMELT_TYPE, 0, FoundryControllerBlockEntity.INPUT_SLOTS, FoundryControllerBlockEntity.SLOTS, 36);
        reg.addRecipeTransferHandler(SlagProcessorMenu.class, ModRegistries.SLAG_PROCESSOR_MENU.get(),
                SLAG_TYPE, 0, 1, SlagProcessorBlockEntity.SLOTS, 36);
    }

    private abstract static class Category<T> extends AbstractRecipeCategory<T> {
        static final int WIDTH = 140;
        private static final int TEXT = 0xFF404040;
        private static final int MUTED = 0xFF808080;
        final IDrawable arrow;

        Category(IGuiHelper gui, IRecipeType<T> type, String title, ItemLike icon, int height) {
            super(type, Component.translatable("jei.resourcefulgolems." + title), gui.createDrawableItemLike(icon), WIDTH, height);
            this.arrow = gui.getRecipeArrow();
        }

        static void text(GuiGraphicsExtractor g, String text, int middle, int y) {
            Font font = Minecraft.getInstance().font;
            g.text(font, text, middle - font.width(text) / 2, y, TEXT, false);
        }

        void note(GuiGraphicsExtractor g, Component note, int y) {
            Font font = Minecraft.getInstance().font;
            List<FormattedCharSequence> lines = font.split(note, WIDTH);
            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get(i);
                g.text(font, line, (WIDTH - font.width(line)) / 2, y + 9 * i, TEXT, false);
            }
        }

        void note(GuiGraphicsExtractor g, Component note) {
            Font font = Minecraft.getInstance().font;
            List<FormattedCharSequence> lines = font.split(note, WIDTH);
            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get(i);
                g.text(font, line, (WIDTH - font.width(line)) / 2, this.getHeight() - 9 * (lines.size() - i), MUTED, false);
            }
        }
    }

    private static String percent(double share) {
        return Math.round(share * 100) + "%";
    }

    private static final class MutationCategory extends Category<ForgeRecipe> {
        MutationCategory(IGuiHelper gui) { super(gui, MUTATION_TYPE, "mutation", ModRegistries.AUTO_FORGE_ITEM.get(), 68); }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, ForgeRecipe r, IFocusGroup focuses) {
            golem(b.addInputSlot(0, 6), r.parentA());
            golem(b.addInputSlot(32, 6), r.parentB());
            b.addInputSlot(67, 14).setStandardSlotBackground().add(new ItemStack(r.catalyst()));
            golem(b.addOutputSlot(114, 6), r.result());
        }

        @Override
        public void draw(ForgeRecipe r, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            text(g, "+", 29, 18);
            text(g, "+", 61, 18);
            this.arrow.draw(g, 88, 14);
            text(g, percent(r.chance()), 100, 5);
            this.note(g, Discoveries.conditions(Minecraft.getInstance().player, r));
        }
    }

    private static final class GatherCategory extends Category<GolemType> {
        GatherCategory(IGuiHelper gui) { super(gui, GATHER_TYPE, "gathering", ModRegistries.GOLEM_DEPOT_ITEM.get(), 44); }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, GolemType t, IFocusGroup focuses) {
            golem(b.addInputSlot(6, 0), t);
            b.addInputSlot(43, 9).setStandardSlotBackground().addItemStacks(t.sourceIcons());
            b.addOutputSlot(110, 9).setOutputSlotBackground().add(new ItemStack(t.shard()));
        }

        @Override
        public void draw(GolemType t, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            text(g, "+", 36, 13);
            this.arrow.draw(g, 71, 9);
            this.note(g, Component.translatable("codex.resourcefulgolems.tier", t.tier()));
        }
    }

    private static final class SmeltCategory extends Category<SmeltEntry> {
        SmeltCategory(IGuiHelper gui) { super(gui, SMELT_TYPE, "smelting", ModRegistries.GOLEM_SMELTER_ITEM.get(), 46); }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, SmeltEntry e, IFocusGroup focuses) {
            b.addInputSlot(1, 14).setStandardSlotBackground().add(e.input);
            b.addOutputSlot(57, 14).setStandardSlotBackground().add(e.smelterOut).addRichTooltipCallback((v, t) ->
                    t.add(ModRegistries.GOLEM_SMELTER.get().getName().withStyle(ChatFormatting.GRAY)));
            b.addOutputSlot(87, 14).setStandardSlotBackground().add(e.foundryOut).addRichTooltipCallback((v, t) ->
                    t.addAll(List.of(Component.translatable("codex.resourcefulgolems.entry.foundry").withStyle(ChatFormatting.GRAY),
                            Component.translatable("jei.resourcefulgolems.great_foundry", FoundryControllerBlockEntity.GREAT_OUTPUT_MULTIPLIER).withStyle(ChatFormatting.GRAY))));
            b.addOutputSlot(117, 14).setStandardSlotBackground().add(ShardSmelting.slag());
        }

        @Override
        public void draw(SmeltEntry e, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            this.arrow.draw(g, 25, 14);
            text(g, "×1", 65, 3);
            text(g, "×" + FoundryControllerBlockEntity.OUTPUT_MULTIPLIER, 95, 3);
            text(g, percent(ShardSmelting.SLAG_CHANCE), 125, 3);
            this.note(g, Component.translatable("jei.resourcefulgolems.cost", String.format(Locale.ROOT, "%.1f", e.ticks / 20.0),
                    e.ticks * Config.SMELTER_FE_PER_TICK.getAsInt()));
        }
    }

    private static final class SlagCategory extends Category<SlagEntry> {
        SlagCategory(IGuiHelper gui) { super(gui, SLAG_TYPE, "slag", ModRegistries.SLAG_PROCESSOR_ITEM.get(), 68); }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, SlagEntry e, IFocusGroup focuses) {
            b.addInputSlot(13, 20).setStandardSlotBackground().add(ShardSmelting.slag());
            for (int i = 0; i < e.drops.size(); i++) {
                SlagDrop drop = e.drops.get(i);
                b.addOutputSlot(75 + i % 3 * 18, 2 + i / 3 * 18).setStandardSlotBackground().add(drop.stack).addRichTooltipCallback((v, t) ->
                        t.add(Component.literal(drop.chanceText).withStyle(ChatFormatting.GRAY)));
            }
        }

        @Override
        public void draw(SlagEntry e, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            this.arrow.draw(g, 40, 20);
            this.note(g, Component.translatable("jei.resourcefulgolems.cost", SlagProcessorBlockEntity.PROCESS_TICKS / 20,
                    SlagProcessorBlockEntity.PROCESS_TICKS * Config.SLAG_PROCESSOR_FE_PER_TICK.getAsInt()));
        }
    }

    private static final class BlockMutationCategory extends Category<BlockMutation> {
        BlockMutationCategory(IGuiHelper gui) { super(gui, BLOCK_MUT_TYPE, "block_mutation", Items.IRON_ORE, 67); }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, BlockMutation m, IFocusGroup focuses) {
            golem(b.addInputSlot(6, 4), m.golem());
            b.addInputSlot(43, 13).setStandardSlotBackground().add(new ItemStack(m.input()));
            b.addOutputSlot(110, 13).setOutputSlotBackground().add(new ItemStack(m.output()));
        }

        @Override
        public void draw(BlockMutation m, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            text(g, "+", 36, 17);
            this.arrow.draw(g, 71, 13);
            text(g, percent(m.chance()), 83, 4);
            this.note(g, Component.translatable("jei.resourcefulgolems.block_mutation_hint"));
        }
    }

    private static final class MultiblockCategory extends Category<Blueprint> {
        private static final int HEIGHT = 128;
        private static final int VIEW_HEIGHT = 96;
        private static final int BUTTON = 16;

        private static final class Turn {
            private float yaw = 215.0F;
            private float pitch = 28.0F;
            private int layer = StructureView.ALL_LAYERS;
            private boolean byHand;
        }

        private final Map<Blueprint, Turn> turns = new EnumMap<>(Blueprint.class);

        MultiblockCategory(IGuiHelper gui) {
            super(gui, MULTIBLOCK_TYPE, "multiblock", ModRegistries.FOUNDRY_CASING_ITEM.get(), HEIGHT);
        }

        private Turn turn(Blueprint blueprint) {
            return this.turns.computeIfAbsent(blueprint, key -> new Turn());
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Blueprint blueprint, IFocusGroup focuses) {
            List<ItemStack> materials = blueprint.materials();
            int left = (WIDTH - materials.size() * 18) / 2 + 1;
            for (int i = 0; i < materials.size(); i++) {
                b.addInputSlot(left + i * 18, HEIGHT - 17).setStandardSlotBackground().add(materials.get(i));
            }
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).add(new ItemStack(blueprint.controllerBlock()));
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder extras, Blueprint blueprint, IFocusGroup focuses) {
            Turn turn = this.turn(blueprint);
            extras.addInputHandler(new IJeiInputHandler() {
                @Override
                public ScreenRectangle getArea() {
                    return new ScreenRectangle(0, 0, WIDTH, VIEW_HEIGHT);
                }

                @Override
                public boolean handleInput(double mouseX, double mouseY, IJeiUserInput input) {
                    if (input.getKey().getType() != InputConstants.Type.MOUSE || mouseX < WIDTH - BUTTON || mouseY >= BUTTON) return false;
                    if (!input.isSimulate()) {
                        turn.layer = turn.layer + 1 >= blueprint.height() ? StructureView.ALL_LAYERS : turn.layer + 1;
                    }
                    return true;
                }

                @Override
                public boolean handleMouseDragged(double mouseX, double mouseY, InputConstants.Key key, double dragX, double dragY) {
                    turn.byHand = true;
                    turn.yaw += (float) dragX * 1.5F;
                    turn.pitch = Mth.clamp(turn.pitch + (float) dragY * 1.5F, -85.0F, 85.0F);
                    return true;
                }
            });
        }

        @Override
        public void draw(Blueprint blueprint, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            Turn turn = this.turn(blueprint);
            float yaw = turn.byHand ? turn.yaw : turn.yaw + Util.getMillis() % 30_000L * 0.012F;
            g.fill(0, 0, WIDTH, VIEW_HEIGHT, 0xFF2A2A2A);
            StructureView.draw(g, blueprint, turn.layer, yaw, turn.pitch, 0, 0, WIDTH, VIEW_HEIGHT);
            boolean hovered = mx >= WIDTH - BUTTON && mx < WIDTH && my >= 0 && my < BUTTON;
            g.fill(WIDTH - BUTTON, 0, WIDTH, BUTTON, hovered ? 0xFF8F8F8F : 0xFF5A5A5A);
            String layer = turn.layer == StructureView.ALL_LAYERS ? "3D" : Integer.toString(turn.layer + 1);
            Font font = Minecraft.getInstance().font;
            g.text(font, layer, WIDTH - BUTTON / 2 - font.width(layer) / 2, 4, 0xFFFFFFFF, false);
            this.note(g, blueprint.controllerBlock().getName(), VIEW_HEIGHT + 3);
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, Blueprint blueprint, IRecipeSlotsView view, double mx, double my) {
            if (mx >= WIDTH - BUTTON && mx < WIDTH && my >= 0 && my < BUTTON) {
                tooltip.add(Component.translatable("jei.resourcefulgolems.layers"));
            }
        }
    }

    private static final class FuelCategory extends Category<FuelEntry> {
        private final IDrawable flame;

        FuelCategory(IGuiHelper gui) {
            super(gui, FUEL_TYPE, "fuel", ModRegistries.GOLEM_GENERATOR_ITEM.get(), 34);
            this.flame = gui.createAnimatedRecipeFlame(200);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, FuelEntry f, IFocusGroup focuses) {
            b.addInputSlot(13, 17).setStandardSlotBackground().add(f.fuel);
        }

        @Override
        public void draw(FuelEntry f, IRecipeSlotsView view, GuiGraphicsExtractor g, double mx, double my) {
            this.flame.draw(g, 14, 1);
            text(g, String.format(Locale.ROOT, "%,d FE", f.totalFe).replace(',', ' '), 84, 8);
            text(g, Component.translatable("jei.resourcefulgolems.seconds", f.burnTicks / 20).getString(), 84, 20);
        }
    }
}
