package br.codex.parasiteassistant.dimension;

import br.codex.parasiteassistant.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.Random;

/** Construtores procedurais de cada estética. Tudo cabe dentro da própria chunk (cada chunk = um lote 16x16), então nunca há escrita entre chunks. */
final class DimensionBuilders {
    private static final SimplexNoise NOISE = new SimplexNoise(new LegacyRandomSource(4242L));

    static double noise(double x, double z) { return NOISE.getValue(x, z); }
    static BlockState b(Block block) { return block.defaultBlockState(); }
    static BlockState leaves(Block block) { return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }
    static BlockState stair(Block block, Direction facing) { return block.defaultBlockState().setValue(StairBlock.FACING, facing); }

    static final class Ctx {
        final ChunkAccess chunk;
        final int bx, bz, cx, cz;
        final Random r;
        private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        Ctx(ChunkAccess chunk) {
            this.chunk = chunk;
            ChunkPos p = chunk.getPos();
            bx = p.getMinBlockX();
            bz = p.getMinBlockZ();
            cx = p.x;
            cz = p.z;
            r = new Random(p.x * 341873128712L ^ p.z * 132897987541L ^ 0x5DEECE66DL);
        }

        void set(int x, int y, int z, BlockState s) {
            if (x < 0 || x > 15 || z < 0 || z > 15 || y < 0 || y > 255) return;
            chunk.setBlockState(m.set(bx + x, y, bz + z), s, false);
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) set(x, y, z, s);
        }

        boolean is(int x, int y, int z, Block block) {
            if (x < 0 || x > 15 || z < 0 || z > 15 || y < 0 || y > 255) return false;
            return chunk.getBlockState(m.set(bx + x, y, bz + z)).is(block);
        }

        int hash(int salt) { return (int) ((cx * 73856093L ^ cz * 19349663L ^ salt * 83492791L) & 0x7fffffff); }
    }

    static int baseHeight(String kind, int x, int z) {
        return switch (kind) {
            case "dream" -> dreamH(x, z) + 1;
            case "fog" -> fogH(x, z) + 1;
            case "old" -> oldH(x, z) + 1;
            case "terror" -> terrorH(x, z) + 1;
            case "industrial" -> 41;
            default -> 64;
        };
    }

    static void build(String kind, ChunkAccess chunk, DistortedGenerator gen, RandomState rs) {
        Ctx c = new Ctx(chunk);
        switch (kind) {
            case "frutiger" -> frutiger(c);
            case "dream" -> dream(c);
            case "terror" -> terror(c);
            case "fog" -> fog(c);
            case "old" -> old(c, gen, rs);
            case "industrial" -> industrial(c);
            default -> c.fill(0, 0, 0, 15, 60, 15, b(Blocks.STONE));
        }
    }

    // ------------------------------------------------------------------ árvores e plantas
    static void oak(Ctx c, int x, int y, int z) {
        int h = 4 + c.r.nextInt(3);
        for (int i = 1; i <= h; i++) c.set(x, y + i, z, b(Blocks.OAK_LOG));
        for (int dy = h - 2; dy <= h + 1; dy++) {
            int rad = dy >= h ? 1 : 2;
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && dy <= h) continue;
                    if (Math.abs(dx) == 2 && Math.abs(dz) == 2 && c.r.nextBoolean()) continue;
                    c.set(x + dx, y + dy, z + dz, leaves(Blocks.OAK_LEAVES));
                }
        }
    }

    static void spruce(Ctx c, int x, int y, int z) {
        int h = 7 + c.r.nextInt(4);
        for (int i = 1; i <= h; i++) c.set(x, y + i, z, b(Blocks.SPRUCE_LOG));
        for (int t = 0; t <= h - 2; t++) {
            int rad = t == 0 ? 0 : Math.min(3, 1 + (t - 1) / 2);
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && t > 0) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad && rad > 1) continue;
                    c.set(x + dx, y + h + 1 - t, z + dz, leaves(Blocks.SPRUCE_LEAVES));
                }
        }
    }

    static void jungleTree(Ctx c, int x, int y, int z) {
        int h = 8 + c.r.nextInt(7);
        for (int i = 1; i <= h; i++) c.set(x, y + i, z, b(Blocks.JUNGLE_LOG));
        int[] rads = {3, 3, 2, 1};
        for (int k = 0; k < 4; k++) {
            int rad = rads[k], dy = h - 2 + k;
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++) {
                    if (dx == 0 && dz == 0 && dy <= h) continue;
                    if (Math.abs(dx) == rad && Math.abs(dz) == rad) continue;
                    c.set(x + dx, y + dy, z + dz, leaves(Blocks.JUNGLE_LEAVES));
                }
        }
    }

    /** Árvore morta de madeira escura, sem folhas, com galhos tortos. */
    static void deadTree(Ctx c, int x, int y, int z) {
        BlockState log = b(Blocks.DARK_OAK_LOG);
        int h = 7 + c.r.nextInt(6);
        for (int i = 1; i <= h; i++) {
            c.set(x, y + i, z, log);
            if (i <= 3) { c.set(x + 1, y + i, z, log); c.set(x, y + i, z + 1, log); }
        }
        int branches = 3 + c.r.nextInt(4);
        for (int k = 0; k < branches; k++) {
            int dx = c.r.nextInt(3) - 1, dz = c.r.nextInt(3) - 1;
            if (dx == 0 && dz == 0) dx = 1;
            int by = y + h / 2 + c.r.nextInt(Math.max(1, h / 2)), len = 3 + c.r.nextInt(4);
            for (int s = 1; s <= len; s++) {
                int bx = x + dx * s, bz = z + dz * s, bby = by + (s + 1) / 2;
                c.set(bx, bby, bz, log);
                c.set(bx - dx, bby, bz - dz, log);
                if (s == len) { c.set(bx + dz, bby + 1, bz + dx, log); c.set(bx - dz, bby, bz - dx, log); }
            }
        }
        c.set(x, y + h + 1, z, log);
    }

    // ------------------------------------------------------------------ 1. Frutiger Aero
    static boolean aeroPlains(int cx, int cz) {
        if (Math.abs(cx) <= 1 && Math.abs(cz) <= 1) return false;
        return noise(cx * 0.22D + 30.0D, cz * 0.22D) > 0.25D;
    }

    static void bubbleTree(Ctx c, int x, int z) {
        c.fill(x, 64, z, x, 66, z, b(Blocks.QUARTZ_PILLAR));
        for (int dx = -2; dx <= 2; dx++) for (int dy = 0; dy <= 4; dy++) for (int dz = -2; dz <= 2; dz++)
            if (dx * dx + (dy - 2) * (dy - 2) + dz * dz <= 5) c.set(x + dx, 67 + dy, z + dz, b(c.r.nextBoolean() ? Blocks.LIME_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS));
    }

    static void frutiger(Ctx c) {
        BlockState quartz = b(Blocks.SMOOTH_QUARTZ), white = b(Blocks.WHITE_CONCRETE), cyan = b(Blocks.CYAN_CONCRETE);
        boolean plains = aeroPlains(c.cx, c.cz);
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                c.set(x, 0, z, b(Blocks.BEDROCK));
                for (int y = 1; y <= 62; y++) c.set(x, y, z, plains ? b(y < 60 ? Blocks.STONE : Blocks.DIRT) : quartz);
                boolean road = !plains && (x < 3 || z < 3);
                if (plains) {
                    c.set(x, 63, z, b(Blocks.GRASS_BLOCK));
                    int roll = c.r.nextInt(100);
                    if (roll < 3) c.set(x, 64, z, b(c.r.nextBoolean() ? Blocks.AZURE_BLUET : Blocks.CORNFLOWER));
                    else if (roll < 14) c.set(x, 64, z, b(Blocks.GRASS));
                } else c.set(x, 63, z, road && (x == 1 || z == 1) ? cyan : white);
            }
        if (plains) {
            int t = c.hash(1) % 6;
            if (t == 1) dome(c);
            else if (t == 2) { // lagoa com árvores-bolha
                c.fill(5, 63, 5, 11, 63, 11, b(Blocks.WATER));
                c.set(8, 62, 8, b(Blocks.SEA_LANTERN));
                for (int i = 0; i < 3; i++) bubbleTree(c, 2 + c.r.nextInt(12), 2 + c.r.nextInt(3) + (i % 2) * 10);
            } else if (c.r.nextInt(3) == 0) bubbleTree(c, 4 + c.r.nextInt(8), 4 + c.r.nextInt(8));
            return;
        }
        c.fill(2, 64, 2, 2, 67, 2, b(Blocks.QUARTZ_PILLAR));
        c.set(2, 68, 2, ModBlocks.AERO_LAMP.get().defaultBlockState());
        int type = (c.cx == 0 && c.cz == 0) ? 0 : c.hash(1) % 10;
        if (type <= 1) park(c);
        else if (type <= 3) aquarium(c);
        else if (type == 4) dome(c);
        else tower(c);
    }

    static void park(Ctx c) {
        c.fill(6, 63, 6, 10, 63, 10, b(Blocks.WATER));
        c.set(8, 64, 8, b(Blocks.SEA_LANTERN));
        for (int i = 0; i < 3; i++) {
            int x = 4 + c.r.nextInt(10), z = 4 + c.r.nextInt(10);
            if (x >= 5 && x <= 11 && z >= 5 && z <= 11) continue;
            bubbleTree(c, x, z);
        }
    }

    /** Cúpula geodésica branca e verde, como na referência: costelas de quartzo e vidro, jardim e sofás dentro. */
    static void dome(Ctx c) {
        int cx = 9, cz = 9;
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double fl = Math.sqrt(dx * dx + dz * dz);
            if (fl <= 5.2D) c.set(cx + dx, 63, cz + dz, fl <= 3.2D ? b(Blocks.GRASS_BLOCK) : b(Blocks.SMOOTH_QUARTZ));
            for (int dy = 0; dy <= 6; dy++) {
                double r = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (r >= 5.0D && r <= 6.0D) {
                    boolean rib = (dx + dz) % 3 == 0 || (dx - dz) % 3 == 0 || dy % 3 == 0;
                    c.set(cx + dx, 64 + dy, cz + dz, rib ? b(Blocks.QUARTZ_BLOCK) : (c.r.nextInt(5) == 0 ? b(Blocks.LIME_STAINED_GLASS) : ModBlocks.AERO_GLASS.get().defaultBlockState()));
                }
            }
        }
        c.fill(cx - 1, 64, cz - 6, cx + 1, 66, cz - 5, b(Blocks.AIR)); // entrada
        c.fill(cx - 1, 63, cz - 1, cx + 1, 63, cz + 1, b(Blocks.WATER));
        c.set(cx, 62, cz, b(Blocks.SEA_LANTERN));
        for (int i = 0; i < 5; i++) { double a = i * 1.2566D; c.set(cx + (int) Math.round(Math.cos(a) * 3.8D), 64, cz + (int) Math.round(Math.sin(a) * 3.8D), b(i % 2 == 0 ? Blocks.POTTED_FERN : Blocks.LIME_WOOL)); }
        c.fill(cx - 2, 64, cz + 3, cx + 2, 64, cz + 3, b(Blocks.LIME_WOOL));
        c.fill(cx - 2, 65, cz + 4, cx + 2, 65, cz + 4, b(Blocks.LIME_CONCRETE));
    }

    static void aquarium(Ctx c) {
        for (int x = 4; x <= 14; x++) for (int z = 4; z <= 14; z++) c.set(x, 63, z, b(Blocks.SAND));
        c.fill(5, 64, 5, 13, 70, 13, b(Blocks.WATER));
        BlockState glass = ModBlocks.AERO_GLASS.get().defaultBlockState();
        for (int y = 64; y <= 72; y++)
            for (int x = 4; x <= 14; x++)
                for (int z = 4; z <= 14; z++) {
                    boolean edge = x == 4 || x == 14 || z == 4 || z == 14;
                    boolean corner = (x == 4 || x == 14) && (z == 4 || z == 14);
                    if (corner) c.set(x, y, z, b(Blocks.QUARTZ_PILLAR));
                    else if (edge || y == 72) c.set(x, y, z, glass);
                }
        Block[] corals = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
        for (int i = 0; i < 9; i++) c.set(5 + c.r.nextInt(9), 64, 5 + c.r.nextInt(9), b(corals[c.r.nextInt(corals.length)]));
        c.set(5, 64, 5, b(Blocks.SEA_LANTERN));
        c.set(13, 64, 13, b(Blocks.SEA_LANTERN));
        c.set(5, 64, 13, b(Blocks.SEA_LANTERN));
        c.set(13, 64, 5, b(Blocks.SEA_LANTERN));
        if (c.chunk instanceof ProtoChunk proto) {
            for (int i = 0; i < 13; i++) {
                String id = i < 8 ? "minecraft:tropical_fish" : i < 11 ? "minecraft:cod" : "minecraft:pufferfish";
                CompoundTag t = new CompoundTag();
                t.putString("id", id);
                ListTag pos = new ListTag();
                pos.add(DoubleTag.valueOf(c.bx + 6 + c.r.nextInt(7) + 0.5D));
                pos.add(DoubleTag.valueOf(65 + c.r.nextInt(5)));
                pos.add(DoubleTag.valueOf(c.bz + 6 + c.r.nextInt(7) + 0.5D));
                t.put("Pos", pos);
                ListTag motion = new ListTag();
                for (int k = 0; k < 3; k++) motion.add(DoubleTag.valueOf(0.0D));
                t.put("Motion", motion);
                ListTag rot = new ListTag();
                rot.add(FloatTag.valueOf(c.r.nextFloat() * 360.0F));
                rot.add(FloatTag.valueOf(0.0F));
                t.put("Rotation", rot);
                t.putBoolean("PersistenceRequired", true);
                if (i < 8) t.putInt("Variant", c.r.nextInt(2) | (c.r.nextInt(6) << 8) | (c.r.nextInt(16) << 16) | (c.r.nextInt(16) << 24));
                proto.addEntity(t);
            }
        }
    }

    /** Torre de vidro com interior "aero hub": coluna d'água de vidro, salas verdes com sofás e janelão, claraboia oval no topo. */
    static void tower(Ctx c) {
        Block[] glasses = {ModBlocks.AERO_GLASS.get(), Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.LIME_STAINED_GLASS};
        BlockState glass = b(glasses[c.r.nextInt(glasses.length)]);
        int w = 7 + 2 * c.r.nextInt(3), d = 7 + 2 * c.r.nextInt(3);
        int x0 = 4 + (11 - w) / 2, z0 = 4 + (11 - d) / 2, x1 = x0 + w - 1, z1 = z0 + d - 1;
        int floors = c.r.nextInt(6) == 0 ? 14 : 3 + c.r.nextInt(8);
        int top = 64 + floors * 5, mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
        BlockState tube = b(Blocks.CYAN_STAINED_GLASS);
        for (int y = 64; y <= top; y++)
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                    boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                    boolean slab = (y - 64) % 5 == 0;
                    int ddx = Math.abs(x - mx), ddz = Math.abs(z - mz);
                    if (y == top) c.set(x, y, z, edge ? b(Blocks.SEA_LANTERN) : white());
                    else if (corner) c.set(x, y, z, b(Blocks.QUARTZ_PILLAR));
                    else if (edge) c.set(x, y, z, slab ? white() : glass);
                    else if (ddx <= 1 && ddz <= 1) c.set(x, y, z, ddx == 1 || ddz == 1 ? tube : b(Blocks.WATER)); // coluna d'água
                    else if (slab && y > 64) c.set(x, y, z, white());
                    else c.set(x, y, z, b(Blocks.AIR));
                }
        c.fill(mx - 1, 64, z0, mx + 1, 66, z0, b(Blocks.AIR));
        c.set(mx, 63, mz, b(Blocks.SEA_LANTERN));
        BlockState lime = b(Blocks.LIME_CONCRETE), sofa = b(Blocks.LIME_WOOL);
        for (int f = 0; f < floors; f++) {
            int fy = f == 0 ? 63 : 64 + 5 * f, slabY = 64 + 5 * (f + 1);
            if (f == floors - 1) slabY = top;
            // parede de fundo verde, brilhante, com nicho
            for (int x = x0 + 1; x < x1; x++) for (int y = fy + 1; y <= fy + 3; y++) c.set(x, y, z1 - 1, lime);
            c.set(x0 + 2, fy + 2, z1 - 1, b(Blocks.SEA_LANTERN));
            // sofás e mesinha
            for (int x = x0 + 2; x <= x1 - 2; x++) if (!(Math.abs(x - mx) <= 1 && Math.abs(z1 - 2 - mz) <= 1)) c.set(x, fy + 1, z1 - 2, sofa);
            c.set(x0 + 2, fy + 2, z1 - 2, sofa);
            c.set(x1 - 2, fy + 2, z1 - 2, sofa);
            c.set(x0 + 1, fy + 1, z0 + 2, b(Blocks.QUARTZ_SLAB));
            c.set(x0 + 1, fy + 1, z0 + 3, b(Blocks.QUARTZ_SLAB));
            c.set(x1 - 1, fy + 1, z0 + 1, b(Blocks.POTTED_FERN));
            c.set(x0 + 1, fy + 1, z0 + 1, b(Blocks.POTTED_FERN));
            // luminárias no teto
            if (slabY < top) { c.set(x0 + 1, slabY, z0 + 2, ModBlocks.AERO_LAMP.get().defaultBlockState()); c.set(x1 - 1, slabY, z1 - 2, ModBlocks.AERO_LAMP.get().defaultBlockState()); }
        }
        // claraboia oval no topo
        double rx = Math.max(1.5D, (w - 4) / 2.0D), rz = Math.max(1.5D, (d - 4) / 2.0D);
        for (int x = x0 + 1; x < x1; x++) for (int z = z0 + 1; z < z1; z++) {
            double v = Math.pow((x - mx) / rx, 2) + Math.pow((z - mz) / rz, 2);
            if (v <= 1.0D && !(Math.abs(x - mx) <= 1 && Math.abs(z - mz) <= 1)) c.set(x, top, z, ModBlocks.AERO_GLASS.get().defaultBlockState());
        }
    }

    private static BlockState white() { return b(Blocks.WHITE_CONCRETE); }

    // ------------------------------------------------------------------ 2. Dreamcore
    static int dreamH(int wx, int wz) {
        double d = Math.hypot(wx, wz) / 16.0D;
        double flat = d < 7 ? 1.0D : d > 10 ? 0.0D : (10 - d) / 3.0D;
        double h = noise(wx * 0.012D, wz * 0.012D) * 5.0D + noise(wx * 0.05D, wz * 0.05D) * 1.2D;
        return (int) Math.round(64 + h * (1.0D - flat));
    }

    static void dream(Ctx c) {
        boolean town = Math.abs(c.cx) <= 4 && Math.abs(c.cz) <= 4;
        int roll = c.hash(2) % 40;
        int kind = town ? -1 : roll <= 1 ? 0 : roll == 2 ? 1 : roll <= 4 ? 2 : 9; // 0 = casa no morro, 1 = porta-portal, 2 = poste (raros)
        int base = dreamH(c.bx + 8, c.bz + 8);
        int[][] hs = new int[16][16];
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int h = dreamH(c.bx + x, c.bz + z), top = h;
                boolean path = false;
                if (kind == 0 || kind == 1) {
                    double r = Math.hypot(x - 8, z - 8);
                    int raise = r <= 4.5D ? 5 : r < 8.0D ? (int) Math.round(5.0D * (1.0D - (r - 4.5D) / 3.5D)) : 0;
                    top = Math.max(h, base + raise);
                    if ((x == 7 || x == 8) && z <= 4) { top = Math.max(h, base + 1 + z); path = true; }
                }
                hs[x][z] = top;
                c.set(x, 0, z, b(Blocks.BEDROCK));
                for (int y = 1; y <= top - 4; y++) c.set(x, y, z, b(Blocks.STONE));
                for (int y = top - 3; y < top; y++) c.set(x, y, z, b(Blocks.DIRT));
                boolean road = town && (x < 3 || z < 3);
                c.set(x, top, z, road || path ? b(Blocks.DIRT_PATH) : b(Blocks.GRASS_BLOCK));
                if (!road && !town && !path) {
                    int roll = c.r.nextInt(100);
                    if (roll < 2) c.set(x, top + 1, z, b(c.r.nextBoolean() ? Blocks.OXEYE_DAISY : Blocks.DANDELION));
                    else if (roll < 12) c.set(x, top + 1, z, b(Blocks.GRASS));
                }
            }
        if (!town) {
            int G = base + 5;
            if (kind == 0) { // casa isolada no topo do morro
                for (int x = 5; x <= 11; x++) for (int z = 5; z <= 11; z++) { c.set(x, G + 1, z, b(Blocks.AIR)); c.set(x, G + 2, z, b(Blocks.AIR)); }
                Block[] walls = {ModBlocks.DREAM_SIDING.get(), ModBlocks.DREAM_PINK.get(), ModBlocks.DREAM_BLUE.get(), ModBlocks.DREAM_MINT.get()};
                house(c, 5, 5, 7, 7, 1 + c.r.nextInt(2), G, b(walls[c.r.nextInt(walls.length)]));
            } else if (kind == 1) { // porta aberta com portal preto atrás
                BlockState wall = b(Blocks.WHITE_CONCRETE), portal = ModBlocks.DREAM_PORTAL.get().defaultBlockState();
                c.fill(7, G + 1, 8, 9, G + 3, 8, wall);
                c.fill(7, G + 1, 9, 9, G + 3, 11, wall);
                c.fill(8, G + 1, 9, 8, G + 2, 10, portal);
                c.fill(7, G + 4, 8, 9, G + 4, 11, wall);
                c.set(8, G + 1, 8, b(Blocks.OAK_DOOR).setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.OPEN, true));
                c.set(8, G + 2, 8, b(Blocks.OAK_DOOR).setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.OPEN, true).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
            } else if (kind == 2) { // poste de luz solitário
                int h = hs[8][8];
                c.fill(8, h + 1, 8, 8, h + 8, 8, b(Blocks.DARK_OAK_FENCE));
                c.fill(7, h + 8, 8, 9, h + 8, 8, b(Blocks.DARK_OAK_FENCE));
            }
            return;
        }
        int G = 64;
        Block[] walls = {ModBlocks.DREAM_SIDING.get(), ModBlocks.DREAM_PINK.get(), ModBlocks.DREAM_BLUE.get(), ModBlocks.DREAM_MINT.get(), Blocks.WHITE_CONCRETE};
        if (c.cx == 0 && c.cz == 0) {
            house(c, 5, 5, 13, 9, 2, G, b(ModBlocks.DREAM_SIDING.get()));
            fence(c, 3, 3, 15, 15, G, 11);
        } else if (c.cx == 2 && c.cz == -2) { // caixa d'água
            for (int dx : new int[]{7, 11}) for (int dz : new int[]{7, 11}) c.fill(dx, G + 1, dz, dx, G + 12, dz, b(Blocks.IRON_BARS));
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 0; dy <= 5; dy++) {
                double rr = Math.sqrt(dx * dx + dz * dz);
                if (rr <= 3.2D - (dy == 5 ? 1.5D : 0.0D)) c.set(9 + dx, G + 13 + dy, 9 + dz, b(Blocks.LIGHT_GRAY_CONCRETE));
            }
        } else if (c.hash(3) % 7 < 3) {
            int w = 7 + 2 * c.r.nextInt(2), d = 7;
            house(c, 5 + (9 - w) / 2, 6, w, d, 1 + c.r.nextInt(2), G, b(walls[c.r.nextInt(walls.length)]));
            fence(c, 3, 3, 15, 15, G, 9);
        }
    }

    static void fence(Ctx c, int x0, int z0, int x1, int z1, int G, int gapX) {
        BlockState fence = b(Blocks.BIRCH_FENCE);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
            if ((x == x0 || x == x1 || z == z0 || z == z1) && !(z == z0 && Math.abs(x - gapX) <= 1)) c.set(x, G + 1, z, fence);
    }

    static void house(Ctx c, int x0, int z0, int w, int d, int floors, int G, BlockState wall) {
        int x1 = x0 + w - 1, z1 = z0 + d - 1;
        BlockState planks = b(Blocks.OAK_PLANKS), air = b(Blocks.AIR);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) c.set(x, G, z, planks);
        for (int s = 0; s < floors; s++) {
            int yb = G + 1 + 4 * s;
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                    for (int y = yb; y <= yb + 2; y++) c.set(x, y, z, edge ? wall : air);
                    c.set(x, yb + 3, z, planks);
                }
            for (int x = x0 + 1; x < x1; x++) for (int z : new int[]{z0, z1}) if ((x - x0) % 3 == 2) c.set(x, yb + 1, z, b(Blocks.GLASS));
            for (int z = z0 + 1; z < z1; z++) for (int x : new int[]{x0, x1}) if ((z - z0) % 3 == 2) c.set(x, yb + 1, z, b(Blocks.GLASS));
        }
        int dx = x0 + w / 2;
        c.set(dx, G + 1, z0, b(Blocks.OAK_DOOR).setValue(DoorBlock.FACING, Direction.NORTH));
        c.set(dx, G + 2, z0, b(Blocks.OAK_DOOR).setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        c.set(dx, G, z0 - 1, b(Blocks.STONE_BRICKS));
        c.set(dx - 1, G + 2, z0 - 1, b(Blocks.TORCH));
        int roofY = G + 4 * floors + 1;
        for (int k = 0; z0 + k <= z1 - k; k++) {
            int zl = z0 + k, zr = z1 - k, y = roofY + k;
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                if (zl == zr) c.set(x, y, zl, b(ModBlocks.DREAM_ROOF.get()));
                else {
                    c.set(x, y, zl, stair(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
                    c.set(x, y, zr, stair(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
                }
            }
            for (int z = zl + 1; z <= zr - 1; z++) { c.set(x0, y, z, wall); c.set(x1, y, z, wall); }
        }
    }

    // ------------------------------------------------------------------ 3. Terror
    static int terrorH(int wx, int wz) {
        double n2 = noise(wx * 0.15D, wz * 0.15D);
        double spike = n2 > 0.55D ? (n2 - 0.55D) * 70.0D : 0.0D;
        return (int) Math.round(48 + noise(wx * 0.02D, wz * 0.02D) * 14.0D + spike);
    }

    static void terror(Ctx c) {
        BlockState dstone = ModBlocks.DISTORTED_STONE.get().defaultBlockState(), glitch = ModBlocks.GLITCH_BLOCK.get().defaultBlockState();
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int wx = c.bx + x, wz = c.bz + z;
                int h = terrorH(wx, wz);
                boolean pit = noise(wx * 0.05D + 100, wz * 0.05D) > 0.7D;
                int floor = pit ? 12 : 0;
                c.set(x, 0, z, b(Blocks.BEDROCK));
                for (int y = 1; y <= h - 3 && y < 256; y++) if (!(pit && y > 12)) c.set(x, y, z, b(Blocks.DEEPSLATE));
                if (!pit) {
                    for (int y = Math.max(1, h - 2); y <= h; y++) {
                        int roll = c.r.nextInt(400);
                        c.set(x, y, z, roll == 0 ? glitch : (y == h && noise(wx * 0.1D, wz * 0.1D) > 0.4D ? b(Blocks.SCULK) : dstone));
                    }
                }
            }
        if (c.hash(4) % 4 == 0) { // ilha flutuante com correntes
            int cy = 85 + c.r.nextInt(30), rx = 5 + c.r.nextInt(3), rz = 5 + c.r.nextInt(3);
            for (int dx = -rx; dx <= rx; dx++) for (int dz = -rz; dz <= rz; dz++) for (int dy = -3; dy <= 2; dy++) {
                double v = (double) dx * dx / (rx * rx) + (double) dz * dz / (rz * rz) + (double) dy * dy / 9.0D;
                if (v <= 1.0D) c.set(8 + dx, cy + dy, 8 + dz, dy == 2 ? b(Blocks.BLACKSTONE) : dstone);
            }
            for (int i = 0; i < 5; i++) {
                int x = 8 + c.r.nextInt(rx * 2 + 1) - rx, z = 8 + c.r.nextInt(rz * 2 + 1) - rz, len = 6 + c.r.nextInt(9);
                for (int k = 1; k <= len; k++) c.set(x, cy - 3 - k, z, b(Blocks.CHAIN));
            }
        }
        if (c.hash(5) % 3 == 0) { // pilares tortos
            for (int i = 0; i < 2; i++) {
                int x = 3 + c.r.nextInt(10), z = 3 + c.r.nextInt(10), y = terrorH(c.bx + x, c.bz + z), len = 10 + c.r.nextInt(16);
                for (int k = 0; k < len; k++) {
                    int ox = k / 3, oz = k / 4;
                    for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) c.set(x + ox + dx, y + k, z + oz + dz, k == len - 1 ? glitch : dstone);
                }
            }
        }
    }

    // ------------------------------------------------------------------ 4. Fog core
    static int fogH(int wx, int wz) {
        double d = Math.hypot(wx, wz) / 16.0D;
        double flat = d < 4.5D ? 1.0D : d > 7 ? 0.0D : (7 - d) / 2.5D;
        return (int) Math.round(64 + (noise(wx * 0.015D, wz * 0.015D) * 5.0D + noise(wx * 0.06D, wz * 0.06D)) * (1.0D - flat));
    }

    static void fog(Ctx c) {
        boolean city = Math.abs(c.cx) <= 3 && Math.abs(c.cz) <= 3;
        BlockState brick = ModBlocks.FOG_BRICK.get().defaultBlockState();
        int[][] hs = new int[16][16];
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int h = fogH(c.bx + x, c.bz + z);
                hs[x][z] = h;
                c.set(x, 0, z, b(Blocks.BEDROCK));
                for (int y = 1; y <= h - 4; y++) c.set(x, y, z, b(Blocks.STONE));
                for (int y = h - 3; y < h; y++) c.set(x, y, z, b(Blocks.DIRT));
                boolean road = city && (x < 3 || z < 3);
                c.set(x, h, z, road ? b(Blocks.GRAY_CONCRETE) : b(Blocks.GRASS_BLOCK));
                if (!road && c.r.nextInt(100) < 8) c.set(x, h + 1, z, b(c.r.nextBoolean() ? Blocks.FERN : Blocks.GRASS));
            }
        if (city) {
            c.fill(2, 65, 2, 2, 69, 2, b(Blocks.IRON_BARS));
            c.set(2, 70, 2, b(Blocks.LANTERN));
            if (c.hash(6) % 8 == 0) { // praça com árvore morta
                deadTree(c, 8, hs[8][8], 8);
                return;
            }
            int w = 7 + c.r.nextInt(5), d = 7 + c.r.nextInt(5), floors = 2 + c.r.nextInt(6);
            int x0 = 4 + (11 - w) / 2, z0 = 4 + (11 - d) / 2, x1 = x0 + w - 1, z1 = z0 + d - 1, top = 64 + floors * 4;
            for (int y = 64; y <= top; y++)
                for (int x = x0; x <= x1; x++)
                    for (int z = z0; z <= z1; z++) {
                        boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                        boolean floorLevel = (y - 64) % 4 == 0;
                        double damage = y > top - 8 ? 0.3D : 0.1D;
                        if (y == top) { if (c.r.nextInt(100) < 70) c.set(x, y, z, brick); }
                        else if (edge && !floorLevel) {
                            boolean window = (y - 64) % 4 == 2 && (x + z) % 3 != 0;
                            if (!window && c.r.nextDouble() > damage) c.set(x, y, z, brick);
                            else c.set(x, y, z, b(Blocks.AIR));
                        } else if (floorLevel && c.r.nextInt(100) < 80) c.set(x, y, z, brick);
                        else c.set(x, y, z, b(Blocks.AIR));
                    }
            c.fill((x0 + x1) / 2, 65, z0, (x0 + x1) / 2 + 1, 66, z0, b(Blocks.AIR));
            return;
        }
        if (c.hash(14) % 5 > 1) return; // a maioria das chunks fica sem árvore
        int tx = 3 + c.r.nextInt(10), tz = 3 + c.r.nextInt(10);
        deadTree(c, tx, hs[tx][tz], tz);
        if (c.hash(15) % 4 == 0) { // às vezes uma segunda, bem afastada da primeira
            int x = tx < 8 ? 10 + c.r.nextInt(3) : 3 + c.r.nextInt(3), z = tz < 8 ? 10 + c.r.nextInt(3) : 3 + c.r.nextInt(3);
            deadTree(c, x, hs[x][z], z);
        }
    }

    // ------------------------------------------------------------------ 5. Old Minecraft
    static int oldH(int wx, int wz) {
        return (int) Math.round(64 + noise(wx * 0.01D, wz * 0.01D) * 8.0D + noise(wx * 0.05D, wz * 0.05D) * 2.0D);
    }

    static void old(Ctx c, DistortedGenerator gen, RandomState rs) {
        String[][] biomes = new String[16][16];
        int[][] hs = new int[16][16];
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int wx = c.bx + x, wz = c.bz + z;
                if ((x & 3) == 0 && (z & 3) == 0) {
                    String name = gen.getBiomeSource().getNoiseBiome(wx >> 2, 16, wz >> 2, rs.sampler()).unwrapKey()
                            .map(k -> k.location().getPath()).orElse("old_plains");
                    for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) if (x + i < 16 && z + j < 16) biomes[x + i][z + j] = name;
                }
            }
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                boolean desert = "old_desert".equals(biomes[x][z]);
                int h = oldH(c.bx + x, c.bz + z);
                hs[x][z] = h;
                c.set(x, 0, z, b(Blocks.BEDROCK));
                for (int y = 1; y <= 3; y++) if (c.r.nextBoolean()) c.set(x, y, z, b(Blocks.BEDROCK)); else c.set(x, y, z, b(Blocks.STONE));
                for (int y = 4; y <= h - 4; y++) {
                    BlockState s = b(Blocks.STONE);
                    if (c.r.nextInt(180) == 0) s = b(Blocks.COAL_ORE);
                    else if (y < 40 && c.r.nextInt(350) == 0) s = b(Blocks.IRON_ORE);
                    else if (y < 16 && c.r.nextInt(700) == 0) s = b(Blocks.DIAMOND_ORE);
                    c.set(x, y, z, desert ? (y > h - 8 ? b(Blocks.SANDSTONE) : s) : s);
                }
                boolean beach = h <= 63;
                for (int y = h - 3; y < h; y++) c.set(x, y, z, desert || beach ? b(Blocks.SAND) : b(Blocks.DIRT));
                c.set(x, h, z, desert || beach ? b(Blocks.SAND) : b(Blocks.GRASS_BLOCK));
                for (int y = h + 1; y <= 62; y++) c.set(x, y, z, b(Blocks.WATER));
                if (h > 63 && !desert && c.r.nextInt(100) < 8) c.set(x, h + 1, z, b(Blocks.GRASS));
                if (h > 63 && "old_plains".equals(biomes[x][z]) && c.r.nextInt(100) < 3) c.set(x, h + 1, z, b(c.r.nextBoolean() ? Blocks.DANDELION : Blocks.POPPY));
                if (desert && h > 63 && c.r.nextInt(100) == 0) c.set(x, h + 1, z, b(Blocks.DEAD_BUSH));
            }
        int trees = c.r.nextInt(3) == 0 ? 1 : 0;
        for (int i = 0; i < 6 + c.r.nextInt(4); i++) {
            int x = 3 + c.r.nextInt(10), z = 3 + c.r.nextInt(10), h = hs[x][z];
            if (h <= 63) continue;
            String biome = biomes[x][z];
            if ("old_jungle".equals(biome)) jungleTree(c, x, h, z);
            else if ("old_plains".equals(biome) && trees-- > 0) oak(c, x, h, z);
            else if ("old_desert".equals(biome) && c.r.nextInt(3) == 0) c.fill(x, h + 1, z, x, h + 1 + c.r.nextInt(3), z, b(Blocks.CACTUS));
        }
    }

    // ------------------------------------------------------------------ 6. Inferno industrial
    /** Maioria das chunks: bloco maciço com corredores apertados (3 de largura, 6 de altura). Algumas chunks são salões abertos. */
    static void industrial(Ctx c) {
        BlockState plate = ModBlocks.RUSTY_PLATE.get().defaultBlockState(), pipe = ModBlocks.PIPE_BLOCK.get().defaultBlockState();
        BlockState gearB = ModBlocks.GEAR_BLOCK.get().defaultBlockState(), air = b(Blocks.AIR), iron = b(Blocks.IRON_BLOCK);
        boolean open = !(c.cx == 0 && c.cz == 0) && c.hash(7) % 5 == 0;
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                c.set(x, 0, z, b(Blocks.BEDROCK));
                for (int y = 1; y <= 8; y++) c.set(x, y, z, b(Blocks.LAVA));
                if (!open) for (int y = 9; y <= 119; y++) c.set(x, y, z, plate);
                else { c.set(x, 39, z, plate); c.set(x, 40, z, plate); }
                c.set(x, 120, z, plate);
                c.set(x, 121, z, (x + z + c.cx + c.cz) % 7 == 0 ? b(Blocks.GLOWSTONE) : plate);
            }
        if (!open) {
            c.fill(6, 41, 0, 8, 46, 15, air);     // corredor ao longo de z
            c.fill(0, 41, 6, 15, 46, 8, air);     // corredor ao longo de x
            if (c.hash(11) % 2 == 0) c.fill(12, 41, 0, 13, 45, 6, air);       // ramal sem saída
            if (c.hash(13) % 3 == 0) c.fill(1, 41, 10, 5, 45, 15, air);        // outro ramal curto
            if (c.hash(12) % 4 == 0) c.fill(9, 41, 9, 14, 49, 14, air);        // salinha de máquinas
            // canos grossos no teto dos corredores
            for (int x = 0; x < 16; x++) { c.fill(x, 45, 6, x, 46, 6, pipe); c.fill(x, 45, 8, x, 46, 8, pipe); }
            for (int z = 0; z < 16; z++) { c.fill(6, 45, z, 6, 46, z, pipe); c.fill(8, 45, z, 8, 46, z, pipe); }
            c.fill(6, 45, 6, 8, 46, 8, air);
            // lanternas penduradas e correntes
            for (int x = 2; x < 15; x += 5) c.set(x, 46, 7, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            for (int z = 2; z < 15; z += 5) c.set(7, 46, z, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            for (int i = 0; i < 4; i++) {
                int x = c.r.nextInt(16), len = 1 + c.r.nextInt(3);
                for (int k = 0; k < len; k++) c.set(x, 46 - k, 7, b(Blocks.CHAIN));
            }
            // engrenagem pequena incrustada na parede
            if (c.hash(9) % 3 == 0) {
                for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
                    double r = Math.sqrt(dx * dx + dy * dy);
                    if (((r >= 1.4D && r <= 2.4D) || (dx == 0 && dy == 0)) && c.is(11 + dx, 43 + dy, 5, ModBlocks.RUSTY_PLATE.get()) && c.is(11 + dx, 43 + dy, 4, ModBlocks.RUSTY_PLATE.get())) c.set(11 + dx, 43 + dy, 5, gearB);
                }
            }
            // válvulas de ferro nas paredes
            for (int x = 2; x < 15; x += 4) {
                if (c.is(x, 43, 5, ModBlocks.RUSTY_PLATE.get()) && c.is(x, 43, 4, ModBlocks.RUSTY_PLATE.get())) c.set(x, 43, 5, iron);
                if (c.is(x, 43, 9, ModBlocks.RUSTY_PLATE.get()) && c.is(x, 43, 10, ModBlocks.RUSTY_PLATE.get())) c.set(x, 43, 9, iron);
            }
            return;
        }
        // ---- salão aberto: canos, engrenagem gigante, chaminé
        c.set(2, 41, 2, b(Blocks.LANTERN));
        c.set(13, 41, 13, b(Blocks.LANTERN));
        c.fill(0, 52, 6, 15, 53, 7, pipe);
        c.fill(0, 51, 5, 1, 54, 8, iron);
        c.fill(8, 51, 5, 9, 54, 8, iron);
        if (c.hash(8) % 2 == 0) {
            c.fill(10, 60, 0, 11, 61, 15, pipe);
            c.fill(9, 59, 0, 12, 62, 1, iron);
            c.fill(9, 59, 8, 12, 62, 9, iron);
        }
        c.fill(0, 41, 0, 1, 119, 1, plate);
        for (int dx = -8; dx <= 8; dx++)
            for (int dy = -8; dy <= 8; dy++) {
                double r = Math.sqrt(dx * dx + dy * dy);
                boolean ring = r >= 4.0D && r <= 5.5D, hub = r <= 1.8D;
                boolean spoke = r <= 5.0D && (dx == 0 || dy == 0 || Math.abs(dx) == Math.abs(dy));
                double ang = Math.atan2(dy, dx), step = Math.PI / 6.0D;
                boolean tooth = r > 5.5D && r <= 7.2D && Math.abs(ang - Math.round(ang / step) * step) < 0.2D;
                if (ring || hub || spoke || tooth) c.set(8 + dx, 70 + dy, 3, gearB);
            }
        if (c.hash(10) % 2 == 0) {
            c.fill(11, 41, 11, 13, 100, 13, b(Blocks.BLACKSTONE));
            c.fill(12, 100, 12, 12, 101, 12, b(Blocks.LAVA));
            c.fill(11, 101, 11, 13, 101, 13, b(Blocks.MAGMA_BLOCK));
            c.set(12, 101, 12, b(Blocks.LAVA));
        }
        for (int i = 0; i < 3; i++) {
            int x = 2 + c.r.nextInt(12), z = 2 + c.r.nextInt(12), len = 5 + c.r.nextInt(12);
            for (int k = 1; k <= len; k++) c.set(x, 120 - k, z, b(Blocks.CHAIN));
            c.set(x, 119 - len, z, b(Blocks.LANTERN).setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
    }

    private DimensionBuilders() { }
}
