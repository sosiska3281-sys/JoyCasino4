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
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public class BetMenu {
   private static final int SIZE = 27;
   private static final int SLOT_NUGGET = 11;
   private static final int SLOT_INFO = 13;
   private static final int SLOT_START = 15;
   private final JoyCasino plugin;
   private final Map<UUID, String> openFor = new HashMap();
   private final Set<Inventory> betMenuInventories = Collections.newSetFromMap(new ConcurrentHashMap());

   public BetMenu(JoyCasino plugin) {
      this.plugin = plugin;
   }

   public void open(Player player, String gameName) {
      this.openFor.put(player.getUniqueId(), gameName);
      double bet = this.plugin.getPlayerBet(player.getUniqueId());
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse(this.plugin.getConfigManager().getBetMenuTitle()));
      this.buildInventory(inv, bet, gameName);
      this.betMenuInventories.add(inv);
      this.plugin.registerCasinoInventory(inv);
      player.openInventory(inv);
   }

   private void buildInventory(Inventory inv, double bet, String gameName) {
      GuiUtils.fillShimmerRow(inv, 0);
      GuiUtils.fillShimmerRow(inv, 18);
      inv.setItem(9, GuiUtils.limePane());
      inv.setItem(17, GuiUtils.limePane());
      inv.setItem(10, GuiUtils.blackPane());
      inv.setItem(12, GuiUtils.blackPane());
      inv.setItem(14, GuiUtils.blackPane());
      inv.setItem(16, GuiUtils.blackPane());
      inv.setItem(11, this.buildNuggetItem(bet));
      inv.setItem(13, this.buildInfoItem(bet, gameName));
      inv.setItem(15, this.buildStartItem(bet, gameName));
   }

   private void refreshInventory(Player player, double bet) {
      Inventory inv = player.getOpenInventory().getTopInventory();
      if (this.plugin.isCasinoInventory(inv)) {
         String gameName = (String)this.openFor.getOrDefault(player.getUniqueId(), "?");
         inv.setItem(11, this.buildNuggetItem(bet));
         inv.setItem(13, this.buildInfoItem(bet, gameName));
         inv.setItem(15, this.buildStartItem(bet, gameName));
      }
   }

   private ItemStack buildNuggetItem(double bet) {
      ConfigManager cfg = this.plugin.getConfigManager();
      double small = cfg.getBetStepSmall();
      double large = cfg.getBetStepLarge();
      return GuiUtils.createItem(Material.GOLD_NUGGET, "<gradient:#f9c74f:#f8961e><bold>Самородок удачи</bold></gradient>", List.of("<#d8f3dc>Текущая ставка: <white>" + MessageUtils.formatMoney(bet), "", "<gradient:#52b788:#d8f3dc>ЛКМ:</gradient>           <white>+" + MessageUtils.formatMoney(small), "<gradient:#52b788:#d8f3dc>Shift + ЛКМ:</gradient>   <white>+" + MessageUtils.formatMoney(large), "<#95d5b2>ПКМ:           <white>-" + MessageUtils.formatMoney(small), "<#95d5b2>Shift + ПКМ:   <white>-" + MessageUtils.formatMoney(large)));
   }

   private ItemStack buildInfoItem(double bet, String gameName) {
      String var10000;
      switch (gameName) {
         case "crash" -> var10000 = "<gradient:#52b788:#d8f3dc>✦ КРАШ</gradient>";
         case "wheel" -> var10000 = "<gradient:#52b788:#d8f3dc>✦ КОЛЕСО ФОРТУНЫ</gradient>";
         case "thimblerig" -> var10000 = "<gradient:#52b788:#d8f3dc>✦ НАПЕРСТКИ</gradient>";
         case "racing" -> var10000 = "<gradient:#52b788:#d8f3dc>✦ КОННЫЕ СКАЧКИ</gradient>";
         case "treasure" -> var10000 = "<gradient:#52b788:#d8f3dc>✦ КЛАД</gradient>";
         case "coinflip" -> var10000 = "<gradient:#ffe259:#ffa751>✦ МОНЕТКА</gradient>";
         default -> var10000 = gameName;
      }

      String gameDisplay = var10000;
      double minBet = this.getMinBet(gameName);
      Material var7 = Material.PAPER;
      String var10003 = MessageUtils.formatMoney(bet);
      var10003 = "<#d8f3dc>Ставка: <white>" + var10003;
      String var10004 = MessageUtils.formatMoney(minBet);
      return GuiUtils.createItem(var7, gameDisplay, List.of("", var10003, "<#d8f3dc>Минимум: <white>" + var10004, "", bet >= minBet ? "<gradient:#52b788:#d8f3dc>✔ Ставка принята</gradient>" : "<red>✘ Ставка ниже минимума"));
   }

   private ItemStack buildStartItem(double bet, String gameName) {
      double minBet = this.getMinBet(gameName);
      boolean canStart = bet >= minBet;
      return canStart ? GuiUtils.createItem(Material.LIME_STAINED_GLASS_PANE, "<gradient:#52b788:#d8f3dc><bold>▶ НАЧАТЬ ИГРУ</bold></gradient>", List.of("<#d8f3dc>Ставка: <white>" + MessageUtils.formatMoney(bet), "", "<gradient:#A8E6CF:#d8f3dc>Нажмите для старта!</gradient>")) : GuiUtils.createItem(Material.RED_STAINED_GLASS_PANE, "<red><bold>✘ Недостаточно ставки</bold>", List.of("<gray>Минимум: <white>" + MessageUtils.formatMoney(minBet), "<gray>Увеличьте ставку самородком."));
   }

   public void handleClick(Player player, int slot, ClickType clickType) {
      String gameName = this.openFor.get(player.getUniqueId());
      if (gameName != null) {
         if (slot == 11) {
            ConfigManager cfg = this.plugin.getConfigManager();
            double stepSmall = cfg.getBetStepSmall();
            double stepLarge = cfg.getBetStepLarge();
            double current = this.plugin.getPlayerBet(player.getUniqueId());
            double var10000;
            switch (clickType) {
               case LEFT -> var10000 = stepSmall;
               case SHIFT_LEFT -> var10000 = stepLarge;
               case RIGHT -> var10000 = -stepSmall;
               case SHIFT_RIGHT -> var10000 = -stepLarge;
               default -> var10000 = (double)0.0F;
            }

            double delta = var10000;
            this.plugin.setPlayerBet(player.getUniqueId(), Math.max((double)0.0F, current + delta));
            this.refreshInventory(player, this.plugin.getPlayerBet(player.getUniqueId()));
         } else if (slot == 15) {
            double bet = this.plugin.getPlayerBet(player.getUniqueId());
            double minBet = this.getMinBet(gameName);
            if (bet < minBet) {
               MessageUtils.sendMsg(player, this.plugin.getConfigManager().getMsgMinBet(), "{min}", MessageUtils.formatMoney(minBet));
               return;
            }

            if (!this.plugin.getEconomyManager().has(player, bet)) {
               MessageUtils.send(player, this.plugin.getConfigManager().getMsgInsufficientFunds());
               return;
            }

            this.openFor.remove(player.getUniqueId());
            this.plugin.clearPendingGame(player.getUniqueId());
            player.closeInventory();
            this.launchGame(player, gameName, bet);
         }

      }
   }

   private void launchGame(Player player, String gameName, double bet) {
      switch (gameName) {
         case "crash" -> this.plugin.getCrashGame().start(player, bet);
         case "wheel" -> this.plugin.getWheelGame().start(player, bet);
         case "thimblerig" -> this.plugin.getThimblerigGame().start(player, bet);
         case "racing" -> this.plugin.getRacingGame().openSelection(player, bet);
         case "treasure" -> this.plugin.getTreasureGame().start(player, bet);
         case "coinflip" -> this.plugin.getCoinflipSideMenu().open(player, bet);
      }

   }

   private double getMinBet(String gameName) {
      ConfigManager cfg = this.plugin.getConfigManager();
      double var10000;
      switch (gameName) {
         case "crash" -> var10000 = cfg.getCrashMinBet();
         case "wheel" -> var10000 = cfg.getWheelMinBet();
         case "thimblerig" -> var10000 = cfg.getThimblerigMinBet();
         case "racing" -> var10000 = cfg.getRacingMinBet();
         case "treasure" -> var10000 = cfg.getTreasureMinBet();
         case "coinflip" -> var10000 = cfg.getCoinflipMinBet();
         default -> var10000 = (double)0.0F;
      }

      return var10000;
   }

   public boolean isBetMenuInventory(Player player, Inventory inv) {
      return this.betMenuInventories.contains(inv) && this.openFor.containsKey(player.getUniqueId());
   }

   public boolean isBetMenuInventoryRaw(Inventory inv) {
      return this.betMenuInventories.contains(inv);
   }

   public void onClose(Player player) {
      this.openFor.remove(player.getUniqueId());
      Inventory inv = player.getOpenInventory().getTopInventory();
      this.betMenuInventories.remove(inv);
   }
}
