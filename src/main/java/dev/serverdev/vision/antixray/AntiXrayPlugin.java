package dev.serverdev.vision.antixray;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.ClientVersion;
import dev.serverdev.vision.anticore.api.AntiCoreApi;
import dev.serverdev.vision.antixray.command.AntiXrayCommand;
import dev.serverdev.vision.antixray.config.ConfigLoader;
import dev.serverdev.vision.antixray.config.Messages;
import dev.serverdev.vision.antixray.config.PluginConfig;
import dev.serverdev.vision.antixray.mask.XrayMaskLayer;
import dev.serverdev.vision.antixray.packet.XrayPacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class AntiXrayPlugin extends JavaPlugin {
    private PluginConfig config;
    private Messages messages;
    private AntiCoreApi core;
    private XrayMaskLayer layer;
    private PacketListenerCommon packetListener;
    private volatile boolean debug;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!new File(getDataFolder(), "messages.yml").exists()) {
            saveResource("messages.yml", false);
        }
        if (PacketEvents.getAPI() == null) {
            getLogger().severe("PacketEvents is not initialized; disabling AntiXray");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        core = getServer().getServicesManager().load(AntiCoreApi.class);
        if (core == null) {
            getLogger().severe("AntiCore is not available; disabling AntiXray");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        startRuntime();
        dev.serverdev.vision.anticore.diag.UpdateChecker.check(this, "csgo228cheese-blip/AntiXray");
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
                event.registrar().register("antixray", List.of("axray"), new AntiXrayCommand(this)));
    }

    @Override
    public void onDisable() {
        if (packetListener != null) {
            try {
                PacketEvents.getAPI().getEventManager().unregisterListener(packetListener);
            } catch (RuntimeException ignored) {
                // PacketEvents may already be shutting down
            }
            packetListener = null;
        }
        if (core != null) {
            core.unregisterLayers(this);
        }
        layer = null;
    }

    private void startRuntime() {
        config = ConfigLoader.load(this, getLogger());
        messages = Messages.load(this);
        debug = config.debug();
        ClientVersion version = PacketEvents.getAPI().getServerManager().getVersion().toClientVersion();
        layer = new XrayMaskLayer(version, config, getLogger(), core);
        core.registerLayer(this, layer);
        packetListener = PacketEvents.getAPI().getEventManager().registerListener(
                new XrayPacketListener(this), PacketListenerPriority.MONITOR);
        getLogger().info("AntiXray enabled (ores=" + config.ores().size()
                + ", surface-layers=" + config.surfaceLayers() + ")");
    }

    public void reloadPlugin() {
        core.unregisterLayers(this);
        config = ConfigLoader.load(this, getLogger());
        messages = Messages.load(this);
        debug = config.debug();
        ClientVersion version = PacketEvents.getAPI().getServerManager().getVersion().toClientVersion();
        layer = new XrayMaskLayer(version, config, getLogger(), core);
        core.registerLayer(this, layer);
        for (Player player : getServer().getOnlinePlayers()) {
            core.markDirty(player);
        }
        Set<Long> chunks = new HashSet<>();
        int radius = Math.max(2, Math.min(8, getServer().getViewDistance()));
        for (Player player : getServer().getOnlinePlayers()) {
            int cx = player.getLocation().getBlockX() >> 4;
            int cz = player.getLocation().getBlockZ() >> 4;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    chunks.add((((long) (cx + dx)) << 32) ^ ((cz + dz) & 0xFFFFFFFFL));
                }
            }
        }
        for (long key : chunks) {
            int cx = (int) (key >> 32);
            int cz = (int) key;
            for (World world : getServer().getWorlds()) {
                if (!world.getPlayers().isEmpty()) {
                    world.refreshChunk(cx, cz);
                }
            }
        }
    }

    public PluginConfig config() {
        return config;
    }

    public Messages messages() {
        return messages;
    }

    public AntiCoreApi core() {
        return core;
    }

    public XrayMaskLayer layer() {
        return layer;
    }

    public boolean debug() {
        return debug;
    }

    public boolean toggleDebug() {
        debug = !debug;
        if (layer != null) {
            }
        return debug;
    }
}
