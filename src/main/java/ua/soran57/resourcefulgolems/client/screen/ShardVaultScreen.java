package ua.soran57.resourcefulgolems.client.screen;

import java.util.Arrays;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.golem.data.GolemType;
import ua.soran57.resourcefulgolems.vault.ShardVaultBlockEntity;
import ua.soran57.resourcefulgolems.vault.ShardVaultMenu;
import ua.soran57.resourcefulgolems.vault.VaultStorage;

public class ShardVaultScreen extends PanelScreen<ShardVaultMenu> {
    private static final int COLUMNS = 8;
    private static final int ROWS = 4;
    private static final int SHELF_X = 8;
    private static final int SHELF_Y = 18;
    private static final int BUTTON_WIDTH = 100;
    private static final int BUTTON_HEIGHT = 17;
    private static final int BUTTON_X = WIDTH - 7 - BUTTON_WIDTH;
    private static final int BUTTON_Y = SHELF_Y + ROWS * 18 + 2;

    private final ScrollBar scrollBar = new ScrollBar(SHELF_X + COLUMNS * 18 + 1, SHELF_Y - 1, ROWS * 18);
    private List<GolemType> shelves = List.of();

    public ShardVaultScreen(ShardVaultMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ShardVaultMenu.HEIGHT);
    }

    private static int shelfX(int index) { return SHELF_X + index % COLUMNS * 18; }
    private static int shelfY(int index) { return SHELF_Y + index / COLUMNS * 18; }

    private @Nullable GolemType shelfAt(double mouseX, double mouseY) {
        if (!GuiParts.hit(mouseX, mouseY, SHELF_X - 1, SHELF_Y - 1, COLUMNS * 18, ROWS * 18)) return null;
        int index = (this.scrollBar.row() + (int) (mouseY - SHELF_Y + 1) / 18) * COLUMNS + (int) (mouseX - SHELF_X + 1) / 18;
        return index < this.shelves.size() ? this.shelves.get(index) : null;
    }

    private void drawCount(GuiGraphicsExtractor g, int count, int x, int y) {
        String text = count < 10_000 ? Integer.toString(count) : count / 1000 + "." + count / 100 % 10 + "k";
        g.pose().pushMatrix();
        g.pose().translate(x + 16 - this.font.width(text) / 2.0F, y + 12);
        g.pose().scale(0.5F, 0.5F);
        g.text(this.font, text, 0, 0, 0xFFFFFFFF, true);
        g.pose().popMatrix();
    }

    @Override
    void drawMachine(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        this.shelves = Arrays.stream(GolemType.values()).filter(type -> type.isAvailable() || this.menu.count(type) > 0).toList();
        this.scrollBar.setHiddenRows((this.shelves.size() + COLUMNS - 1) / COLUMNS - ROWS);
        this.scrollBar.draw(g, x, y);
        GuiParts.button(g, this.font, x + BUTTON_X, y + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT, Component.translatable("gui.resourcefulgolems.store_all"),
                GuiParts.hit(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT));
        GolemType hovered = this.shelfAt(mouseX, mouseY);
        int first = this.scrollBar.row() * COLUMNS;
        for (int i = 0; i < COLUMNS * ROWS && first + i < this.shelves.size(); i++) {
            GolemType type = this.shelves.get(first + i);
            int left = x + shelfX(i);
            int top = y + shelfY(i);
            int count = this.menu.count(type);
            ItemStack shard = new ItemStack(type.shard());
            GuiParts.slot(g, "plain", left, top);
            g.item(shard, left, top);
            if (count == 0) g.fill(left, top, left + 16, top + 16, 0xB0000000 | GuiParts.DEEP);
            else this.drawCount(g, count, left, top);
            if (type == hovered) g.fill(left, top, left + 16, top + 16, 0x80FFFFFF);
        }
    }

    @Override
    void drawTooltips(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        GolemType type = shelfAt(mouseX, mouseY);
        if (type == null) return;
        g.setComponentTooltipForNextFrame(this.font, List.of(new ItemStack(type.shard()).getHoverName(),
                Component.literal(GuiParts.number(this.menu.count(type)) + " / " + GuiParts.number(ShardVaultBlockEntity.CAPACITY)).withStyle(ChatFormatting.GRAY),
                Component.translatable("gui.resourcefulgolems.vault_take").withStyle(ChatFormatting.DARK_GRAY),
                Component.translatable("gui.resourcefulgolems.vault_take_blocks").withStyle(ChatFormatting.DARK_GRAY),
                Component.translatable("gui.resourcefulgolems.vault_shift").withStyle(ChatFormatting.DARK_GRAY)), this.leftPos + mouseX, this.topPos + mouseY);
    }

    @Override
    boolean click(double mouseX, double mouseY, boolean backwards) {
        if (!backwards && this.scrollBar.press(mouseX, mouseY)) return true;
        if (!backwards && GuiParts.hit(mouseX, mouseY, BUTTON_X, BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)) {
            this.sendButton(ShardVaultMenu.BUTTON_STORE_ALL);
            return true;
        }
        GolemType type = this.shelfAt(mouseX, mouseY);
        if (type == null) return false;
        ItemStack carried = this.menu.getCarried();
        if (!carried.isEmpty()) {
            if (VaultStorage.typeOf(carried) != null) this.sendButton(backwards ? ShardVaultMenu.BUTTON_STORE_ONE : ShardVaultMenu.BUTTON_STORE_CARRIED);
        } else if (this.menu.count(type) > 0) {
            this.sendButton(ShardVaultMenu.takeButton(type, backwards, this.minecraft.hasShiftDown()));
        }
        return true;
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
        if (!GuiParts.hit(x - this.leftPos, y - this.topPos, SHELF_X - 1, SHELF_Y - 1, COLUMNS * 18 + 2 + ScrollBar.WIDTH, ROWS * 18)) {
            return super.mouseScrolled(x, y, scrollX, scrollY);
        }
        this.scrollBar.scroll(scrollY);
        return true;
    }

    static int[] middleOf(GolemType type) { return new int[] {shelfX(type.ordinal()) + 8, shelfY(type.ordinal()) + 8}; }
}
