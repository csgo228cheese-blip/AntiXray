package dev.serverdev.vision.antixray.command;

import dev.serverdev.vision.antixray.AntiXrayPlugin;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AntiXrayCommand implements BasicCommand {
    private final AntiXrayPlugin plugin;

    public AntiXrayCommand(AntiXrayPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        if (args.length == 0) {
            if (allowed(sender, "antixray.command.help")) {
                plugin.messages().sendList(sender, "command.help", Map.of());
            }
            return;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> {
                if (allowed(sender, "antixray.command.help")) {
                    plugin.messages().sendList(sender, "command.help", Map.of());
                }
            }
            case "reload" -> {
                if (!allowed(sender, "antixray.command.reload")) return;
                long start = System.nanoTime();
                plugin.reloadPlugin();
                long millis = (System.nanoTime() - start) / 1_000_000L;
                plugin.messages().send(sender, "command.reloaded", Map.of("time", Long.toString(millis)));
            }
            case "status" -> {
                if (allowed(sender, "antixray.command.status")) status(sender);
            }
            case "probe" -> {
                if (allowed(sender, "antixray.command.probe")) probe(sender);
            }
            case "lists" -> {
                if (allowed(sender, "antixray.command.lists")) lists(sender);
            }
            case "debug" -> {
                if (!allowed(sender, "antixray.command.debug")) return;
                boolean now = plugin.toggleDebug();
                plugin.messages().send(sender, now ? "command.debug-on" : "command.debug-off", Map.of());
            }
            default -> plugin.messages().send(sender, "command.unknown", Map.of());
        }
    }

    private void status(CommandSender sender) {
        plugin.messages().send(sender, "command.status.header", Map.of());
        line(sender, "enabled", Boolean.toString(plugin.config().enabled()));
        line(sender, "ores configured", Integer.toString(plugin.config().ores().size()));
        line(sender, "surface layers", Integer.toString(plugin.config().surfaceLayers()));
        line(sender, "replacement mode", plugin.config().replacements().mode().name()
                + (plugin.config().replacements().layer() ? " (layer)" : ""));
        line(sender, "random block lists", Integer.toString(plugin.config().replacements().randomBlocks().size()));
        line(sender, "cached chunks", Long.toString(plugin.layer().cachedChunks()));
        line(sender, "chunks with ores", Long.toString(plugin.layer().chunksWithOres()));
        line(sender, "ores hidden", Long.toString(plugin.layer().oresHidden()));
        line(sender, "debug", Boolean.toString(plugin.debug()));
    }

    private void probe(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "command.probe.player-only", Map.of());
            return;
        }
        Block target = player.getTargetBlockExact(8);
        if (target == null) {
            plugin.messages().send(sender, "command.probe.no-target", Map.of());
            return;
        }
        int x = target.getX();
        int y = target.getY();
        int z = target.getZ();
        String block = target.getType().name();
        boolean ore = plugin.config().ores().stream().anyMatch(name -> name.equalsIgnoreCase(block));
        int surface = plugin.core().surfaceY(player.getWorld(), x, z);
        boolean hidden = plugin.core().isHidden(player, x, y, z, plugin.config().surfaceLayers());
        plugin.messages().send(sender, "command.probe.header", Map.of());
        plugin.messages().send(sender, "command.probe.block", Map.of(
                "block", block,
                "ore", Boolean.toString(ore),
                "surface", Integer.toString(surface),
                "hidden", Boolean.toString(hidden)));
    }

    private void lists(CommandSender sender) {
        var replacements = plugin.config().replacements();
        plugin.messages().send(sender, "command.lists.header", Map.of(
                "mode", replacements.mode().name(),
                "layer", Boolean.toString(replacements.layer())));
        if (replacements.randomBlocks().isEmpty()) {
            plugin.messages().send(sender, "command.lists.empty", Map.of());
            return;
        }
        for (var list : replacements.randomBlocks()) {
            plugin.messages().send(sender, "command.lists.entry", Map.of(
                    "name", list.name(),
                    "worlds", list.worlds().isEmpty() ? "*" : String.join(",", list.worlds()),
                    "min", Integer.toString(list.minY()),
                    "max", Integer.toString(list.maxY()),
                    "blocks", Integer.toString(list.blocks().size())));
        }
    }

    private boolean allowed(CommandSender sender, String node) {
        if (sender.hasPermission(node)) return true;
        plugin.messages().send(sender, "command.no-permission", Map.of());
        return false;
    }

    private void line(CommandSender sender, String key, String value) {
        plugin.messages().send(sender, "command.status.line", Map.of("key", key, "value", value));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length > 1) return List.of();
        String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        return List.of("help", "status", "reload", "probe", "lists", "debug").stream()
                .filter(s -> s.startsWith(prefix))
                .filter(s -> source.getSender().hasPermission("antixray.command." + s))
                .toList();
    }

    @Override
    public String permission() {
        return null;
    }
}