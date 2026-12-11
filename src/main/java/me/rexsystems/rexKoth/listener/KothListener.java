package me.rexsystems.rexKoth.listener;

import me.rexsystems.rexKoth.RexKoth;
import me.rexsystems.rexKoth.koth.ActiveKoth;
import me.rexsystems.rexKoth.koth.Selections;
import me.rexsystems.rexKoth.util.MessageService;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.Map;

public final class KothListener implements Listener {

    private final RexKoth plugin;

    public KothListener(RexKoth plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.LEFT_CLICK_BLOCK && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        if (!plugin.wand().isWand(event.getItem()) || !player.hasPermission("rexkoth.admin")) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        event.setCancelled(true);
        int index = action == Action.LEFT_CLICK_BLOCK ? 1 : 2;
        plugin.selections().set(player.getUniqueId(), index,
                new Selections.Corner(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()));
        MessageService.send(player, plugin.getConfigManager().settings().prefixed("corner-set"), Map.of(
                "corner", String.valueOf(index),
                "x", String.valueOf(block.getX()),
                "y", String.valueOf(block.getY()),
                "z", String.valueOf(block.getZ()),
                "world", block.getWorld().getName()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        ActiveKoth koth = plugin.koth().active();
        if (koth != null) {
            event.getPlayer().hideBossBar(koth.bossBar());
        }
        plugin.selections().clear(event.getPlayer().getUniqueId());
    }
}
