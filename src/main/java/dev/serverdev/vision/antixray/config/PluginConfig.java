package dev.serverdev.vision.antixray.config;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record PluginConfig(
        int configVersion,
        boolean enabled,
        int surfaceLayers,
        List<String> ores,
        String fillMaterial,
        Replacements replacements,
        Map<String, Boolean> worlds,
        Map<String, WorldOptions> worldOptions,
        boolean debug
) {
    public boolean worldEnabled(String worldName) {
        WorldOptions options = worldOptions.get(worldName.toLowerCase(java.util.Locale.ROOT));
        return options == null ? worlds.getOrDefault(worldName, true) : options.enabled();
    }

    public WorldOptions worldOptions(String worldName) {
        WorldOptions options = worldOptions.get(worldName.toLowerCase(java.util.Locale.ROOT));
        return options == null
                ? new WorldOptions(worldEnabled(worldName), surfaceLayers, fillMaterial)
                : options;
    }

    public record WorldOptions(boolean enabled, int surfaceLayers, String fillMaterial) {
        public WorldOptions {
            surfaceLayers = Math.max(0, Math.min(32, surfaceLayers));
            fillMaterial = fillMaterial == null || fillMaterial.isBlank() ? "AUTO" : fillMaterial;
        }
    }

    public enum ReplacementMode { FILL, RANDOM }

    /** One material and its weight inside a random replacement list. */
    public record WeightedEntry(String material, int weight) {
    }

    /**
     * Orebfuscator-style random block list: while the world name is in {@code worlds}
     * (empty or "*" = every world) and the Y coordinate is inside [minY, maxY], hidden ores
     * may be replaced with one of these blocks, chosen by weight.
     */
    public record RandomBlockList(String name, Set<String> worlds, int minY, int maxY,
                                  List<WeightedEntry> blocks) {
        public boolean matches(String worldName, int y) {
            if (y < minY || y > maxY) {
                return false;
            }
            return worlds.isEmpty() || worlds.contains("*") || worlds.contains(worldName.toLowerCase());
        }
    }

    public record Replacements(ReplacementMode mode, boolean layer, List<RandomBlockList> randomBlocks) {
        public Replacements {
            randomBlocks = randomBlocks == null ? List.of() : List.copyOf(randomBlocks);
        }
    }
}
