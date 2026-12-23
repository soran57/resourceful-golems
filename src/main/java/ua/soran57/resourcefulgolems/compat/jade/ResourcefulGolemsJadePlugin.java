package ua.soran57.resourcefulgolems.compat.jade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import ua.soran57.resourcefulgolems.ResourcefulGolems;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlock;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlockEntity;
import ua.soran57.resourcefulgolems.energy.EnergyCellBlock;
import ua.soran57.resourcefulgolems.energy.EnergyCellBlockEntity;
import ua.soran57.resourcefulgolems.energy.GolemGeneratorBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.AutoForgeBlockEntity;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlock;
import ua.soran57.resourcefulgolems.golemforge.GolemForgeBlockEntity;
import ua.soran57.resourcefulgolems.foundry.FoundryControllerBlockEntity;
import ua.soran57.resourcefulgolems.golem.data.GolemTrait;
import ua.soran57.resourcefulgolems.golem.JointWear;
import ua.soran57.resourcefulgolems.golem.ResourceGolem;
import ua.soran57.resourcefulgolems.guild.GolemGuildBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineBlock;
import ua.soran57.resourcefulgolems.machine.MachineBlockEntity;
import ua.soran57.resourcefulgolems.machine.MachineStatus;
import ua.soran57.resourcefulgolems.machine.StructurePartBlock;

@WailaPlugin(ResourcefulGolems.MODID)
public final class ResourcefulGolemsJadePlugin implements IWailaPlugin {
    static final Identifier MACHINE_UID = Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "machine_info");
    static final Identifier GOLEM_UID = Identifier.fromNamespaceAndPath(ResourcefulGolems.MODID, "golem_info");

    @Override
    public void register(IWailaCommonRegistration reg) {
        reg.registerBlockDataProvider(MachineDataProvider.INSTANCE, MachineBlockEntity.class);
        reg.registerBlockDataProvider(MachineDataProvider.INSTANCE, EnergyCellBlockEntity.class);
        reg.registerBlockDataProvider(MachineDataProvider.INSTANCE, GolemForgeBlockEntity.class);
        reg.registerBlockDataProvider(MachineDataProvider.INSTANCE, StructurePartBlock.class);
        reg.registerEntityDataProvider(GolemDataProvider.INSTANCE, ResourceGolem.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration reg) {
        reg.registerBlockComponent(MachineClientProvider.INSTANCE, MachineBlock.class);
        reg.registerBlockComponent(MachineClientProvider.INSTANCE, GolemDepotBlock.class);
        reg.registerBlockComponent(MachineClientProvider.INSTANCE, EnergyCellBlock.class);
        reg.registerBlockComponent(MachineClientProvider.INSTANCE, GolemForgeBlock.class);
        reg.registerBlockComponent(MachineClientProvider.INSTANCE, StructurePartBlock.class);
        reg.registerEntityComponent(GolemClientProvider.INSTANCE, ResourceGolem.class);
    }

    private enum GolemDataProvider implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override public Identifier getUid() { return GOLEM_UID; }

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (!(accessor.getEntity() instanceof ResourceGolem rg)) return;
            data.putInt("tier", rg.getGolemType().tier());
            data.putInt("wear", rg.getWear().ordinal());
            data.putBoolean("greased", rg.isGreased());
            if (rg.getAdditive() != null) data.putString("additive", rg.getAdditive().id());
            data.putInt("cooldown", rg.getForgeCooldown());
            data.putInt("supercharge", rg.getSuperchargedTicks());
            data.putBoolean("gathered", rg.hasGatheredShard());
            BlockPos dp = rg.getDepotPos();
            if (dp != null) data.putString("depot", dp.toShortString());
        }
    }

    private enum GolemClientProvider implements IEntityComponentProvider {
        INSTANCE;

        @Override public Identifier getUid() { return GOLEM_UID; }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("tier")) return;
            int tier = data.getIntOr("tier", 1);
            JointWear wear = JointWear.byOrdinal(data.getIntOr("wear", 0));
            GolemTrait additive = GolemTrait.byId(data.getStringOr("additive", ""));
            tooltip.add(Component.translatable("tooltip.resourcefulgolems.golem.tier", tier).withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("  ")).append(wear.describe().copy().withStyle(ChatFormatting.GRAY)));
            if (data.getBooleanOr("greased", false)) tooltip.add(Component.translatable("tooltip.resourcefulgolems.greased").withStyle(ChatFormatting.YELLOW));
            if (additive != null) tooltip.add(additive.describe().copy().withStyle(ChatFormatting.GOLD));
            if (data.getBooleanOr("gathered", false)) {
                tooltip.add(Component.translatable("jade.resourcefulgolems.carrying_shard").withStyle(ChatFormatting.AQUA));
            }
            int cd = data.getIntOr("cooldown", 0);
            if (cd > 0) {
                tooltip.add(Component.translatable("message.resourcefulgolems.scanner.cooldown", cd / 20).withStyle(ChatFormatting.YELLOW));
            }
            int sc = data.getIntOr("supercharge", 0);
            if (sc > 0) {
                tooltip.add(Component.translatable("message.resourcefulgolems.scanner.supercharged", sc / 20).withStyle(ChatFormatting.AQUA));
            }
            String depot = data.getStringOr("depot", "");
            if (!depot.isEmpty()) {
                tooltip.add(Component.translatable("message.resourcefulgolems.scanner.depot", depot).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    private enum MachineDataProvider implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override public Identifier getUid() { return MACHINE_UID; }

        private static BlockEntity resolveTarget(BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be == null && accessor.getBlock() instanceof StructurePartBlock) {
                return StructurePartBlock.controller(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
            }
            return be;
        }

        private static void appendMachine(CompoundTag tag, MachineBlockEntity machine) {
            tag.putString("kind", "machine");
            tag.putInt("status", machine.status().ordinal());
            tag.putInt("fe", machine.fePerTick());
            tag.putBoolean("eject", machine.isAutoEject());
            if (machine.progressTotal() > 0) tag.putInt("pct", Math.clamp(machine.progress() * 100L / machine.progressTotal(), 0, 100));
            switch (machine) {
                case GolemDepotBlockEntity depot -> {
                    tag.putInt("occ", depot.getOccupantCount());
                    tag.putInt("max", depot.maxOccupants());
                    tag.putInt("rod", depot.getRodBoost());
                    tag.putString("list", String.join(",", depot.describeOccupants()));
                }
                case GolemGeneratorBlockEntity generator -> tag.putBoolean("makes_fe", true);
                case AutoForgeBlockEntity forge -> tag.putInt("chance", forge.getChancePercent());
                case FoundryControllerBlockEntity foundry -> {
                    tag.putInt("missing", foundry.isFormed() ? 0 : foundry.countMissing());
                    tag.putBoolean("void", foundry.isVoidSlag());
                }
                case GolemGuildBlockEntity guild -> {
                    tag.putInt("missing", guild.isFormed() ? 0 : guild.countMissing());
                    tag.putInt("occ", guild.getGolemCount());
                    tag.putInt("max", guild.maxGolems());
                    tag.putBoolean("compact", guild.isCompactBlocks());
                    tag.putInt("rod", guild.getRodBoost());
                }
                default -> {}
            }
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            BlockEntity be = resolveTarget(accessor);
            if (be instanceof MachineBlockEntity machine) {
                appendMachine(tag, machine);
            } else if (be instanceof EnergyCellBlockEntity c) {
                tag.putString("kind", "cell");
                tag.putBoolean("push", c.isPushOutput());
                tag.putInt("delta", c.getDeltaPerTick());
            } else if (be instanceof GolemForgeBlockEntity fg) {
                tag.putString("kind", "forge");
                tag.putBoolean("boost", fg.getEnergyStored() >= GolemForgeBlockEntity.BOOST_COST);
                if (fg.getPreferredA() != null && fg.getPreferredB() != null) {
                    tag.putString("pairA", fg.getPreferredA().id());
                    tag.putString("pairB", fg.getPreferredB().id());
                }
            }
        }
    }

    private enum MachineClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override public Identifier getUid() { return MACHINE_UID; }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag tag = accessor.getServerData();
            String kind = tag.getStringOr("kind", "");
            switch (kind) {
                case "machine" -> appendMachine(tooltip, tag);
                case "cell" -> {
                    boolean push = tag.getBooleanOr("push", true);
                    int delta = tag.getIntOr("delta", 0);
                    tooltip.add(Component.translatable(push ? "gui.resourcefulgolems.cell_push" : "gui.resourcefulgolems.cell_buffer")
                            .withStyle(push ? ChatFormatting.AQUA : ChatFormatting.GOLD)
                            .append(Component.literal(String.format("  (%+d FE/t)", delta))
                                    .withStyle(delta >= 0 ? ChatFormatting.GREEN : ChatFormatting.YELLOW)));
                }
                case "forge" -> {
                    if (tag.getBooleanOr("boost", false)) {
                        tooltip.add(Component.translatable("jade.resourcefulgolems.fe_boost").withStyle(ChatFormatting.AQUA));
                    }
                    String a = tag.getStringOr("pairA", "");
                    String b = tag.getStringOr("pairB", "");
                    if (!a.isEmpty() && !b.isEmpty()) {
                        tooltip.add(Component.translatable("message.resourcefulgolems.wrench.pair_set",
                                Component.translatable("golemtype.resourcefulgolems." + a),
                                Component.translatable("golemtype.resourcefulgolems." + b)).withStyle(ChatFormatting.GOLD));
                    }
                }
                default -> {}
            }
        }

        private static void appendMachine(ITooltip tooltip, CompoundTag tag) {
            int missing = tag.getIntOr("missing", 0);
            if (missing > 0) {
                tooltip.add(Component.translatable("message.resourcefulgolems.scanner.missing", missing).withStyle(ChatFormatting.RED));
                return;
            }
            MachineStatus status = MachineStatus.byOrdinal(tag.getIntOr("status", 0));
            boolean working = status == MachineStatus.WORKING;
            MutableComponent line = status.label().copy()
                    .withStyle(working ? ChatFormatting.GREEN : status.isProblem() ? ChatFormatting.RED : ChatFormatting.GRAY);
            if (working && tag.contains("pct")) line.append(Component.literal("  " + tag.getIntOr("pct", 0) + "%").withStyle(ChatFormatting.WHITE));
            int fe = tag.getIntOr("fe", 0);
            if (working && fe > 0) {
                line.append(Component.literal((tag.getBooleanOr("makes_fe", false) ? "  +" : "  -") + fe + " FE/t").withStyle(ChatFormatting.AQUA));
            }
            tooltip.add(line);

            if (tag.contains("max")) {
                tooltip.add(Component.translatable("message.resourcefulgolems.scanner.occupants", tag.getIntOr("occ", 0), tag.getIntOr("max", 0))
                        .withStyle(ChatFormatting.GOLD));
            }
            String golems = tag.getStringOr("list", "");
            if (!golems.isEmpty()) {
                for (String golem : golems.split(",")) {
                    String[] parts = golem.split(":", 2);
                    tooltip.add(Component.literal(" ").append(Component.translatable("golemtype.resourcefulgolems." + parts[0]))
                            .append(" " + (parts.length > 1 ? parts[1] : "0") + "%").withStyle(ChatFormatting.GRAY));
                }
            }
            int chance = tag.getIntOr("chance", 0);
            if (chance > 0) tooltip.add(Component.translatable("jade.resourcefulgolems.chance", chance).withStyle(ChatFormatting.GOLD));
            if (tag.getBooleanOr("void", false)) tooltip.add(Component.translatable("gui.resourcefulgolems.void_on").withStyle(ChatFormatting.YELLOW));
            if (tag.getBooleanOr("compact", false)) tooltip.add(Component.translatable("gui.resourcefulgolems.compact_on").withStyle(ChatFormatting.AQUA));
            int rod = tag.getIntOr("rod", 0);
            if (rod > 0) {
                tooltip.add(Component.translatable(rod == 2 ? "gui.resourcefulgolems.rod_storm" : "gui.resourcefulgolems.rod_passive")
                        .withStyle(rod == 2 ? ChatFormatting.AQUA : ChatFormatting.YELLOW));
            }
            if (tag.getBooleanOr("eject", false)) {
                tooltip.add(Component.translatable("gui.resourcefulgolems.eject_on").withStyle(ChatFormatting.DARK_AQUA));
            }
        }
    }
}
