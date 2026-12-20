package dev.serverdev.vision.antixray.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

public final class ConfigLoader {
    private ConfigLoader() {
    }

    public static PluginConfig load(JavaPlugin plugin, Logger logger) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "config.yml"));
        int version = yaml.getInt("config-version", 3);
        if (version < 1 || version > 3) {
            logger.warning("Unknown config-version " + version + "; loading with v3 semantics");
        }
        List<String> ores = yaml.getStringList("ores");
        if (ores.isEmpty()) {
            logger.warning("ores list is empty; AntiXray will not hide anything");
        }
        Map<String, Boolean> worlds = new HashMap<>();
        Map<String, PluginConfig.WorldOptions> worldOptions = new HashMap<>();
        int defaultLayers = clamp(yaml.getInt("surface-layers", 0));
        String defaultFill = yaml.getString("fill-material", "AUTO");
        ConfigurationSection section = yaml.getConfigurationSection("worlds");
        if (section != null) {
            for (String name : section.getKeys(false)) {
                String key = name.toLowerCase(Locale.ROOT);
                ConfigurationSection world = section.getConfigurationSection(name);
                if (world == null) {
                    boolean enabled = section.getBoolean(name, true);
                    worlds.put(name, enabled);
                    worldOptions.put(key, new PluginConfig.WorldOptions(enabled, defaultLayers, defaultFill));
                    continue;
                }
                boolean enabled = world.getBoolean("enabled", true);
                worlds.put(name, enabled);
                worldOptions.put(key, new PluginConfig.WorldOptions(
                        enabled,
                        world.getInt("surface-layers", defaultLayers),
                        world.getString("fill-material", defaultFill)));
            }
        }
        PluginConfig.Replacements replacements = loadReplacements(yaml, logger);
        return new PluginConfig(
                version,
                yaml.getBoolean("enabled", true),
                defaultLayers,
                List.copyOf(ores),
                defaultFill,
                replacements,
                Map.copyOf(worlds),
                Map.copyOf(worldOptions),
                yaml.getBoolean("debug", false)
        );
    }

    private static PluginConfig.Replacements loadReplacements(YamlConfiguration yaml, Logger logger) {
        String rawMode = yaml.getString("replacements.mode", "FILL");
        PluginConfig.ReplacementMode mode = "RANDOM".equalsIgnoreCase(rawMode)
                ? PluginConfig.ReplacementMode.RANDOM : PluginConfig.ReplacementMode.FILL;
        if (!"FILL".equalsIgnoreCase(rawMode) && mode != PluginConfig.ReplacementMode.RANDOM) {
            logger.warning("Unknown replacements.mode '" + rawMode + "'; using FILL");
        }
        boolean layer = yaml.getBoolean("replacements.layer", false);
        List<PluginConfig.RandomBlockList> lists = new ArrayList<>();
        List<?> rawLists = yaml.getList("replacements.random-blocks");
        if (rawLists != null) {
            int index = 0;
            for (Object raw : rawLists) {
                index++;
                if (!(raw instanceof Map<?, ?> map)) {
                    logger.warning("replacements.random-blocks[" + index + "] is not a section; ignored");
                    continue;
                }
                String name = stringValue(map.get("name"), "list-" + index);
                Set<String> listWorlds = new LinkedHashSet<>();
                Object worldsRaw = map.get("worlds");
                if (worldsRaw instanceof List<?> worldList) {
                    for (Object w : worldList) {
                        if (w != null) listWorlds.add(w.toString().trim().toLowerCase(Locale.ROOT));
                    }
                }
                int minY = intValue(map.get("min-y"), -2048);
                int maxY = intValue(map.get("max-y"), 2047);
                if (minY > maxY) {
                    int swap = minY;
                    minY = maxY;
                    maxY = swap;
                }
                Map<String, Integer> weights = new LinkedHashMap<>();
                Object blocksRaw = map.get("blocks");
                if (blocksRaw instanceof Map<?, ?> blocks) {
                    for (Map.Entry<?, ?> entry : blocks.entrySet()) {
                        if (entry.getKey() == null) continue;
                        int weight = intValue(entry.getValue(), 1);
                        if (weight <= 0) {
                            logger.warning("replacements.random-blocks '" + name + "': weight for '"
                                    + entry.getKey() + "' must be positive; ignored");
                            continue;
                        }
                        weights.put(entry.getKey().toString(), weight);
                    }
                }
                if (weights.isEmpty()) {
                    logger.warning("replacements.random-blocks '" + name + "' has no blocks; ignored");
                    continue;
                }
                List<PluginConfig.WeightedEntry> blocks = new ArrayList<>(weights.size());
                for (Map.Entry<String, Integer> entry : weights.entrySet()) {
                    blocks.add(new PluginConfig.WeightedEntry(entry.getKey(), entry.getValue()));
                }
                lists.add(new PluginConfig.RandomBlockList(name, Set.copyOf(listWorlds), minY, maxY, List.copyOf(blocks)));
            }
        }
        return new PluginConfig.Replacements(mode, layer, List.copyOf(lists));
    }

    private static String stringValue(Object value, String fallback) {
        return value == null ? fallback : value.toString();
    }

    private static int intValue(Object value, int fallback) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(value.toString().trim());
            } catch (NumberFormatException ignored) {
                // fall through to fallback
            }
        }
        return fallback;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(32, value));
    }
}
