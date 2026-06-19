package me.joycasino.games;

import java.util.ArrayList;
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

public class WheelGame {
   private static final int SIZE = 27;
   private static final int REEL_START = 9;
   private static final int WIN_SLOT = 13;
   private static final int REEL_SIZE = 9;
   private static final String[] ITEM_KEYS = new String[]{"netherite", "diamond", "emerald", "gold", "iron", "coal", "copper"};
   private static final Map<String, Material> KEY_TO_MATERIAL;
   private static final Map<String, String> KEY_TO_COLOR;
   private final JoyCasino plugin;
   private final Random random = new Random();
   private final Map<UUID, Session> sessions = new HashMap();

   public WheelGame(JoyCasino plugin) {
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

   public void start(Player player, double bet) {
      if (!this.plugin.getEconomyManager().withdraw(player, bet)) {
         MessageUtils.send(player, this.plugin.getConfigManager().getMsgWithdrawFailed());
      } else {
         Session session = new Session(player.getUniqueId(), bet);
         session.winKey = this.pickWeightedItem();
         session.tape = this.buildTape(session.winKey, 50);
         session.stepsRemaining = this.plugin.getConfigManager().getWheelAnimationSteps();
         session.currentDelay = this.plugin.getConfigManager().getWheelAnimationStartSpeed();
         this.sessions.put(player.getUniqueId(), session);
         Bukkit.getScheduler().runTask(this.plugin, () -> {
            Inventory inv = this.createInventory(session);
            session.inventory = inv;
            this.plugin.registerCasinoInventory(inv);
            player.openInventory(inv);
            this.scheduleNextStep(player, session);
         });
      }
   }

   private void scheduleNextStep(final Player player, final Session session) {
      session.task = (new BukkitRunnable() {
         public void run() {
            if (session.stepsRemaining <= 0) {
               WheelGame.this.resolveGame(player, session);
               this.cancel();
            } else {
               ++session.tapeOffset;
               --session.stepsRemaining;
               int totalSteps = WheelGame.this.plugin.getConfigManager().getWheelAnimationSteps();
               int slowPhase = totalSteps / 2;
               if (session.stepsRemaining < slowPhase) {
                  int maxDelay = 8;
                  session.currentDelay = WheelGame.this.plugin.getConfigManager().getWheelAnimationStartSpeed() + (int)((double)(slowPhase - session.stepsRemaining) / (double)slowPhase * (double)(maxDelay - WheelGame.this.plugin.getConfigManager().getWheelAnimationStartSpeed()));
               }

               if (!session.blind) {
                  WheelGame.this.renderReel(session);
                  WheelGame.this.playSound(player, WheelGame.this.plugin.getConfigManager().getWheelSoundSpin());
               }

               WheelGame.this.scheduleNextStep(player, session);
               this.cancel();
            }
         }
      }).runTaskLater(this.plugin, (long)session.currentDelay);
   }

   private void resolveGame(Player player, Session session) {
      String resultKey = (String)session.tape.get(session.tapeOffset % session.tape.size());
      double multiplier = this.plugin.getConfigManager().getWheelItemMultiplier(resultKey);
      double winAmount = session.bet * multiplier;
      String colorTag = (String)KEY_TO_COLOR.getOrDefault(resultKey, "<white>");
      String itemName = colorTag + resultKey.substring(0, 1).toUpperCase() + resultKey.substring(1);
      ConfigManager cfg = this.plugin.getConfigManager();
      if (winAmount > (double)0.0F) {
         this.plugin.getEconomyManager().deposit(player, winAmount);
         this.plugin.getStatsManager().recordGame(player, "Колесо", session.bet, winAmount);
         MessageUtils.sendMsg(player, cfg.getMsgWheelWinChat(), "{item}", itemName, "{mult}", String.valueOf(multiplier), "{amount}", MessageUtils.formatMoney(winAmount));
         if (!session.blind) {
            MessageUtils.sendTitleMsg(player, cfg.getMsgWheelWinTitle(), cfg.getMsgWheelWinSub(), 5, 50, 10, "{item}", itemName, "{amount}", MessageUtils.formatMoney(winAmount));
            this.playSound(player, cfg.getWheelSoundWin());
         }
      } else {
         this.plugin.getStatsManager().recordGame(player, "Колесо", session.bet, 0);
         MessageUtils.sendMsg(player, cfg.getMsgWheelLoseChat(), "{item}", itemName);
         if (!session.blind) {
            MessageUtils.sendTitleMsg(player, cfg.getMsgWheelLoseTitle(), cfg.getMsgWheelLoseSub(), 5, 50, 10, "{item}", itemName);
            this.playSound(player, cfg.getWheelSoundLose());
         }
      }

      this.cleanup(player, session);
   }

   private Inventory createInventory(Session session) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse("<gradient:#1b4332:#52b788>✦ Колесо Фортуны ✦</gradient>"));
      GuiUtils.fillShimmerBorder(inv, 3);
      inv.setItem(12, GuiUtils.cyanPane());
      inv.setItem(14, GuiUtils.cyanPane());
      this.renderReel(session);
      return inv;
   }

   private void renderReel(Session session) {
      if (session.inventory != null) {
         int tapeSize = session.tape.size();

         for(int col = 0; col < 9; ++col) {
            int tapeIdx = (session.tapeOffset + col) % tapeSize;
            String key = (String)session.tape.get(tapeIdx);
            Material mat = (Material)KEY_TO_MATERIAL.getOrDefault(key, Material.BARRIER);
            String color = (String)KEY_TO_COLOR.getOrDefault(key, "<white>");
            double multi = this.plugin.getConfigManager().getWheelItemMultiplier(key);
            String multiStr = multi > (double)0.0F ? "x" + multi : "x0 (проигрыш)";
            String displayName = color + key.substring(0, 1).toUpperCase() + key.substring(1) + (color.contains("gradient") ? "</gradient>" : "");
            ItemStack item = GuiUtils.createItem(mat, displayName, List.of("<#95d5b2>Множитель: <white>" + multiStr));
            session.inventory.setItem(9 + col, item);
         }

      }
   }

   private List<String> buildTape(String winKey, int length) {
      List<String> tape = new ArrayList();

      for(int i = 0; i < length; ++i) {
         tape.add(this.pickWeightedItem());
      }

      int finalOffset = length - 9;
      tape.set(finalOffset + 4, winKey);
      return tape;
   }

   private String pickWeightedItem() {
      double totalWeight = (double)0.0F;

      for(String key : ITEM_KEYS) {
         totalWeight += this.plugin.getConfigManager().getWheelItemChance(key);
      }

      double roll = this.random.nextDouble() * totalWeight;
      double cumulative = (double)0.0F;

      for(String key : ITEM_KEYS) {
         cumulative += this.plugin.getConfigManager().getWheelItemChance(key);
         if (roll < cumulative) {
            return key;
         }
      }

      return ITEM_KEYS[ITEM_KEYS.length - 1];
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

   static {
      KEY_TO_MATERIAL = Map.of("netherite", Material.NETHERITE_INGOT, "diamond", Material.DIAMOND, "emerald", Material.EMERALD, "gold", Material.GOLD_INGOT, "iron", Material.IRON_INGOT, "coal", Material.COAL, "copper", Material.COPPER_INGOT);
      KEY_TO_COLOR = Map.of("netherite", "<dark_gray>", "diamond", "<aqua>", "emerald", "<gradient:#52b788:#d8f3dc>", "gold", "<gold>", "iron", "<gray>", "coal", "<dark_gray>", "copper", "<#C87533>");
   }

   private static class Session {
      final UUID playerUuid;
      final double bet;
      boolean blind = false;
      Inventory inventory;
      BukkitTask task;
      List<String> tape;
      int tapeOffset = 0;
      String winKey;
      int stepsRemaining;
      int currentDelay;

      Session(UUID playerUuid, double bet) {
         this.playerUuid = playerUuid;
         this.bet = bet;
      }
   }
}
