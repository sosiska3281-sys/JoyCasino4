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
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

public class ThimblerigGame {
   private static final int SIZE = 27;
   private static final int[] CAULDRON_SLOTS = new int[]{10, 11, 13, 15, 16};
   private final JoyCasino plugin;
   private final Random random = new Random();
   private final Map<UUID, Session> sessions = new HashMap();

   public ThimblerigGame(JoyCasino plugin) {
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
         session.diamondIndex = this.random.nextInt(CAULDRON_SLOTS.length);
         session.shufflesRemaining = this.plugin.getConfigManager().getThimblerigShuffleSteps();
         this.sessions.put(player.getUniqueId(), session);
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            Inventory inv = this.createInventory(session, true);
            session.inventory = inv;
            this.plugin.registerCasinoInventory(inv);
            player.openInventory(inv);
            this.playSound(player, this.plugin.getConfigManager().getThimblerigSoundReveal());
            MessageUtils.send(player, this.plugin.getConfigManager().getMsgThimbleRemember());
            int revealTicks = this.plugin.getConfigManager().getThimblerigRevealTicks();
            session.task = Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
               session.phase = ThimblerigGame.Phase.SHUFFLE;
               this.scheduleShuffle(player, session);
            }, (long)revealTicks);
         });
      }
   }

   private void scheduleShuffle(final Player player, final Session session) {
      if (session.shufflesRemaining <= 0) {
         session.phase = ThimblerigGame.Phase.CHOOSE;
         if (!session.blind) {
            this.renderInventory(session, false);
            MessageUtils.send(player, this.plugin.getConfigManager().getMsgThimbleChoose());
         }

      } else {
         int speed = this.plugin.getConfigManager().getThimblerigShuffleSpeed();
         session.task = (new BukkitRunnable() {
            public void run() {
               if (session.phase != ThimblerigGame.Phase.SHUFFLE) {
                  this.cancel();
               } else {
                  ThimblerigGame.this.doShuffleStep(session);
                  --session.shufflesRemaining;
                  if (!session.blind) {
                     ThimblerigGame.this.renderInventory(session, false);
                     ThimblerigGame.this.playSound(player, ThimblerigGame.this.plugin.getConfigManager().getThimblerigSoundShuffle());
                  }

                  this.cancel();
                  ThimblerigGame.this.scheduleShuffle(player, session);
               }
            }
         }).runTaskLater(this.plugin, (long)speed);
      }
   }

   private void doShuffleStep(Session session) {
      int idxA = this.random.nextInt(CAULDRON_SLOTS.length);

      int idxB;
      do {
         idxB = this.random.nextInt(CAULDRON_SLOTS.length);
      } while(idxB == idxA);

      if (session.diamondIndex == idxA) {
         session.diamondIndex = idxB;
      } else if (session.diamondIndex == idxB) {
         session.diamondIndex = idxA;
      }

   }

   public void handleClick(Player player, int slot) {
      Session session = (Session)this.sessions.get(player.getUniqueId());
      if (session != null && session.phase == ThimblerigGame.Phase.CHOOSE) {
         int clickedIdx = -1;

         for(int i = 0; i < CAULDRON_SLOTS.length; ++i) {
            if (CAULDRON_SLOTS[i] == slot) {
               clickedIdx = i;
               break;
            }
         }

         if (clickedIdx >= 0) {
            boolean won = clickedIdx == session.diamondIndex;
            if (!session.blind) {
               this.revealAll(session, won ? clickedIdx : -1);
            }

            ConfigManager cfg = this.plugin.getConfigManager();
            if (won) {
               double winAmount = session.bet * cfg.getThimblerigWinMultiplier();
               this.plugin.getEconomyManager().deposit(player, winAmount);
               this.plugin.getStatsManager().recordGame(player, "Напёрстки", session.bet, winAmount);
               MessageUtils.sendMsg(player, cfg.getMsgThimbleWinChat(), "{amount}", MessageUtils.formatMoney(winAmount), "{mult}", String.valueOf(cfg.getThimblerigWinMultiplier()));
               if (!session.blind) {
                  MessageUtils.sendTitleMsg(player, cfg.getMsgThimbleWinTitle(), cfg.getMsgThimbleWinSub(), 5, 50, 10, "{amount}", MessageUtils.formatMoney(winAmount));
                  this.playSound(player, cfg.getThimblerigSoundWin());
               }
            } else {
               this.plugin.getStatsManager().recordGame(player, "Напёрстки", session.bet, 0);
               MessageUtils.send(player, cfg.getMsgThimbleLoseChat());
               if (!session.blind) {
                  MessageUtils.sendTitleMsg(player, cfg.getMsgThimbleLoseTitle(), cfg.getMsgThimbleLoseSub(), 5, 50, 10);
                  this.playSound(player, cfg.getThimblerigSoundLose());
               }
            }

            if (!session.blind) {
               Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.cleanup(player, session), 40L);
            } else {
               this.cleanup(player, session);
            }

         }
      }
   }

   private Inventory createInventory(Session session, boolean revealDiamond) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse("<gradient:#1b4332:#52b788>✦ Наперстки ✦</gradient>"));
      this.fillBorders(inv);
      this.renderCauldrons(inv, session.diamondIndex, revealDiamond, -1);
      inv.setItem(13, GuiUtils.createItem(Material.CAULDRON, "<gradient:#52b788:#d8f3dc>Наперстки</gradient>", List.of("<#95d5b2>Следите за котлом с алмазом!")));
      return inv;
   }

   private void renderInventory(Session session, boolean revealDiamond) {
      if (session.inventory != null) {
         this.renderCauldrons(session.inventory, session.diamondIndex, revealDiamond, -1);
      }
   }

   private void revealAll(Session session, int correctIdx) {
      if (session.inventory != null) {
         this.renderCauldrons(session.inventory, session.diamondIndex, true, correctIdx);
      }
   }

   private void renderCauldrons(Inventory inv, int diamondIdx, boolean showDiamond, int chosenIdx) {
      for(int i = 0; i < CAULDRON_SLOTS.length; ++i) {
         boolean hasDiamond = i == diamondIdx;
         boolean isChosen = i == chosenIdx;
         ItemStack item;
         if (hasDiamond && showDiamond) {
            item = GuiUtils.createItem(Material.DIAMOND_BLOCK, "<gradient:#52b788:#d8f3dc><bold>✦ АЛМАЗ!</bold></gradient>", List.of("<#95d5b2>Алмаз был здесь!"));
         } else if (isChosen) {
            item = GuiUtils.createItem(Material.CAULDRON, "<red>✗ Ваш выбор", List.of("<gray>Алмаза нет..."));
         } else if (showDiamond && !hasDiamond) {
            item = GuiUtils.createItem(Material.CAULDRON, "<gray>Пусто", List.of("<dark_gray>Здесь ничего нет"));
         } else {
            item = GuiUtils.createItem(Material.CAULDRON, "<gradient:#52b788:#d8f3dc>Котёл #" + (i + 1) + "</gradient>", List.of("<#95d5b2>Нажмите, чтобы выбрать"));
         }

         inv.setItem(CAULDRON_SLOTS[i], item);
      }

   }

   private void fillBorders(Inventory inv) {
      GuiUtils.fillShimmerBorder(inv, 3);
      inv.setItem(9, GuiUtils.limePane());
      inv.setItem(12, GuiUtils.blackPane());
      inv.setItem(14, GuiUtils.blackPane());
      inv.setItem(17, GuiUtils.limePane());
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

   private static enum Phase {
      REVEAL,
      SHUFFLE,
      CHOOSE;

      // $FF: synthetic method
      private static Phase[] $values() {
         return new Phase[]{REVEAL, SHUFFLE, CHOOSE};
      }
   }

   private static class Session {
      final UUID playerUuid;
      final double bet;
      boolean blind = false;
      Inventory inventory;
      BukkitTask task;
      Phase phase;
      int diamondIndex;
      int shufflesRemaining;

      Session(UUID playerUuid, double bet) {
         this.phase = ThimblerigGame.Phase.REVEAL;
         this.playerUuid = playerUuid;
         this.bet = bet;
      }
   }
}
