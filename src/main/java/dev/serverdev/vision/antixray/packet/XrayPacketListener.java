package dev.serverdev.vision.antixray.packet;

import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerBlockChange;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerMultiBlockChange;
import dev.serverdev.vision.anticore.api.AntiCoreApi;
import dev.serverdev.vision.antixray.AntiXrayPlugin;
import dev.serverdev.vision.antixray.mask.XrayMaskLayer;
import dev.serverdev.vision.antixray.mask.XrayRules;

import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Filters single and multi block-change packets that would reveal an ore which
 * AntiXray's chunk masking deliberately replaced with rock.
 */
public final class XrayPacketListener implements PacketListener {
    private final AntiXrayPlugin plugin;

    public XrayPacketListener(AntiXrayPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPacketSend(PacketSendEvent event) {
        XrayMaskLayer layer = plugin.layer();
        if (layer == null || !plugin.config().enabled()) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null || player.hasPermission("antixray.bypass")) {
            return;
        }
        World world = player.getWorld();
        if (!layer.enabled(world)) {
            return;
        }
        if (event.getPacketType() == PacketType.Play.Server.BLOCK_CHANGE) {
            WrapperPlayServerBlockChange wrapper = new WrapperPlayServerBlockChange(event);
            var pos = wrapper.getBlockPosition();
            if (hidden(player, world, layer, pos.getX(), pos.getY(), pos.getZ(), wrapper.getBlockId())) {
                event.setCancelled(true);
            }
        } else if (event.getPacketType() == PacketType.Play.Server.MULTI_BLOCK_CHANGE) {
            WrapperPlayServerMultiBlockChange wrapper = new WrapperPlayServerMultiBlockChange(event);
            WrapperPlayServerMultiBlockChange.EncodedBlock[] blocks = wrapper.getBlocks();
            if (blocks == null || blocks.length == 0) {
                return;
            }
            List<WrapperPlayServerMultiBlockChange.EncodedBlock> kept = new ArrayList<>(blocks.length);
            for (WrapperPlayServerMultiBlockChange.EncodedBlock block : blocks) {
                if (!hidden(player, world, layer, block.getX(), block.getY(), block.getZ(), block.getBlockId())) {
                    kept.add(block);
                }
            }
            if (kept.isEmpty()) {
                event.setCancelled(true);
            } else if (kept.size() != blocks.length) {
                wrapper.setBlocks(kept.toArray(new WrapperPlayServerMultiBlockChange.EncodedBlock[0]));
                event.markForReEncode(true);
            }
        }
    }

    private boolean hidden(Player player, World world, XrayMaskLayer layer,
                           int x, int y, int z, int stateId) {
        if (!layer.isOre(stateId)) {
            return false;
        }
        AntiCoreApi core = plugin.core();
        if (core == null) {
            return false;
        }
        int surface = core.surfaceY(world, x, z);
        boolean visible = core.isVisible(player, x, y, z);
        return XrayRules.shouldHide(y, surface, layer.surfaceLayers(world), visible);
    }
}
