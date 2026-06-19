package me.joycasino.menu;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import me.joycasino.JoyCasino;
import me.joycasino.utils.ConfigManager;
import me.joycasino.utils.GuiUtils;
import me.joycasino.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class CoinflipSideMenu {
   private static final int SIZE = 27;
   private static final int SLOT_HEADS = 11;
   private static final int SLOT_CENTER = 13;
   private static final int SLOT_TAILS = 15;
   private final JoyCasino plugin;
   private final Map<UUID, Boolean> selectedSide = new HashMap();
   private final Map<UUID, Double> pendingBet = new HashMap();
   private final Set<Inventory> menuInvs = Collections.newSetFromMap(new ConcurrentHashMap());

   public CoinflipSideMenu(JoyCasino plugin) {
      this.plugin = plugin;
   }

   public void open(Player player, double bet) {
      this.pendingBet.put(player.getUniqueId(), bet);
      this.selectedSide.remove(player.getUniqueId());
      Inventory inv = this.buildInventory((Boolean)null);
      this.menuInvs.add(inv);
      this.plugin.registerCasinoInventory(inv);
      player.openInventory(inv);
   }

   public void handleClick(Player player, int slot) {
      if (slot == 11) {
         this.selectedSide.put(player.getUniqueId(), true);
         this.refreshInventory(player);
      } else if (slot == 15) {
         this.selectedSide.put(player.getUniqueId(), false);
         this.refreshInventory(player);
      } else if (slot == 13) {
         Boolean chosen = (Boolean)this.selectedSide.get(player.getUniqueId());
         if (chosen == null) {
            return;
         }

         double bet = (Double)this.pendingBet.getOrDefault(player.getUniqueId(), (double)0.0F);
         this.cleanup(player);
         player.closeInventory();
         this.plugin.getCoinflipGame().start(player, bet, chosen);
      }

   }

   public void cancelSelection(Player player) {
      this.cleanup(player);
   }

   public boolean isMenuInventory(Player player, Inventory inv) {
      return this.menuInvs.contains(inv) && this.pendingBet.containsKey(player.getUniqueId());
   }

   public boolean isAnyMenuInventory(Inventory inv) {
      return this.menuInvs.contains(inv);
   }

   private Inventory buildInventory(Boolean chosen) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse("<gradient:#ffe259:#ffa751>✦ Выбери сторону ✦</gradient>"));
      this.fillBackground(inv, chosen);
      return inv;
   }

   private void fillBackground(Inventory inv, Boolean chosen) {
      ConfigManager cfg = this.plugin.getConfigManager();
      GuiUtils.fillShimmerRow(inv, 0);
      GuiUtils.fillShimmerRow(inv, 18);
      inv.setItem(9, GuiUtils.limePane());
      inv.setItem(17, GuiUtils.limePane());
      inv.setItem(10, GuiUtils.blackPane());
      inv.setItem(12, GuiUtils.blackPane());
      inv.setItem(14, GuiUtils.blackPane());
      inv.setItem(16, GuiUtils.blackPane());
      boolean headsSelected = Boolean.TRUE.equals(chosen);
      inv.setItem(11, this.makeSideItem(Material.SUNFLOWER, cfg.getCoinflipHeadsName(), List.of("<gray>Нажмите, чтобы выбрать", "", headsSelected ? "<gradient:#52b788:#d8f3dc>✔ Выбрано!</gradient>" : "<dark_gray>Не выбрано"), headsSelected));
      boolean tailsSelected = Boolean.FALSE.equals(chosen);
      inv.setItem(15, this.makeSideItem(Material.IRON_INGOT, cfg.getCoinflipTailsName(), List.of("<gray>Нажмите, чтобы выбрать", "", tailsSelected ? "<gradient:#52b788:#d8f3dc>✔ Выбрано!</gradient>" : "<dark_gray>Не выбрано"), tailsSelected));
      if (chosen != null) {
         inv.setItem(13, GuiUtils.createItem(Material.LIME_STAINED_GLASS_PANE, "<gradient:#52b788:#d8f3dc><bold>▶ ИГРАТЬ</bold></gradient>", List.of("<#d8f3dc>Сторона выбрана!", "", "<gradient:#A8E6CF:#d8f3dc>Нажмите, чтобы бросить монету!")));
      } else {
         inv.setItem(13, GuiUtils.createItem(Material.GRAY_STAINED_GLASS_PANE, "<gray>Выберите сторону", List.of("<dark_gray>Нажмите на Орла или Решку", "<dark_gray>чтобы активировать кнопку.")));
      }

   }

   private void refreshInventory(Player player) {
      Inventory inv = player.getOpenInventory().getTopInventory();
      if (this.menuInvs.contains(inv)) {
         Boolean chosen = (Boolean)this.selectedSide.get(player.getUniqueId());
         this.fillBackground(inv, chosen);
      }
   }

   private ItemStack makeSideItem(Material mat, String name, List<String> lore, boolean glow) {
      ItemStack item = GuiUtils.createItem(mat, name, lore);
      if (glow) {
         ItemMeta meta = item.getItemMeta();
         if (meta != null) {
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(new ItemFlag[]{ItemFlag.HIDE_ENCHANTS});
            item.setItemMeta(meta);
         }
      }

      return item;
   }

   private void cleanup(Player player) {
      UUID uuid = player.getUniqueId();
      this.selectedSide.remove(uuid);
      this.pendingBet.remove(uuid);
      Inventory inv = player.getOpenInventory().getTopInventory();
      this.menuInvs.remove(inv);
   }
}
