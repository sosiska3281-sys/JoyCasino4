package me.joycasino.games;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import me.joycasino.JoyCasino;
import me.joycasino.utils.ConfigManager;
import me.joycasino.utils.GuiUtils;
import me.joycasino.utils.MessageUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitScheduler;

public class TreasureGame {
   private static final int SIZE = 9;
   private static final int INV_SIZE = 18;
   private static final int CASHOUT_SLOT = 13;
   private final JoyCasino plugin;
   private final Map<UUID, Session> sessions = new HashMap();

   public TreasureGame(JoyCasino plugin) {
      this.plugin = plugin;
   }

   public boolean hasActiveSession(Player player) {
      return this.sessions.containsKey(player.getUniqueId());
   }

   public boolean isGameInventory(Player player, Inventory inv) {
      Session s = (Session)this.sessions.get(player.getUniqueId());
      return s != null && inv.equals(s.inventory);
   }

   public boolean isAnyGameInventory(Inventory inv) {
      return this.sessions.values().stream().anyMatch((s) -> inv.equals(s.inventory));
   }

   public void setBlindMode(Player player) {
      Session s = (Session)this.sessions.get(player.getUniqueId());
      if (s != null && !s.finished) {
         s.blind = true;
         s.finished = true;
         ConfigManager cfg = this.plugin.getConfigManager();
         MessageUtils.send(player, cfg.getMsgTreasureClosed());
         StringBuilder sb = new StringBuilder();

         for(int i = 0; i < 9; ++i) {
            sb.append(this.cellChatName(s.cells[i])).append(" ");
         }

         MessageUtils.sendMsgRaw(player, cfg.getMsgTreasureBoardReveal(), "{board}", sb.toString().trim());
         this.cleanup(player, s);
      }
   }

   public void cancelAll() {
      this.sessions.clear();
   }

   public void start(Player player, double bet) {
      if (!this.plugin.getEconomyManager().withdraw(player, bet)) {
         MessageUtils.send(player, this.plugin.getConfigManager().getMsgWithdrawFailed());
      } else {
         Session session = new Session(player.getUniqueId(), bet);
         this.generateBoard(session);
         this.sessions.put(player.getUniqueId(), session);
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            Inventory inv = this.createInventory(session);
            session.inventory = inv;
            this.plugin.registerCasinoInventory(inv);
            player.openInventory(inv);
         });
      }
   }

   private void generateBoard(Session session) {
      int tntCount = this.plugin.getConfigManager().getTreasureTntCount();
      int diamondCount = this.plugin.getConfigManager().getTreasureDiamondCount();
      List<CellContent> pool = new ArrayList();

      for(int i = 0; i < tntCount; ++i) {
         pool.add(TreasureGame.CellContent.TNT);
      }

      for(int i = 0; i < diamondCount; ++i) {
         pool.add(TreasureGame.CellContent.DIAMOND);
      }

      while(pool.size() < 9) {
         pool.add(TreasureGame.CellContent.IRON);
      }

      Collections.shuffle(pool);

      for(int i = 0; i < 9; ++i) {
         session.cells[i] = (CellContent)pool.get(i);
      }

   }

   public void handleClick(Player player, int slot) {
      Session session = (Session)this.sessions.get(player.getUniqueId());
      if (session != null && !session.finished) {
         if (slot == 13 && session.currentMultiplier > (double)0.0F) {
            this.doCashout(player, session);
         } else if (slot >= 0 && slot < 9) {
            if (!session.revealed[slot]) {
               session.revealed[slot] = true;
               CellContent content = session.cells[slot];
               ConfigManager cfg = this.plugin.getConfigManager();
               switch (content.ordinal()) {
                  case 0:
                     double mult = cfg.getTreasureDiamondMultiplier();
                     session.currentMultiplier += mult;
                     this.playSound(player, cfg.getTreasureSoundDig());
                     MessageUtils.sendMsg(player, cfg.getMsgTreasureDiamondChat(), "{mult}", this.fmt(mult), "{current}", this.fmt(session.currentMultiplier), "{amount}", MessageUtils.formatMoney(session.bet * session.currentMultiplier));
                     this.refreshInventory(session, false);
                     break;
                  case 1:
                     double multIron = cfg.getTreasureIronMultiplier();
                     session.currentMultiplier += multIron;
                     this.playSound(player, cfg.getTreasureSoundDig());
                     MessageUtils.sendMsg(player, cfg.getMsgTreasureIronChat(), "{mult}", this.fmt(multIron), "{current}", this.fmt(session.currentMultiplier), "{amount}", MessageUtils.formatMoney(session.bet * session.currentMultiplier));
                     this.refreshInventory(session, false);
                     break;
                  case 2:
                     this.doExplosion(player, session);
               }

            }
         }
      }
   }

   private void doExplosion(Player player, Session session) {
      session.finished = true;
      this.plugin.getStatsManager().recordGame(player, "Клад", session.bet, 0);
      this.refreshInventory(session, true);
      ConfigManager cfg = this.plugin.getConfigManager();
      this.playSound(player, cfg.getTreasureSoundExplosion());
      MessageUtils.sendMsg(player, cfg.getMsgTreasureTntChat(), "{current}", this.fmt(session.currentMultiplier));
      MessageUtils.sendTitleMsg(player, cfg.getMsgTreasureTntTitle(), cfg.getMsgTreasureTntSub(), 5, 50, 10, "{amount}", MessageUtils.formatMoney(session.bet), "{current}", this.fmt(session.currentMultiplier));
      Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.cleanup(player, session), 60L);
   }

   private void doCashout(Player player, Session session) {
      session.finished = true;
      double winAmount = session.bet * session.currentMultiplier;
      this.plugin.getEconomyManager().deposit(player, winAmount);
      this.plugin.getStatsManager().recordGame(player, "Клад", session.bet, winAmount);
      ConfigManager cfg = this.plugin.getConfigManager();
      this.playSound(player, cfg.getTreasureSoundWin());
      MessageUtils.sendMsg(player, cfg.getMsgTreasureCashoutChat(), "{current}", this.fmt(session.currentMultiplier), "{amount}", MessageUtils.formatMoney(winAmount));
      MessageUtils.sendTitleMsg(player, cfg.getMsgTreasureCashoutTitle(), cfg.getMsgTreasureCashoutSub(), 5, 60, 10, "{current}", this.fmt(session.currentMultiplier), "{amount}", MessageUtils.formatMoney(winAmount));
      this.refreshInventory(session, true);
      Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.cleanup(player, session), 60L);
   }

   private Inventory createInventory(Session session) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 18, MessageUtils.parse("<gradient:#1b4332:#52b788>✦ Клад — откройте блоки! ✦</gradient>"));

      for(int i = 0; i < 9; ++i) {
         inv.setItem(i, this.sandItem(i));
      }

      for(int i = 9; i < 18; ++i) {
         inv.setItem(i, GuiUtils.limePane());
      }

      return inv;
   }

   private void refreshInventory(Session session, boolean revealAll) {
      if (session.inventory != null) {
         for(int i = 0; i < 9; ++i) {
            if (!revealAll && !session.revealed[i]) {
               session.inventory.setItem(i, this.sandItem(i));
            } else {
               session.inventory.setItem(i, this.revealedItem(session, i));
            }
         }

         for(int i = 9; i < 18; ++i) {
            session.inventory.setItem(i, GuiUtils.limePane());
         }

         if (session.currentMultiplier > (double)0.0F && !session.finished) {
            double potential = session.bet * session.currentMultiplier;
            session.inventory.setItem(13, GuiUtils.createItem(Material.EMERALD, "<gradient:#52b788:#d8f3dc><bold>\ud83d\udcb0 ЗАБРАТЬ КЛАД</bold></gradient>", List.of("<#95d5b2>Множитель: <white>" + this.fmt(session.currentMultiplier) + "x", "<#95d5b2>Выигрыш: <white>" + MessageUtils.formatMoney(potential), "", "<gradient:#A8E6CF:#d8f3dc>Нажмите, чтобы забрать выигрыш")));
         }

      }
   }

   private ItemStack sandItem(int slot) {
      return GuiUtils.createItem(Material.SAND, "<gradient:#52b788:#d8f3dc>Блок #" + (slot + 1) + "</gradient>", List.of("<#95d5b2>Нажмите, чтобы раскопать"));
   }

   private ItemStack revealedItem(Session session, int slot) {
      ItemStack var10000;
      switch (session.cells[slot].ordinal()) {
         case 0 -> var10000 = GuiUtils.createItem(Material.DIAMOND, "<gradient:#52b788:#d8f3dc><bold>Алмаз!</bold></gradient>", List.of("<#95d5b2>+" + this.plugin.getConfigManager().getTreasureDiamondMultiplier() + "x к множителю"));
         case 1 -> var10000 = GuiUtils.createItem(Material.IRON_INGOT, "<gray>Железо", List.of("<gray>+" + this.plugin.getConfigManager().getTreasureIronMultiplier() + "x к множителю"));
         case 2 -> var10000 = GuiUtils.createItem(Material.TNT, "<red><bold>\ud83d\udca5 ТНТ!</bold>", List.of("<red>Ставка сгорела!"));
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   private String cellChatName(CellContent c) {
      String var10000;
      switch (c.ordinal()) {
         case 0 -> var10000 = "<aqua>[Алмаз]</aqua>";
         case 1 -> var10000 = "<gray>[Железо]</gray>";
         case 2 -> var10000 = "<red>[ТНТ]</red>";
         default -> throw new MatchException((String)null, (Throwable)null);
      }

      return var10000;
   }

   private String fmt(double v) {
      return String.format("%.2f", v);
   }

   private void cleanup(Player player, Session session) {
      this.sessions.remove(player.getUniqueId());
      if (session.inventory != null) {
         this.plugin.unregisterCasinoInventory(session.inventory);
         if (!session.blind) {
            BukkitScheduler var10000 = Bukkit.getScheduler();
            JoyCasino var10001 = this.plugin;
            Objects.requireNonNull(player);
            var10000.runTask(var10001, (Runnable) player::closeInventory);
         }
      }

   }

   private void playSound(Player player, String soundKey) {
      try {
         Sound sound = Sound.valueOf(soundKey.toUpperCase().replace(".", "_"));
         player.playSound(player.getLocation(), sound, 1.0F, 1.0F);
      } catch (IllegalArgumentException var4) {
      }

   }

   private static enum CellContent {
      DIAMOND,
      IRON,
      TNT;

      // $FF: synthetic method
      private static CellContent[] $values() {
         return new CellContent[]{DIAMOND, IRON, TNT};
      }
   }

   private static class Session {
      final UUID playerUuid;
      final double bet;
      boolean blind = false;
      Inventory inventory;
      CellContent[] cells = new CellContent[9];
      boolean[] revealed = new boolean[9];
      double currentMultiplier = (double)0.0F;
      boolean finished = false;

      Session(UUID playerUuid, double bet) {
         this.playerUuid = playerUuid;
         this.bet = bet;
      }
   }
}
