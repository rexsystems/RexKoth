package me.rexsystems.rexKoth.koth;

import me.rexsystems.rexKoth.RexKoth;
import me.rexsystems.rexKoth.config.Settings;
import me.rexsystems.rexKoth.util.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * The selection wand. It is marked with a key in its item data, so a renamed blaze rod is not a wand.
 */
public final class Wand {

    private final NamespacedKey key;

    public Wand(RexKoth plugin) {
        this.key = new NamespacedKey(plugin, "wand");
    }

    public ItemStack create(Settings settings) {
        Material material = Material.matchMaterial(settings.wandMaterial());
        if (material == null || !material.isItem() || material.isAir()) {
            material = Material.BLAZE_ROD;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(MessageService.parse(settings.wandName()).decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            for (String line : settings.wandLore()) {
                lore.add(MessageService.parse(line).decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
            item.setItemMeta(meta);
        }
        return item;
    }

    public boolean isWand(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }
}
