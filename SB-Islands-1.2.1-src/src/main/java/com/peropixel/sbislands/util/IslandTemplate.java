package com.peropixel.sbislands.util;

import com.peropixel.sbislands.SBIslands;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A small self-contained island "schematic" that is pasted for every new
 * island. No WorldEdit/FAWE and no template world are needed.
 *
 * <h2>File format ({@code .sbisland}, plain text)</h2>
 * <pre>
 * FORMAT 1
 * P 0 minecraft:stone                      palette entry: id + full block data string
 * P 1 minecraft:oak_leaves[persistent=true]
 * B dx dy dz id                            one block, relative to the island centre
 * </pre>
 * {@code dy = 0} is the surface layer the player stands on (spawn is {@code dy = +1}).
 *
 * <p>The default island ships inside the jar ({@code templates/default.sbisland}) and is copied to
 * {@code plugins/SB-Islands/templates/} on first start, so it can be replaced without rebuilding
 * the plugin. Staff can also capture a new one in-game with {@code /isadmin template save}.</p>
 */
public final class IslandTemplate {

    public static final String RESOURCE = "templates/default.sbisland";

    private final String name;
    private final List<BlockData> palette = new ArrayList<>();
    private int[] dx = new int[0], dy = new int[0], dz = new int[0], id = new int[0];

    private IslandTemplate(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public int size() { return dx.length; }
    public boolean isEmpty() { return dx.length == 0; }

    // ------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------

    /**
     * Loads the template named in {@code island.template.file}. Order: file in the plugin folder,
     * then the copy bundled in the jar. Returns {@code null} when nothing usable was found.
     */
    public static IslandTemplate load(SBIslands plugin) {
        String fileName = plugin.getConfig().getString("island.template.file", "default.sbisland");
        File dir = new File(plugin.getDataFolder(), "templates");
        File file = new File(dir, fileName);

        // First start: drop the bundled default next to the config so it can be edited/replaced.
        File bundledCopy = new File(dir, "default.sbisland");
        if (!bundledCopy.exists() && plugin.getResource(RESOURCE) != null) {
            try {
                plugin.saveResource(RESOURCE, false);
            } catch (IllegalArgumentException ignored) { }
        }

        try {
            if (file.isFile()) {
                try (Reader r = new java.io.InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
                    IslandTemplate t = parse(plugin, fileName, r);
                    if (t != null && !t.isEmpty()) return t;
                }
                plugin.getLogger().warning("Island template '" + fileName + "' is empty or invalid; using the built-in island.");
            } else if (!fileName.equals("default.sbisland")) {
                plugin.getLogger().warning("Island template '" + fileName + "' not found in plugins/SB-Islands/templates/; using the built-in island.");
            }
            try (InputStream in = plugin.getResource(RESOURCE)) {
                if (in == null) return null;
                return parse(plugin, "built-in", new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Could not read island template: " + e.getMessage());
            return null;
        }
    }

    private static IslandTemplate parse(SBIslands plugin, String name, Reader reader) throws IOException {
        IslandTemplate t = new IslandTemplate(name);
        Map<Integer, Integer> paletteIndex = new LinkedHashMap<>();
        List<int[]> blocks = new ArrayList<>();
        int bad = 0;

        BufferedReader br = new BufferedReader(reader);
        String line;
        while ((line = br.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("FORMAT")) continue;
            if (line.startsWith("P ")) {
                String[] p = line.split("\\s+", 3);
                if (p.length < 3) { bad++; continue; }
                try {
                    int fileId = Integer.parseInt(p[1]);
                    BlockData data = Bukkit.createBlockData(p[2]);
                    paletteIndex.put(fileId, t.palette.size());
                    t.palette.add(data);
                } catch (IllegalArgumentException e) {
                    bad++;
                    plugin.getLogger().warning("Island template: unknown block '" + p[2] + "' (skipped).");
                }
            } else if (line.startsWith("B ")) {
                String[] p = line.split("\\s+");
                if (p.length < 5) { bad++; continue; }
                try {
                    Integer pi = paletteIndex.get(Integer.parseInt(p[4]));
                    if (pi == null) { bad++; continue; }
                    blocks.add(new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                            Integer.parseInt(p[3]), pi});
                } catch (NumberFormatException e) {
                    bad++;
                }
            }
        }
        if (bad > 0) plugin.getLogger().warning("Island template: skipped " + bad + " invalid line(s).");

        // Paste bottom-up so supporting blocks always exist before plants/water.
        blocks.sort((a, b) -> Integer.compare(a[1], b[1]));
        int n = blocks.size();
        t.dx = new int[n]; t.dy = new int[n]; t.dz = new int[n]; t.id = new int[n];
        for (int i = 0; i < n; i++) {
            int[] b = blocks.get(i);
            t.dx[i] = b[0]; t.dy[i] = b[1]; t.dz[i] = b[2]; t.id[i] = b[3];
        }
        return t;
    }

    // ------------------------------------------------------------------
    // Pasting
    // ------------------------------------------------------------------

    /**
     * Pastes the island so that {@code dy = 0} sits on {@code surfaceY}, centred on {@code (cx, cz)}.
     * Physics are disabled so plants, water and leaves are placed exactly as saved.
     *
     * @return number of blocks placed
     */
    public int paste(World world, int cx, int surfaceY, int cz) {
        int placed = 0;
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();
        for (int i = 0; i < dx.length; i++) {
            int y = surfaceY + dy[i];
            if (y < minY || y >= maxY) continue;
            Block b = world.getBlockAt(cx + dx[i], y, cz + dz[i]);
            b.setBlockData(palette.get(id[i]), false);
            placed++;
        }
        return placed;
    }

    // ------------------------------------------------------------------
    // Capturing / saving (used by /isadmin template save)
    // ------------------------------------------------------------------

    /**
     * Saves the blocks in a box around {@code centre} (the block the admin stands on is {@code dy = 0}).
     *
     * @return number of non-air blocks written
     */
    public static int capture(Location centre, int radius, int below, int above, File target) throws IOException {
        World world = centre.getWorld();
        if (world == null) throw new IOException("no world");
        int cx = centre.getBlockX(), cy = centre.getBlockY(), cz = centre.getBlockZ();

        Map<String, Integer> palette = new LinkedHashMap<>();
        List<String> lines = new ArrayList<>();
        for (int y = cy - below; y <= cy + above; y++) {
            if (y < world.getMinHeight() || y >= world.getMaxHeight()) continue;
            for (int z = cz - radius; z <= cz + radius; z++) {
                for (int x = cx - radius; x <= cx + radius; x++) {
                    Block b = world.getBlockAt(x, y, z);
                    Material m = b.getType();
                    if (m.isAir()) continue;
                    String data = b.getBlockData().getAsString();
                    int pid = palette.computeIfAbsent(data, k -> palette.size());
                    lines.add("B " + (x - cx) + " " + (y - cy) + " " + (z - cz) + " " + pid);
                }
            }
        }

        List<String> out = new ArrayList<>();
        out.add("# SB-Islands island template - captured in-game with /isadmin template save.");
        out.add("# Coordinates are relative to the island centre; dy=0 is the surface layer (spawn is dy=+1).");
        out.add("FORMAT 1");
        palette.forEach((data, pid) -> out.add("P " + pid + " " + data));
        out.addAll(lines);

        File parent = target.getParentFile();
        if (parent != null) parent.mkdirs();
        Files.write(target.toPath(), out, StandardCharsets.UTF_8);
        return lines.size();
    }
}
