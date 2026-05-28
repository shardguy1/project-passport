package com.passport.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class ModsGUIListener implements Listener {

    private final PassportPlugin plugin;
    private static final String TITLE_PREFIX = "Mods of ";

    private final Map<UUID, List<PassportPlugin.ModInfo>> openModLists = new HashMap<>();
    private final Map<UUID, Integer> currentPages = new HashMap<>();

    public ModsGUIListener(PassportPlugin plugin) {
        this.plugin = plugin;
    }

    public void openGUI(Player player, List<PassportPlugin.ModInfo> mods, String targetName) {
        int itemsPerPage = 45;
        int totalPages = (int) Math.ceil((double) mods.size() / itemsPerPage);
        int initialPage = 0;

        Inventory inv = Bukkit.createInventory(new ModsGUIHolder(), 54,
                Component.text(TITLE_PREFIX + targetName));

        openModLists.put(player.getUniqueId(), mods);
        currentPages.put(player.getUniqueId(), initialPage);
        renderPage(inv, mods, initialPage, totalPages);
        player.openInventory(inv);
    }

    private void renderPage(Inventory inv, List<PassportPlugin.ModInfo> mods, int page, int totalPages) {
        inv.clear();
        int start = page * 45;
        int end = Math.min(start + 45, mods.size());
        for (int i = start, slot = 0; i < end; i++, slot++) {
            PassportPlugin.ModInfo mod = mods.get(i);
            boolean blacklisted = plugin.isBlacklisted(mod);
            Material icon = blacklisted ? Material.RED_STAINED_GLASS_PANE : Material.GREEN_STAINED_GLASS_PANE;
            ItemStack item = new ItemStack(icon);
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text((blacklisted ? "§4[!] " : "§a") + mod.name()));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("ID: " + mod.id(), NamedTextColor.GRAY));
            lore.add(blacklisted ? Component.text("BLACKLISTED", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                    : Component.text("Allowed", NamedTextColor.GREEN));
            meta.lore(lore);
            item.setItemMeta(meta);
            inv.setItem(slot, item);
        }

        if (totalPages > 1) {
            ItemStack prev = new ItemStack(Material.ARROW);
            ItemMeta prevMeta = prev.getItemMeta();
            prevMeta.displayName(Component.text("Previous Page", NamedTextColor.YELLOW));
            prev.setItemMeta(prevMeta);
            if (page > 0) inv.setItem(45, prev);

            ItemStack next = new ItemStack(Material.ARROW);
            ItemMeta nextMeta = next.getItemMeta();
            nextMeta.displayName(Component.text("Next Page", NamedTextColor.YELLOW));
            next.setItemMeta(nextMeta);
            if (page < totalPages - 1) inv.setItem(53, next);

            ItemStack pageInfo = new ItemStack(Material.PAPER);
            ItemMeta infoMeta = pageInfo.getItemMeta();
            infoMeta.displayName(Component.text("Page " + (page + 1) + "/" + totalPages, NamedTextColor.WHITE));
            pageInfo.setItemMeta(infoMeta);
            inv.setItem(49, pageInfo);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ModsGUIHolder)) return;
        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();
        List<PassportPlugin.ModInfo> mods = openModLists.get(player.getUniqueId());
        if (mods == null) return;

        int page = currentPages.getOrDefault(player.getUniqueId(), 0);
        int totalPages = (int) Math.ceil((double) mods.size() / 45);

        if (slot == 45 && page > 0) {
            currentPages.put(player.getUniqueId(), page - 1);
            renderPage(event.getInventory(), mods, page - 1, totalPages);
        } else if (slot == 53 && page < totalPages - 1) {
            currentPages.put(player.getUniqueId(), page + 1);
            renderPage(event.getInventory(), mods, page + 1, totalPages);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof ModsGUIHolder) {
            UUID id = event.getPlayer().getUniqueId();
            openModLists.remove(id);
            currentPages.remove(id);
        }
    }

    private static class ModsGUIHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() { return null; }
    }
}