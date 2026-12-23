package ua.soran57.resourcefulgolems.client;

import net.minecraft.client.Minecraft;
import ua.soran57.resourcefulgolems.client.codex.CodexScreen;

public final class ClientHooks {
    private ClientHooks() {}

    public static void openCodex() {
//? if >=26.2 {
        Minecraft.getInstance().gui.setScreen(new CodexScreen());
//?} else {
        /*Minecraft.getInstance().setScreen(new CodexScreen());
*///?}
    }
}
