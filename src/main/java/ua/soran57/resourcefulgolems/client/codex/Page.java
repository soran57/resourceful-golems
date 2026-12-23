package ua.soran57.resourcefulgolems.client.codex;

import java.util.ArrayList;
import java.util.List;

record Page(List<PageBlock> blocks, List<Integer> offsets) {
    static final int WIDTH = 130;
    static final int HEIGHT = 154;
    static final Page EMPTY = new Page(List.of(), List.of());

    void draw(PageCanvas canvas) {
        for (int i = 0; i < this.blocks.size(); i++) {
            this.blocks.get(i).draw(canvas, canvas.y + this.offsets.get(i));
        }
    }

    static List<Page> fill(List<PageBlock> blocks) {
        return fill(blocks, HEIGHT);
    }

    static List<Page> fill(List<PageBlock> blocks, int height) {
        List<Page> pages = new ArrayList<>();
        List<PageBlock> current = new ArrayList<>();
        List<Integer> offsets = new ArrayList<>();
        int y = 0;
        for (int i = 0; i < blocks.size(); i++) {
            PageBlock block = blocks.get(i);
            int needed = block.height();
            for (int next = i; blocks.get(next).keepWithNext() && next + 1 < blocks.size(); next++) {
                needed += blocks.get(next + 1).height();
            }
            if (y > 0 && y + needed > height && !block.isGap() || block instanceof Blocks.NewPage) {
                pages.add(new Page(List.copyOf(current), List.copyOf(offsets)));
                current.clear();
                offsets.clear();
                y = 0;
            }
            if (block instanceof Blocks.NewPage || y == 0 && block.isGap()) continue;
            current.add(block);
            offsets.add(y);
            y += block.height();
        }
        if (!current.isEmpty()) pages.add(new Page(List.copyOf(current), List.copyOf(offsets)));
        return List.copyOf(pages);
    }
}
