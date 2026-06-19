package me.joycasino.games;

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
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

public class CoinflipGame {
   private static final int SIZE = 27;
   private static final int SLOT_HEADS = 11;
   private static final int SLOT_COIN = 13;
   private static final int SLOT_TAILS = 15;
   private final JoyCasino plugin;
   private final Random random = new Random();
   private final Map<UUID, Session> sessions = new HashMap();

   public CoinflipGame(JoyCasino plugin) {
      this.plugin = plugin;
   }

   public boolean hasActiveSession(Player player) {
      return this.sessions.containsKey(player.getUniqueId());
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

   public void start(Player player, double bet, boolean chosenHeads) {
      if (!this.plugin.getEconomyManager().withdraw(player, bet)) {
         MessageUtils.send(player, this.plugin.getConfigManager().getMsgWithdrawFailed());
      } else {
         ConfigManager cfg = this.plugin.getConfigManager();
         boolean playerWins = this.random.nextDouble() * (double)100.0F < cfg.getCoinflipWinChance();
         Session session = new Session(player.getUniqueId(), bet, playerWins, chosenHeads);
         session.stepsLeft = cfg.getCoinflipAnimationSteps();
         this.sessions.put(player.getUniqueId(), session);
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            Inventory inv = this.createInventory(session);
            session.inventory = inv;
            this.plugin.registerCasinoInventory(inv);
            player.openInventory(inv);
            this.startAnimation(player, session);
         });
      }
   }

   private void startAnimation(final Player player, final Session session) {
      int speed = this.plugin.getConfigManager().getCoinflipAnimationSpeed();
      session.task = (new BukkitRunnable() {
         public void run() {
            if (session.stepsLeft <= 0) {
               CoinflipGame.this.showResult(player, session);
               this.cancel();
            } else {
               session.showingHeads = !session.showingHeads;
               --session.stepsLeft;
               if (!session.blind) {
                  CoinflipGame.this.updateCoinSlot(session);
                  CoinflipGame.this.playSound(player, CoinflipGame.this.plugin.getConfigManager().getCoinflipSoundSpin());
               }

            }
         }
      }).runTaskTimer(this.plugin, (long)speed, (long)speed);
   }

   private void showResult(Player player, Session session) {
      ConfigManager cfg = this.plugin.getConfigManager();
      boolean finalHeads = session.playerWins == session.chosenHeads ? session.chosenHeads : !session.chosenHeads;
      String sideName = finalHeads ? cfg.getCoinflipHeadsName() : cfg.getCoinflipTailsName();
      if (!session.blind) {
         session.showingHeads = finalHeads;
         this.updateCoinSlot(session);
      }

      if (session.playerWins) {
         double winAmount = session.bet * cfg.getCoinflipWinMultiplier();
         this.plugin.getEconomyManager().deposit(player, winAmount);
         this.plugin.getStatsManager().recordGame(player, "Монетка", session.bet, winAmount);
         MessageUtils.sendMsg(player, cfg.getMsgCoinflipWinChat(), "{side}", sideName, "{amount}", MessageUtils.formatMoney(winAmount));
         if (!session.blind) {
            MessageUtils.sendTitleMsg(player, cfg.getMsgCoinflipWinTitle(), cfg.getMsgCoinflipWinSub(), 5, 60, 10, "{side}", sideName, "{amount}", MessageUtils.formatMoney(winAmount));
            this.playSound(player, cfg.getCoinflipSoundWin());
         }
      } else {
         this.plugin.getStatsManager().recordGame(player, "Монетка", session.bet, 0);
         MessageUtils.sendMsg(player, cfg.getMsgCoinflipLoseChat(), "{side}", sideName);
         if (!session.blind) {
            MessageUtils.sendTitleMsg(player, cfg.getMsgCoinflipLoseTitle(), cfg.getMsgCoinflipLoseSub(), 5, 60, 10, "{side}", sideName);
            this.playSound(player, cfg.getCoinflipSoundLose());
         }
      }

      Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.cleanup(player, session), 50L);
   }

   private Inventory createInventory(Session session) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse("<gradient:#ffe259:#ffa751>✦ Монетка ✦</gradient>"));
      GuiUtils.fillShimmerRow(inv, 0);
      GuiUtils.fillShimmerRow(inv, 18);
      inv.setItem(9, GuiUtils.limePane());
      inv.setItem(17, GuiUtils.limePane());
      inv.setItem(10, GuiUtils.blackPane());
      inv.setItem(12, GuiUtils.blackPane());
      inv.setItem(14, GuiUtils.blackPane());
      inv.setItem(16, GuiUtils.blackPane());
      ConfigManager cfg = this.plugin.getConfigManager();
      inv.setItem(11, GuiUtils.createItem(Material.SUNFLOWER, cfg.getCoinflipHeadsName(), List.of("<gray>Сторона монеты")));
      inv.setItem(15, GuiUtils.createItem(Material.IRON_INGOT, cfg.getCoinflipTailsName(), List.of("<gray>Сторона монеты")));
      this.updateCoinSlot(session, inv);
      return inv;
   }

   private void updateCoinSlot(Session session) {
      if (session.inventory != null) {
         this.updateCoinSlot(session, session.inventory);
      }

   }

   private void updateCoinSlot(Session session, Inventory inv) {
      ConfigManager cfg = this.plugin.getConfigManager();
      if (session.showingHeads) {
         inv.setItem(13, GuiUtils.createItem(Material.SUNFLOWER, "<gradient:#ffe259:#ffa751><bold>⬤ МОНЕТА ⬤</bold></gradient>", List.of(cfg.getCoinflipHeadsName(), "", "<gray>Монета в воздухе...")));
      } else {
         inv.setItem(13, GuiUtils.createItem(Material.IRON_INGOT, "<gradient:#ffe259:#ffa751><bold>⬤ МОНЕТА ⬤</bold></gradient>", List.of(cfg.getCoinflipTailsName(), "", "<gray>Монета в воздухе...")));
      }

   }

   private void cleanup(Player player, Session session) {
      this.sessions.remove(player.getUniqueId());
      if (session.task != null) {
         session.task.cancel();
      }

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
      final boolean playerWins;
      final boolean chosenHeads;
      boolean blind = false;
      Inventory inventory;
      BukkitTask task;
      int stepsLeft;
      boolean showingHeads;

      Session(UUID playerUuid, double bet, boolean playerWins, boolean chosenHeads) {
         this.playerUuid = playerUuid;
         this.bet = bet;
         this.playerWins = playerWins;
         this.chosenHeads = chosenHeads;
         this.showingHeads = chosenHeads;
      }
   }
}
