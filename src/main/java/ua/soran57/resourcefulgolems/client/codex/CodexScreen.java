package ua.soran57.resourcefulgolems.client.codex;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import ua.soran57.resourcefulgolems.client.ClientConfig;
import ua.soran57.resourcefulgolems.client.render.GolemView;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

public final class CodexScreen extends Screen {
    private static final int WIDTH = 312;
    private static final int HEIGHT = 196;
    private static final int SPINE = WIDTH / 2;
    private static final int PAPER_TOP = 8;
    private static final int BOOKMARK_TOP = PAPER_TOP - 5;
    private static final int PAPER_HEIGHT = 178;
    private static final int PAPER_WIDTH = 145;
    private static final int TEXT_LEFT = 16;
    static final int TEXT_RIGHT = 166;
    static final int TEXT_TOP = 15;
    private static final int NAVIGATION_Y = 172;
    private static final int TAB_WIDTH = 26;
    static final int TAB_STEP = 23;
    private static final int RIBBON_STEP = 21;
    private static final int MAX_BOOKMARKS = 7;
    private static final int MAX_HISTORY = 64;
    static final long TURN_MILLIS = 320;

    record Place(@Nullable String chapter, @Nullable String entry, int spread) {
        static final Place INDEX = new Place(null, null, 0);

        Place at(int spread) { return new Place(this.chapter, this.entry, spread); }
        boolean sameText(Place other) { return this.at(0).equals(other.at(0)); }
    }

    record Turn(Place from, List<Page> fromPages, boolean forward, long start) {}

    private record ClickArea(int x, int y, int w, int h, Runnable action) {}

    static Place place = Place.INDEX;
    static final Deque<Place> BACK = new ArrayDeque<>();
    private static final Deque<Place> FORWARD = new ArrayDeque<>();

    private final GolemView golemView = new GolemView();
    private final List<ClickArea> clickAreas = new ArrayList<>();
    private @Nullable Book book;
    private @Nullable EditBox search;
    String query = "";
    List<Page> results = List.of();
    @Nullable Turn turn;
    private double wheel;

    int layer = StructureView.ALL_LAYERS;
    private float yaw = 215.0F;
    private float pitch = 28.0F;
    private boolean turnedByHand;
    private long lastFrame = Util.getMillis();
    private int @Nullable [] dragArea;
    private boolean dragging;

    public CodexScreen() {
        super(Component.translatable("item.resourcefulgolems.golem_codex"));
    }

    Book book() {
        if (this.book == null) this.book = new Book(this, this.font, this.minecraft.level);
        return this.book;
    }

    GolemView golemView() { return this.golemView; }
    @Nullable String openEntry() { return place.entry; }
    int layer() { return this.layer; }
    float yaw() { return this.yaw; }
    float pitch() { return this.pitch; }

    void showLayer(int layer) {
        this.layer = layer;
        this.click();
    }

    void addClickArea(int x, int y, int w, int h, Runnable action) {
        this.clickAreas.add(new ClickArea(x, y, w, h, action));
    }

    void addDragArea(int x, int y, int w, int h) {
        this.dragArea = new int[] {x, y, w, h};
    }

    void openChapter(String id) { this.go(new Place(id, null, 0)); }

    void openEntry(String id) {
        Book.Entry entry = this.book().entry(id);
        if (entry != null) this.go(new Place(entry.chapter(), id, 0));
    }

    List<Page> pagesOf(Place at) {
        Book.Entry entry = at.entry != null ? this.book().entry(at.entry) : null;
        if (entry != null) return entry.pages();
        Book.Chapter chapter = at.chapter != null ? this.book().chapter(at.chapter) : null;
        List<Page> pages = chapter != null ? chapter.pages() : this.book().indexPages();
        if (this.query.isBlank()) return pages;
        List<Page> found = new ArrayList<>();
        found.add(pages.getFirst());
        found.addAll(this.results);
        return found;
    }

    int spreads(Place at) {
        return Math.max(1, (this.pagesOf(at).size() + 1) / 2);
    }

    private void go(Place next) {
        if (next.equals(place)) return;
        BACK.push(place);
        if (BACK.size() > MAX_HISTORY) BACK.removeLast();
        FORWARD.clear();
        this.turnTo(next, true);
    }

    private void goBack() {
        if (!BACK.isEmpty()) {
            FORWARD.push(place);
            this.turnTo(BACK.pop(), false);
        } else if (place.entry != null) {
            this.turnTo(new Place(place.chapter, null, 0), false);
        } else if (place.chapter != null) {
            this.turnTo(Place.INDEX, false);
        }
    }

    private void goForward() {
        if (FORWARD.isEmpty()) return;
        BACK.push(place);
        this.turnTo(FORWARD.pop(), true);
    }

    private void turnTo(Place next, boolean forward) {
        List<Page> before = this.pagesOf(place);
        Place from = place;
        boolean keepsSearch = next.entry == null && next.sameText(from);
        place = next.at(Mth.clamp(next.spread, 0, this.spreads(next) - 1));
        if (!keepsSearch && !this.query.isEmpty()) this.clearSearch();
        if (ClientConfig.CODEX_PAGE_TURNING.getAsBoolean()) this.turn = new Turn(from, before, forward, Util.getMillis());
        this.updateSearchField();
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    private boolean canTurn(int by) {
        int spread = place.spread + by;
        return spread >= 0 && spread < this.spreads(place) || this.neighbour(by) != null;
    }

    private void turnPage(int by) {
        int spread = place.spread + by;
        if (spread >= 0 && spread < this.spreads(place)) {
            this.turnTo(place.at(spread), by > 0);
            return;
        }
        Book.Entry neighbour = this.neighbour(by);
        if (neighbour != null) {
            Place next = new Place(neighbour.chapter(), neighbour.id(), 0);
            this.turnTo(by > 0 ? next : next.at(this.spreads(next) - 1), by > 0);
        }
    }

    private Book.@Nullable Entry neighbour(int by) {
        Book.Entry entry = place.entry != null ? this.book().entry(place.entry) : null;
        Book.Chapter chapter = entry != null ? this.book().chapter(entry.chapter()) : null;
        if (chapter == null) return null;
        int index = chapter.entries().indexOf(entry) + by;
        return index >= 0 && index < chapter.entries().size() ? chapter.entries().get(index) : null;
    }

    private void click() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    int left() { return (this.width - WIDTH) / 2; }
    int top() { return (this.height - HEIGHT) / 2; }

    @Override
    protected void init() {
        this.book();
        if (place.entry != null && this.book().entry(place.entry) == null || place.chapter != null && this.book().chapter(place.chapter) == null) {
            place = Place.INDEX;
        }
        place = place.at(Mth.clamp(place.spread, 0, this.spreads(place) - 1));

        Component hint = Component.translatable("codex.resourcefulgolems.search");
        EditBox box = new EditBox(this.font, this.left() + TEXT_LEFT + 16, this.top() + TEXT_TOP + Page.HEIGHT - 12, Page.WIDTH - 20, 10, hint);
        box.setBordered(false);
        box.setTextShadow(false);
        box.setTextColor(PageCanvas.INK);
        box.setMaxLength(40);
        box.setValue(this.query);
        box.setResponder(this::searchFor);
        this.search = this.addRenderableWidget(box);
        this.updateSearchField();
    }

    private void searchFor(String text) {
        this.query = text;
        this.results = text.isBlank() ? List.of() : this.book().search(text);
        place = place.at(0);
    }

    private void clearSearch() {
        this.query = "";
        this.results = List.of();
        if (this.search != null) this.search.setValue("");
    }

    private boolean hasSearchField() {
        return place.entry == null && place.spread == 0;
    }

    void updateSearchField() {
        if (this.search == null) return;
        this.search.setVisible(this.hasSearchField());
        if (!this.hasSearchField()) {
            this.search.setFocused(false);
            if (this.getFocused() == this.search) this.setFocused(null);
        }
    }

    private void startSearch() {
        if (!this.hasSearchField()) this.go(Place.INDEX);
        if (this.search != null) this.setFocused(this.search);
    }

    private static String write(Place at) {
        return (at.chapter == null ? "" : at.chapter) + "/" + (at.entry == null ? "" : at.entry) + "/" + at.spread;
    }

    private @Nullable Place read(String bookmark) {
        String[] parts = bookmark.split("/", -1);
        if (parts.length != 3 || !parts[2].matches("\\d{1,3}")) return null;
        Place at = new Place(parts[0].isEmpty() ? null : parts[0], parts[1].isEmpty() ? null : parts[1], Integer.parseInt(parts[2]));
        if (at.chapter != null && this.book().chapter(at.chapter) == null || at.entry != null && this.book().entry(at.entry) == null) return null;
        return at;
    }

    private static List<String> bookmarks() {
        return new ArrayList<>(ClientConfig.CODEX_BOOKMARKS.get());
    }

    private void toggleBookmark() {
        List<String> bookmarks = bookmarks();
        String here = write(place);
        if (!bookmarks.remove(here)) {
            if (bookmarks.size() >= MAX_BOOKMARKS) bookmarks.removeFirst();
            bookmarks.add(here);
        }
        ClientConfig.CODEX_BOOKMARKS.set(bookmarks);
        ClientConfig.CODEX_BOOKMARKS.save();
        this.click();
    }

    private Component titleOf(Place at) {
        if (at.entry != null) return this.book().entry(at.entry).title();
        return at.chapter != null ? this.book().chapter(at.chapter).title() : Component.translatable("codex.resourcefulgolems.index");
    }

    private ItemStack iconOf(Place at) {
        if (at.entry != null) return this.book().entry(at.entry).icon();
        return at.chapter != null ? this.book().chapter(at.chapter).icon() : new ItemStack(ModRegistries.GOLEM_CODEX.get());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        super.extractBackground(g, mouseX, mouseY, a);
        this.clickAreas.clear();
        this.dragArea = null;
        long now = Util.getMillis();
        if (!this.turnedByHand) this.yaw += (now - this.lastFrame) * 0.012F;
        this.lastFrame = now;

        int x = this.left();
        int y = this.top();
        this.drawTabs(g, x, y, mouseX, mouseY);
        this.drawRibbons(g, x, y, mouseX, mouseY);
        PageCanvas.sprite(g, x, y, 0, 0, WIDTH, HEIGHT);

        float progress = this.turn == null ? 1.0F : Mth.clamp((now - this.turn.start) / (float) TURN_MILLIS, 0.0F, 1.0F);
        if (progress >= 1.0F) this.turn = null;
        if (this.turn != null) {
            this.drawTurning(g, x, y, this.turn, progress * progress * (3.0F - 2.0F * progress));
        } else {
            this.drawPage(g, x, y, this.pagesOf(place), place, false, mouseX, mouseY, true);
            this.drawPage(g, x, y, this.pagesOf(place), place, true, mouseX, mouseY, true);
            this.drawNavigation(g, x, y, mouseX, mouseY);
        }
    }

    private void drawPage(GuiGraphicsExtractor g, int x, int y, List<Page> pages, Place at, boolean right, int mouseX, int mouseY, boolean still) {
        PageCanvas canvas = new PageCanvas(g, this.font, this, x + (right ? TEXT_RIGHT : TEXT_LEFT), y + TEXT_TOP, mouseX, mouseY, still);
        int index = at.spread * 2 + (right ? 1 : 0);
        if (index < pages.size()) pages.get(index).draw(canvas);
        if (!right && at.entry == null && at.spread == 0) {
            int fieldY = canvas.y + Page.HEIGHT - 16;
            canvas.panel(canvas.x, fieldY, Page.WIDTH, 15);
            canvas.sprite(canvas.x + 3, fieldY + 3, 208, 200, 9, 9);
            if (this.query.isEmpty() && (this.search == null || !this.search.isFocused())) {
                canvas.text(Component.translatable("codex.resourcefulgolems.search"), canvas.x + 16, fieldY + 4, PageCanvas.MUTED);
            }
        }
        int count = pages.size();
        if (right && count > 2) {
            Component number = Component.literal((at.spread + 1) + " / " + (count + 1) / 2);
            canvas.text(number, canvas.x + (Page.WIDTH - this.font.width(number)) / 2, y + NAVIGATION_Y + 2, PageCanvas.MUTED);
        }
    }

    private void drawTurning(GuiGraphicsExtractor g, int x, int y, Turn turn, float progress) {
        List<Page> to = this.pagesOf(place);
        boolean forward = turn.forward;
        this.drawPage(g, x, y, forward ? turn.fromPages : to, forward ? turn.from : place, false, 0, 0, false);
        this.drawPage(g, x, y, forward ? to : turn.fromPages, forward ? place : turn.from, true, 0, 0, false);

        float width = (float) Math.cos(progress * Math.PI);
        boolean firstHalf = width > 0;
        boolean onRight = firstHalf == forward;
        width = Math.max(0.02F, Math.abs(width));
        int spine = x + SPINE;
        int reach = Math.round(PAPER_WIDTH * width);

        g.nextStratum();
        for (int i = 0; i < 10; i++) {
            int alpha = (int) ((10 - i) * 5 * (1 - width * 0.6F)) << 24;
            int edge = onRight ? spine + reach + i : spine - reach - i - 1;
            if (reach + i < PAPER_WIDTH) g.fill(edge, y + PAPER_TOP, edge + 1, y + PAPER_TOP + PAPER_HEIGHT, alpha);
        }
        g.pose().pushMatrix();
        g.pose().translate(spine, 0.0F);
        g.pose().scale(width, 1.0F);
        g.pose().translate(-spine, 0.0F);
        int paperX = onRight ? SPINE : SPINE - PAPER_WIDTH;
        PageCanvas.sprite(g, x + paperX, y + PAPER_TOP, paperX, PAPER_TOP, PAPER_WIDTH, PAPER_HEIGHT);
        this.drawPage(g, x, y, firstHalf ? turn.fromPages : to, firstHalf ? turn.from : place, onRight, 0, 0, false);
        g.nextStratum();
        g.fill(x + paperX, y + PAPER_TOP, x + paperX + PAPER_WIDTH, y + PAPER_TOP + PAPER_HEIGHT, (int) (70 * (1 - width)) << 24 | 0x2A1A0C);
        g.pose().popMatrix();
    }

    private void drawTabs(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        this.drawTab(g, x, y + 12, Place.INDEX, place.chapter == null, mouseX, mouseY);
        int i = 1;
        for (Book.Chapter chapter : this.book().chapters()) {
            this.drawTab(g, x, y + 12 + i++ * TAB_STEP, new Place(chapter.id(), null, 0), chapter.id().equals(place.chapter), mouseX, mouseY);
        }
    }

    private void drawTab(GuiGraphicsExtractor g, int x, int y, Place target, boolean open, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x - 21 && mouseX < x + 1 && mouseY >= y && mouseY < y + 20;
        int tabX = x - (open || hovered ? 22 : 19);
        PageCanvas.sprite(g, tabX, y, 320, open ? 24 : 0, TAB_WIDTH, 20);
        g.item(this.iconOf(target), tabX + 3, y + 2);
        this.link(g, x - 22, y, 23, 20, target, hovered, mouseX, mouseY);
    }

    private void drawRibbons(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        int right = x + WIDTH;
        int ribbonY = y + 14;
        for (String bookmark : bookmarks()) {
            Place target = this.read(bookmark);
            if (target == null) continue;
            boolean hovered = mouseX >= right - 1 && mouseX < right + 23 && mouseY >= ribbonY && mouseY < ribbonY + 18;
            boolean open = target.equals(place);
            int ribbonX = right - (open || hovered ? 2 : 5);
            PageCanvas.sprite(g, ribbonX, ribbonY, 350, open ? 24 : 0, TAB_WIDTH, 18);
            g.item(this.iconOf(target), ribbonX + 4, ribbonY + 1);
            this.link(g, right - 1, ribbonY, 24, 18, target, hovered, mouseX, mouseY);
            ribbonY += RIBBON_STEP;
        }
    }

    private void link(GuiGraphicsExtractor g, int x, int y, int w, int h, Place target, boolean hovered, int mouseX, int mouseY) {
        if (hovered) {
            g.setTooltipForNextFrame(this.font, this.titleOf(target), mouseX, mouseY);
            g.requestCursor(CursorTypes.POINTING_HAND);
        }
        this.addClickArea(x, y, w, h, () -> this.go(target));
    }

    private void drawNavigation(GuiGraphicsExtractor g, int x, int y, int mouseX, int mouseY) {
        int buttonY = y + NAVIGATION_Y;
        if (this.canTurn(-1)) this.navigationButton(g, x + 15, buttonY, 18, 142, "previous_page", mouseX, mouseY, () -> this.turnPage(-1));
        if (this.canTurn(1)) this.navigationButton(g, x + WIDTH - 33, buttonY, 18, 120, "next_page", mouseX, mouseY, () -> this.turnPage(1));
        if (!place.equals(Place.INDEX)) this.navigationButton(g, x + TEXT_LEFT + 58, buttonY, 14, 164, "back", mouseX, mouseY, this::goBack);

        boolean marked = bookmarks().contains(write(place));
        int markX = x + WIDTH - 20;
        int markY = y + BOOKMARK_TOP - (marked || !this.isOver(mouseX, mouseY, markX, y) ? 1 : 0);
        boolean hovered = this.isOver(mouseX, mouseY, markX, y);
        PageCanvas.sprite(g, markX, markY, marked ? 232 : 220, 200, 9, 13);
        if (hovered) {
            g.setTooltipForNextFrame(this.font, Component.translatable("codex.resourcefulgolems." + (marked ? "remove_bookmark" : "add_bookmark")), mouseX, mouseY);
            g.requestCursor(CursorTypes.POINTING_HAND);
        }
        this.addClickArea(markX, y + BOOKMARK_TOP, 9, 13, this::toggleBookmark);
    }

    private boolean isOver(int mouseX, int mouseY, int markX, int y) {
        return inside(mouseX, mouseY, markX, y + BOOKMARK_TOP, 9, 13);
    }

    private void navigationButton(GuiGraphicsExtractor g, int x, int y, int w, int u, String tooltip, int mouseX, int mouseY, Runnable action) {
        boolean hovered = mouseX >= x - 2 && mouseX < x + w + 2 && mouseY >= y - 2 && mouseY < y + 13;
        PageCanvas.sprite(g, x, y, u, hovered ? 214 : 200, w, 11);
        if (hovered) {
            g.setTooltipForNextFrame(this.font, Component.translatable("codex.resourcefulgolems." + tooltip), mouseX, mouseY);
            g.requestCursor(CursorTypes.POINTING_HAND);
        }
        this.addClickArea(x - 2, y - 2, w + 4, 15, action);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.turn != null) return true;
        if (super.mouseClicked(event, doubleClick)) return true;
        switch (event.button()) {
            case InputConstants.MOUSE_BUTTON_LEFT -> {
                this.setFocused(null);
                for (ClickArea area : List.copyOf(this.clickAreas).reversed()) {
                    if (inside(event.x(), event.y(), area.x, area.y, area.w, area.h)) {
                        area.action.run();
                        return true;
                    }
                }
                this.dragging = this.dragArea != null
                        && inside(event.x(), event.y(), this.dragArea[0], this.dragArea[1], this.dragArea[2], this.dragArea[3]);
                return this.dragging;
            }
            case InputConstants.MOUSE_BUTTON_RIGHT, InputConstants.MOUSE_BUTTON_4 -> this.goBack();
            case InputConstants.MOUSE_BUTTON_5 -> this.goForward();
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.dragging) return super.mouseDragged(event, dx, dy);
        this.turnedByHand = true;
        this.yaw += (float) dx * 1.5F;
        this.pitch = Mth.clamp(this.pitch + (float) dy * 1.5F, -85.0F, 85.0F);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        this.wheel += scrollY;
        if (Math.abs(this.wheel) >= 1.0 && this.turn == null) {
            int by = this.wheel > 0 ? -1 : 1;
            this.wheel = 0;
            int spread = place.spread + by;
            if (spread >= 0 && spread < this.spreads(place)) this.turnTo(place.at(spread), by > 0);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) return true;
        if (this.search != null && this.search.isFocused()) return false;
        switch (event.key()) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_PAGEUP -> this.turnPage(-1);
            case InputConstants.KEY_RIGHT, InputConstants.KEY_PAGEDOWN -> this.turnPage(1);
            case InputConstants.KEY_BACKSPACE -> this.goBack();
            case InputConstants.KEY_HOME -> this.go(Place.INDEX);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.search != null && !this.search.isFocused() && event.isAllowedChatCharacter() && !Character.isWhitespace(event.codepoint())) {
            this.startSearch();
        }
        return super.charTyped(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
