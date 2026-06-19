package me.joycasino.games;

import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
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
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

public class CrashGame {
   private static final int SIZE = 27;
   private static final int SLOT_CASHOUT = 22;
   private static final DecimalFormat DF = new DecimalFormat("0.00");
   private final JoyCasino plugin;
   private final Random random = new Random();
   private final Map<UUID, Session> sessions = new HashMap();

   public CrashGame(JoyCasino plugin) {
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
      if (s != null) {
         s.blind = true;
      }

   }

   public void cancelAll() {
      this.sessions.values().forEach((s) -> {
         if (s.task != null) {
            s.task.cancel();
         }

      });
      this.sessions.clear();
   }

   public void start(Player player, double bet) {
      if (!this.plugin.getEconomyManager().withdraw(player, bet)) {
         MessageUtils.send(player, this.plugin.getConfigManager().getMsgWithdrawFailed());
      } else {
         Session session = new Session(player.getUniqueId(), bet);
         this.sessions.put(player.getUniqueId(), session);
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            Inventory inv = this.createInventory(session);
            session.inventory = inv;
            this.plugin.registerCasinoInventory(inv);
            player.openInventory(inv);
            this.startTicker(player, session);
         });
      }
   }

   private void startTicker(final Player player, final Session session) {
      int interval = this.plugin.getConfigManager().getCrashTickInterval();
      session.task = (new BukkitRunnable() {
         public void run() {
            if (!session.crashed && !session.cashedOut) {
               if (CrashGame.this.random.nextDouble() < CrashGame.this.plugin.getConfigManager().getCrashStepChance()) {
                  CrashGame.this.doCrash(player, session);
                  this.cancel();
               } else {
                  double step = CrashGame.this.plugin.getConfigManager().getCrashMultiplierStep();
                  session.multiplier = (double)Math.round((session.multiplier + step) * (double)100.0F) / (double)100.0F;
                  if (!session.blind) {
                     CrashGame.this.updateInventory(session);
                     CrashGame.this.playSound(player, CrashGame.this.plugin.getConfigManager().getCrashSoundTick());
                  }

               }
            } else {
               this.cancel();
            }
         }
      }).runTaskTimer(this.plugin, (long)interval, (long)interval);
   }

   public void handleClick(Player player, int slot) {
      Session session = (Session)this.sessions.get(player.getUniqueId());
      if (session != null && !session.crashed && !session.cashedOut) {
         if (slot == 22) {
            session.cashedOut = true;
            if (session.task != null) {
               session.task.cancel();
            }

            double winAmount = session.bet * session.multiplier;
            this.plugin.getEconomyManager().deposit(player, winAmount);
            this.plugin.getStatsManager().recordGame(player, "Краш", session.bet, winAmount);
            this.cleanup(player, session);
            ConfigManager cfg = this.plugin.getConfigManager();
            String mult = DF.format(session.multiplier);
            MessageUtils.sendMsg(player, cfg.getMsgCrashCashoutChat(), "{mult}", mult, "{amount}", MessageUtils.formatMoney(winAmount));
            MessageUtils.sendTitleMsg(player, cfg.getMsgCrashCashoutTitle(), cfg.getMsgCrashCashoutSub(), 5, 40, 10, "{mult}", mult, "{amount}", MessageUtils.formatMoney(winAmount));
            this.playSound(player, cfg.getCrashSoundCashout());
         }
      }
   }

   private void doCrash(Player player, Session session) {
      session.crashed = true;
      this.plugin.getStatsManager().recordGame(player, "Краш", session.bet, 0);
      this.cleanup(player, session);
      ConfigManager cfg = this.plugin.getConfigManager();
      String mult = DF.format(session.multiplier);
      MessageUtils.sendMsg(player, cfg.getMsgCrashCrashedChat(), "{mult}", mult);
      if (!session.blind) {
         MessageUtils.sendTitleMsg(player, cfg.getMsgCrashCrashedTitle(), cfg.getMsgCrashCrashedSub(), 5, 50, 10, "{mult}", mult);
      }

      this.playSound(player, cfg.getCrashSoundLose());
   }

   private Inventory createInventory(Session session) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse("<gradient:#1b4332:#52b788>✦ КРАШ — x" + DF.format(session.multiplier) + " ✦</gradient>"));
      GuiUtils.fillShimmerBorder(inv, 3);
      this.updateMultiplierItem(inv, session.multiplier, session.bet);
      inv.setItem(22, this.buildCashoutItem(session));

      for(int s : new int[]{10, 11, 12, 14, 15, 16}) {
         inv.setItem(s, GuiUtils.blackPane());
      }

      return inv;
   }

   private void updateInventory(Session session) {
      Player player = Bukkit.getPlayer(session.playerUuid);
      if (player != null && session.inventory != null) {
         this.updateMultiplierItem(session.inventory, session.multiplier, session.bet);
         session.inventory.setItem(22, this.buildCashoutItem(session));
      }
   }

   private void updateMultiplierItem(Inventory inv, double multiplier, double bet) {
      inv.setItem(13, GuiUtils.createItem(Material.NETHER_STAR, "<gradient:#52b788:#d8f3dc><bold>x" + DF.format(multiplier) + "</bold></gradient>", List.of("<#95d5b2>Ставка: <white>" + MessageUtils.formatMoney(bet), "<#95d5b2>Выигрыш сейчас: <white>" + MessageUtils.formatMoney(bet * multiplier), "", "<gray>Множитель растёт каждую секунду", "<gray>Нажмите ЗАБРАТЬ до краша!")));
   }

   private ItemStack buildCashoutItem(Session session) {
      Material var10000 = Material.EMERALD;
      String var10003 = "<#95d5b2>Множитель: <white>x" + DF.format(session.multiplier);
      double var10004 = session.bet * session.multiplier;
      return GuiUtils.createItem(var10000, "<gradient:#52b788:#d8f3dc><bold>\ud83d\udcb0 ЗАБРАТЬ СТАВКУ</bold></gradient>", List.of("<gray>Нажмите, чтобы зафиксировать выигрыш", var10003, "<#95d5b2>Потенциал: <white>" + MessageUtils.formatMoney(var10004)));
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

   private static class Session {
      final UUID playerUuid;
      final double bet;
      double multiplier = (double)1.0F;
      boolean crashed = false;
      boolean cashedOut = false;
      boolean blind = false;
      Inventory inventory;
      BukkitTask task;

      Session(UUID playerUuid, double bet) {
         this.playerUuid = playerUuid;
         this.bet = bet;
      }
   }
}
