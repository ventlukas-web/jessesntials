package dev.jessentials.tools;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Eigener, kleiner NBT-Leser (unabhaengig von Minecraft-Versionen): Compound -> Map, List -> List, Arrays -> Java-Arrays.
 */
public final class NbtReader {
    private NbtReader() {}

    @SuppressWarnings("unchecked")
    public static Map<String, Object> readFile(Path p) throws IOException {
        try (InputStream raw = new BufferedInputStream(Files.newInputStream(p))) {
            raw.mark(2);
            int a = raw.read(), b = raw.read();
            raw.reset();
            InputStream in = (a == 0x1f && b == 0x8b) ? new GZIPInputStream(raw) : raw;
            DataInputStream d = new DataInputStream(new BufferedInputStream(in));
            int type = d.readByte();
            if (type != 10) throw new IOException("Kein NBT-Compound");
            d.readUTF();
            return (Map<String, Object>) read(d, 10, 0);
        }
    }

    private static Object read(DataInputStream d, int type, int depth) throws IOException {
        if (depth > 64) throw new IOException("NBT zu tief");
        switch (type) {
            case 1: return d.readByte();
            case 2: return d.readShort();
            case 3: return d.readInt();
            case 4: return d.readLong();
            case 5: return d.readFloat();
            case 6: return d.readDouble();
            case 7: { int n = d.readInt(); byte[] b = new byte[n]; d.readFully(b); return b; }
            case 8: return d.readUTF();
            case 9: {
                int et = d.readByte(), n = d.readInt();
                List<Object> l = new ArrayList<>(Math.max(0, Math.min(n, 1 << 16)));
                for (int i = 0; i < n; i++) l.add(read(d, et, depth + 1));
                return l;
            }
            case 10: {
                Map<String, Object> m = new HashMap<>();
                while (true) {
                    int t = d.readByte();
                    if (t == 0) break;
                    String k = d.readUTF();
                    m.put(k, read(d, t, depth + 1));
                }
                return m;
            }
            case 11: { int n = d.readInt(); int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = d.readInt(); return a; }
            case 12: { int n = d.readInt(); long[] a = new long[n]; for (int i = 0; i < n; i++) a[i] = d.readLong(); return a; }
            default: throw new IOException("Unbekannter NBT-Typ " + type);
        }
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(Object o) { return o instanceof Map ? (Map<String, Object>) o : Map.of(); }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Object o) { return o instanceof List ? (List<Object>) o : List.of(); }

    public static int num(Object o) { return o instanceof Number n ? n.intValue() : 0; }
}
