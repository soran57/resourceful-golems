package ua.soran57.resourcefulgolems;

import java.util.List;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import ua.soran57.resourcefulgolems.energy.EnergyNetwork;
import ua.soran57.resourcefulgolems.golem.AncientStatueLoot;
import ua.soran57.resourcefulgolems.golem.Discoveries;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MultiblockBlockEntity;
import ua.soran57.resourcefulgolems.machine.StructurePartBlock;
import ua.soran57.resourcefulgolems.registry.ModRegistries;

@Mod(ResourcefulGolems.MODID)
public class ResourcefulGolems {
    public static final String MODID = "resourcefulgolems";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ResourcefulGolems(IEventBus modEventBus, ModContainer modContainer) {
        ModRegistries.register(modEventBus);
        Discoveries.ATTACHMENTS.register(modEventBus);
        AncientStatueLoot.SERIALIZERS.register(modEventBus);
        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(this::registerCapabilities);
//? if >=26.3 {
        modContainer.registerConfig(ModConfig.Type.SYNCED, Config.SPEC);
//?} else {
        /*modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
*///?}
    }

    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModRegistries.RESOURCE_GOLEM.get(), ResourceGolem.createAttributes().build());
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (var machine : List.of(ModRegistries.GOLEM_DEPOT_BE, ModRegistries.GOLEM_GENERATOR_BE, ModRegistries.GOLEM_SMELTER_BE,
                ModRegistries.SLAG_PROCESSOR_BE, ModRegistries.AUTO_FORGE_BE, ModRegistries.FOUNDRY_CONTROLLER_BE, ModRegistries.GOLEM_GUILD_BE)) {
            event.registerBlockEntity(Capabilities.Item.BLOCK, machine.get(), ResourcefulGolems::itemAccess);
            if (machine != ModRegistries.GOLEM_DEPOT_BE) {
                event.registerBlockEntity(Capabilities.Energy.BLOCK, machine.get(), (be, side) -> be.energy);
            }
        }
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModRegistries.ENERGY_CELL_BE.get(), (cell, side) -> cell.energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ModRegistries.GOLEM_FORGE_BE.get(), (forge, side) -> forge.energy);

        event.registerBlockEntity(Capabilities.Item.BLOCK, ModRegistries.SHARD_VAULT_BE.get(), (vault, side) -> vault.storage);

        event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, be, side) ->
                level instanceof ServerLevel serverLevel ? new EnergyNetwork.Inlet(serverLevel, pos.immutable(), side) : null,
                ModRegistries.ENERGY_CONDUIT.get());

        event.registerBlock(Capabilities.Item.BLOCK, (level, pos, state, be, side) -> {
            MultiblockBlockEntity controller = StructurePartBlock.controller(level, pos, state);
            return controller != null ? itemAccess(controller, side) : null;
        }, ModRegistries.STRUCTURE_PART.get());
        event.registerBlock(Capabilities.Energy.BLOCK, (level, pos, state, be, side) -> {
            MultiblockBlockEntity controller = StructurePartBlock.controller(level, pos, state);
            return controller != null ? controller.energy : null;
        }, ModRegistries.STRUCTURE_PART.get());
    }

    private static ResourceHandler<ItemResource> itemAccess(MachineBlockEntity machine, @Nullable Direction side) {
        return new WorldlyContainerWrapper(machine, side == null ? Direction.DOWN : side);
    }
}
