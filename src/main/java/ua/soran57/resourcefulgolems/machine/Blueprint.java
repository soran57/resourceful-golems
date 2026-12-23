package ua.soran57.resourcefulgolems.machine;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import ua.soran57.resourcefulgolems.depot.GolemDepotBlock;

public enum Blueprint {
    FOUNDRY("crucible"),
    GREAT_FOUNDRY("blast_furnace"),
    GUILD("guild_hall");

    public static final int WIDTH = 5;

    public record Cell(int x, int y, int z, char key, int part) {
        public boolean isController() { return this.key == '@'; }
        public boolean isDepot() { return this.key == 'G'; }
        public boolean isLava() { return this.key == 'L'; }
    }

    private static final List<Cell> PARTS = new ArrayList<>();
    private static final List<Blueprint> PART_OWNERS = new ArrayList<>();

    static {
        for (Blueprint blueprint : values()) blueprint.read();
    }

    private final String file;
    private final List<Cell> cells = new ArrayList<>();
    private final Map<Character, Identifier> key = new HashMap<>();
    private Cell controller;
    private Vec3i center;
    private Vec3 smoke;
    private int height;

    Blueprint(String file) {
        this.file = file;
    }

    private void read() {
        String path = "/resourcefulgolems/multiblocks/" + this.file + ".json";
        try (InputStream stream = Blueprint.class.getResourceAsStream(path)) {
            if (stream == null) throw new IllegalStateException("Missing " + path);
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                this.read(JsonParser.parseReader(reader).getAsJsonObject());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read " + path, e);
        }
    }

    private void read(JsonObject json) {
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("key").entrySet()) {
            this.key.put(entry.getKey().charAt(0), Identifier.parse(entry.getValue().getAsString()));
        }
        JsonArray layers = json.getAsJsonArray("layers");
        this.height = layers.size();
        for (int y = 0; y < this.height; y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    char what = row.charAt(x);
                    if (what == '.') continue;
                    int part = what == '@' || what == 'G' ? -1 : PARTS.size();
                    Cell cell = new Cell(x, y, z, what, part);
                    this.cells.add(cell);
                    if (cell.isController()) this.controller = cell;
                    if (part >= 0) {
                        PARTS.add(cell);
                        PART_OWNERS.add(this);
                    }
                }
            }
        }
        JsonArray at = json.getAsJsonArray("center");
        this.center = new Vec3i(at.get(0).getAsInt(), at.get(1).getAsInt(), at.get(2).getAsInt());
        JsonArray puff = json.getAsJsonArray("smoke");
        this.smoke = new Vec3(puff.get(0).getAsDouble(), puff.get(1).getAsDouble(), puff.get(2).getAsDouble());
    }

    public static int totalParts() { return PARTS.size(); }
    public static Cell part(int number) { return PARTS.get(number); }
    public static Blueprint ofPart(int number) { return PART_OWNERS.get(number); }

    public List<Cell> cells() { return this.cells; }
    public Cell controller() { return this.controller; }
    public int height() { return this.height; }

    public Block block(Cell cell) {
        return BuiltInRegistries.BLOCK.getValue(this.key.get(cell.key()));
    }

    public Block controllerBlock() { return this.block(this.controller); }

    public BlockPos pos(BlockPos at, Direction facing, Cell cell) {
        return this.pos(at, facing, cell.x(), cell.y(), cell.z());
    }

    private BlockPos pos(BlockPos at, Direction facing, int x, int y, int z) {
        return at.relative(facing, z - this.controller.z()).relative(facing.getCounterClockWise(), x - this.controller.x())
                .above(y - this.controller.y());
    }

    public BlockPos controllerPos(BlockPos at, Direction facing, Cell cell) {
        return at.relative(facing, this.controller.z() - cell.z()).relative(facing.getCounterClockWise(), this.controller.x() - cell.x())
                .above(this.controller.y() - cell.y());
    }

    public BlockPos center(BlockPos at, Direction facing) {
        return this.pos(at, facing, this.center.getX(), this.center.getY(), this.center.getZ());
    }

    public BoundingBox bounds(BlockPos at, Direction facing) {
        return BoundingBox.fromCorners(this.pos(at, facing, 0, 0, 0), this.pos(at, facing, WIDTH - 1, this.height - 1, WIDTH - 1));
    }

    public Vec3 smoke(BlockPos at, Direction facing) {
        Direction right = facing.getCounterClockWise();
        double x = this.smoke.x - this.controller.x() - 0.5;
        double z = this.smoke.z - this.controller.z() - 0.5;
        return new Vec3(at.getX() + 0.5 + right.getStepX() * x + facing.getStepX() * z,
                at.getY() + this.smoke.y - this.controller.y(),
                at.getZ() + 0.5 + right.getStepZ() * x + facing.getStepZ() * z);
    }

    public BlockState stateFor(Cell cell, Direction facing) {
        BlockState state = this.block(cell).defaultBlockState();
        return cell.isController() ? state.setValue(MachineBlock.FACING, facing) : state;
    }

    public void build(Level level, BlockPos at, Direction facing) {
        for (int pass = 0; pass < 3; pass++) {
            for (Cell cell : this.cells) {
                if ((cell.isController() ? 2 : cell.isLava() ? 1 : 0) != pass) continue;
                level.setBlock(this.pos(at, facing, cell), this.stateFor(cell, facing), Block.UPDATE_ALL);
            }
        }
    }

    public BlockState stateAt(Cell cell) {
        BlockState state = this.stateFor(cell, Direction.SOUTH);
        if (!ConnectedCasing.joins(state)) return state;
        for (Direction dir : Direction.values()) {
            boolean joined = false;
            for (Cell other : this.cells) {
                if (other.x() == cell.x() + dir.getStepX() && other.y() == cell.y() + dir.getStepY() && other.z() == cell.z() + dir.getStepZ()) {
                    joined = ConnectedCasing.joins(this.block(other).defaultBlockState());
                    break;
                }
            }
            state = state.setValue(ConnectedCasing.side(dir), joined);
        }
        return state;
    }

    public boolean isRight(Cell cell, Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (cell.isDepot()) return state.getBlock() instanceof GolemDepotBlock;
        if (cell.isLava()) return state.is(Blocks.LAVA) && state.getFluidState().isSource();
        return state.is(this.block(cell));
    }

    public List<ItemStack> materials() {
        Map<Block, Integer> counts = new LinkedHashMap<>();
        counts.put(this.controllerBlock(), 1);
        this.cells.stream().filter(cell -> !cell.isController())
                .sorted(Comparator.comparingInt(Cell::key))
                .forEach(cell -> counts.merge(this.block(cell), 1, Integer::sum));
        List<ItemStack> list = new ArrayList<>();
        counts.forEach((block, count) -> {
            if (block == Blocks.LAVA) {
                list.add(new ItemStack(Items.LAVA_BUCKET, count));
                return;
            }
            for (int left = count; left > 0; left -= 64) list.add(new ItemStack(block, Math.min(left, 64)));
        });
        return list;
    }
}
