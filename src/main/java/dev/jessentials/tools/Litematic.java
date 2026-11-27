package dev.jessentials.tools;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Liest eine .litematic (alle Regionen) in eine Liste fester Bloecke mit Position. */
public final class Litematic {
    public final String name;
    public final int sx, sy, sz;
    public final int[] x, y, z;
    public final BlockState[] state;
    public final int count;
    public final Map<String, Integer> materials;

    private Litematic(String name, int sx, int sy, int sz, int[] x, int[] y, int[] z, BlockState[] state, Map<String, Integer> materials) {
        this.name = name; this.sx = sx; this.sy = sy; this.sz = sz;
        this.x = x; this.y = y; this.z = z; this.state = state; this.count = x.length; this.materials = materials;
    }

    public static Litematic load(Path file) throws Exception {
        Map<String, Object> root = NbtReader.readFile(file);
        Map<String, Object> meta = NbtReader.map(root.get("Metadata"));
        String name = meta.get("Name") instanceof String s ? s : file.getFileName().toString().replace(".litematic", "");
        List<Integer> xs = new ArrayList<>(), ys = new ArrayList<>(), zs = new ArrayList<>();
        List<BlockState> st = new ArrayList<>();
        Map<String, Integer> mats = new HashMap<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (Object ro : NbtReader.map(root.get("Regions")).values()) {
            Map<String, Object> reg = NbtReader.map(ro);
            Map<String, Object> pos = NbtReader.map(reg.get("Position")), size = NbtReader.map(reg.get("Size"));
            int px = NbtReader.num(pos.get("x")), py = NbtReader.num(pos.get("y")), pz = NbtReader.num(pos.get("z"));
            int rx = NbtReader.num(size.get("x")), ry = NbtReader.num(size.get("y")), rz = NbtReader.num(size.get("z"));
            // Negative Groessen: Region erstreckt sich in die andere Richtung
            int ox = rx < 0 ? px + rx + 1 : px, oy = ry < 0 ? py + ry + 1 : py, oz = rz < 0 ? pz + rz + 1 : pz;
            int ax = Math.abs(rx), ay = Math.abs(ry), az = Math.abs(rz);
            List<Object> pal = NbtReader.list(reg.get("BlockStatePalette"));
            BlockState[] local = new BlockState[pal.size()];
            for (int i = 0; i < local.length; i++) local[i] = parse(NbtReader.map(pal.get(i)));
            if (!(reg.get("BlockStates") instanceof long[] data) || local.length == 0) continue;
            int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(local.length - 1));
            long mask = (1L << bits) - 1;
            long vol = (long) ax * ay * az;
            for (long i = 0; i < vol; i++) {
                int v = (int) get(data, i, bits, mask);
                if (v <= 0 || v >= local.length) continue;
                BlockState s = local[v];
                if (s.isAir()) continue;
                int bx = (int) (i % ax), bz = (int) ((i / ax) % az), by = (int) (i / ((long) ax * az));
                int wx = ox + bx, wy = oy + by, wz = oz + bz;
                xs.add(wx); ys.add(wy); zs.add(wz); st.add(s);
                minX = Math.min(minX, wx); minY = Math.min(minY, wy); minZ = Math.min(minZ, wz);
                maxX = Math.max(maxX, wx); maxY = Math.max(maxY, wy); maxZ = Math.max(maxZ, wz);
                String id = Registries.BLOCK.getId(s.getBlock()).getPath();
                mats.merge(id, 1, Integer::sum);
            }
        }
        int n = xs.size();
        int[] ax = new int[n], ay = new int[n], az = new int[n];
        for (int i = 0; i < n; i++) { ax[i] = xs.get(i) - minX; ay[i] = ys.get(i) - minY; az[i] = zs.get(i) - minZ; }
        int sx = n == 0 ? 0 : maxX - minX + 1, sy = n == 0 ? 0 : maxY - minY + 1, sz = n == 0 ? 0 : maxZ - minZ + 1;
        return new Litematic(name, sx, sy, sz, ax, ay, az, st.toArray(new BlockState[0]), mats);
    }

    /** Wert i aus dem dicht gepackten Long-Array (Werte duerfen ueber Long-Grenzen gehen). */
    private static long get(long[] a, long i, int bits, long mask) {
        long start = i * bits;
        int si = (int) (start >> 6), ei = (int) ((start + bits - 1) >> 6);
        int off = (int) (start & 63);
        if (si >= a.length) return 0;
        if (si == ei || ei >= a.length) return (a[si] >>> off) & mask;
        return ((a[si] >>> off) | (a[ei] << (64 - off))) & mask;
    }

    private static BlockState parse(Map<String, Object> m) {
        Identifier id = m.get("Name") instanceof String s ? Identifier.tryParse(s) : null;
        if (id == null || !Registries.BLOCK.containsId(id)) return Blocks.AIR.getDefaultState();
        Block b = Registries.BLOCK.get(id);
        BlockState state = b.getDefaultState();
        for (Map.Entry<String, Object> e : NbtReader.map(m.get("Properties")).entrySet()) {
            Property<?> p = b.getStateManager().getProperty(e.getKey());
            if (p != null && e.getValue() instanceof String v) state = with(state, p, v);
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState s, Property<T> p, String v) {
        return p.parse(v).map(val -> s.with(p, val)).orElse(s);
    }
}
