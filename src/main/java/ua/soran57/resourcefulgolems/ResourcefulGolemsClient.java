package ua.soran57.resourcefulgolems;

import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import ua.soran57.resourcefulgolems.client.screen.AutoForgeScreen;
import ua.soran57.resourcefulgolems.client.ClientConfig;
import ua.soran57.resourcefulgolems.client.screen.EnergyCellScreen;
import ua.soran57.resourcefulgolems.client.screen.FoundryScreen;
import ua.soran57.resourcefulgolems.client.screen.GolemDepotScreen;
import ua.soran57.resourcefulgolems.client.screen.GolemGeneratorScreen;
import ua.soran57.resourcefulgolems.client.screen.GolemGuildScreen;
import ua.soran57.resourcefulgolems.client.screen.GolemSmelterScreen;
import ua.soran57.resourcefulgolems.client.render.GolemTint;
import ua.soran57.resourcefulgolems.client.render.MultiblockHologram;
import ua.soran57.resourcefulgolems.client.render.ResourceGolemRenderer;
import ua.soran57.resourcefulgolems.client.screen.ShardVaultScreen;
import ua.soran57.resourcefulgolems.client.screen.SlagProcessorScreen;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

@Mod(value = ResourcefulGolems.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ResourcefulGolems.MODID, value = Dist.CLIENT)
public class ResourcefulGolemsClient {
    public ResourcefulGolemsClient(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistries.RESOURCE_GOLEM.get(), ResourceGolemRenderer::new);
    }

    @SubscribeEvent
    static void onRegisterItemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "golem_color"), GolemTint.MAP_CODEC);
    }

    @SubscribeEvent
    static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistries.GOLEM_DEPOT_MENU.get(), GolemDepotScreen::new);
        event.register(ModRegistries.GOLEM_GENERATOR_MENU.get(), GolemGeneratorScreen::new);
        event.register(ModRegistries.ENERGY_CELL_MENU.get(), EnergyCellScreen::new);
        event.register(ModRegistries.GOLEM_SMELTER_MENU.get(), GolemSmelterScreen::new);
        event.register(ModRegistries.SLAG_PROCESSOR_MENU.get(), SlagProcessorScreen::new);
        event.register(ModRegistries.AUTO_FORGE_MENU.get(), AutoForgeScreen::new);
        event.register(ModRegistries.SHARD_VAULT_MENU.get(), ShardVaultScreen::new);
        event.register(ModRegistries.FOUNDRY_MENU.get(), FoundryScreen::new);
        event.register(ModRegistries.GOLEM_GUILD_MENU.get(), GolemGuildScreen::new);
    }

    @SubscribeEvent
    static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        MultiblockHologram.onSubmitGeometry(event);
    }
}
