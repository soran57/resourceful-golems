package ua.soran57.resourcefulgolems.client.codex;

interface PageBlock {
    int height();

    void draw(PageCanvas page, int y);

    default boolean keepWithNext() {
        return false;
    }

    default boolean isGap() {
        return false;
    }
}
