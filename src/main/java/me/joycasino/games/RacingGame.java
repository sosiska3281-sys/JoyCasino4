package me.joycasino.games;

import java.util.ArrayList;
import java.util.Arrays;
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
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

public class RacingGame {
   private static final String[] HORSE_KEYS = new String[]{"red", "blue", "green", "yellow", "purple", "orange"};
   private static final Color[] HORSE_COLORS;
   private static final Material[] TRAIL_PANES;
   private static final int TRACK_LENGTH = 9;
   private static final int RACE_SIZE = 54;
   private static final int SELECT_SIZE = 27;
   private final JoyCasino plugin;
   private final Random random = new Random();
   private final Map<UUID, Session> sessions = new HashMap();

   public RacingGame(JoyCasino plugin) {
      this.plugin = plugin;
   }

   public boolean hasActiveSession(Player player) {
      return this.sessions.containsKey(player.getUniqueId());
   }

   public boolean isSelectionInventory(Player player, Inventory inv) {
      Session s = (Session)this.sessions.get(player.getUniqueId());
      return s != null && s.isSelection && inv.equals(s.inventory);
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

   public void cancelSelection(Player player) {
      Session session = (Session)this.sessions.remove(player.getUniqueId());
      if (session != null && session.inventory != null) {
         this.plugin.unregisterCasinoInventory(session.inventory);
      }

   }

   public void openSelection(Player player, double bet) {
      Session session = new Session(player.getUniqueId(), bet);
      this.sessions.put(player.getUniqueId(), session);
      Inventory inv = this.createSelectionInventory(bet);
      session.inventory = inv;
      this.plugin.registerCasinoInventory(inv);
      player.openInventory(inv);
   }

   private Inventory createSelectionInventory(double bet) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 27, MessageUtils.parse("<gradient:#1b4332:#52b788>✦ Выберите лошадь ✦</gradient>"));
      GuiUtils.fillShimmerBorder(inv, 3);

      for(int h = 0; h < HORSE_KEYS.length; ++h) {
         String key = HORSE_KEYS[h];
         String name = this.plugin.getConfigManager().getRacingHorseName(key);
         double step = this.plugin.getConfigManager().getRacingHorseStepChance(key);
         ItemStack armor = this.createHorseArmor(h, name, List.of("<#95d5b2>Шанс хода: <white>" + (int)(step * (double)100.0F) + "%", "<#95d5b2>Ставка: <white>" + MessageUtils.formatMoney(bet), "", "<gradient:#A8E6CF:#d8f3dc>➜ Нажмите, чтобы поставить"));
         inv.setItem(9 + h, armor);
      }

      return inv;
   }

   public void handleSelectionClick(Player player, int slot) {
      Session session = (Session)this.sessions.get(player.getUniqueId());
      if (session != null && session.isSelection) {
         if (slot >= 9 && slot < 9 + HORSE_KEYS.length) {
            int horseIdx = slot - 9;
            session.chosenHorse = horseIdx;
            session.isSelection = false;
            if (!this.plugin.getEconomyManager().withdraw(player, session.bet)) {
               MessageUtils.send(player, this.plugin.getConfigManager().getMsgInsufficientFunds());
               this.cleanup(player, session);
            } else {
               String horseName = this.plugin.getConfigManager().getRacingHorseName(HORSE_KEYS[horseIdx]);
               MessageUtils.sendMsg(player, this.plugin.getConfigManager().getMsgRacingBetPlaced(), "{horse}", horseName, "{amount}", MessageUtils.formatMoney(session.bet));
               player.closeInventory();
               Bukkit.getScheduler().runTask(this.plugin, () -> this.startRace(player, session));
            }
         }
      }
   }

   private void startRace(final Player player, final Session session) {
      session.blind = false;
      Inventory inv = this.createRaceInventory(session);
      if (session.inventory != null) {
         this.plugin.unregisterCasinoInventory(session.inventory);
      }

      session.inventory = inv;
      this.plugin.registerCasinoInventory(inv);
      player.openInventory(inv);
      this.playSound(player, this.plugin.getConfigManager().getRacingSoundStart());
      MessageUtils.send(player, this.plugin.getConfigManager().getMsgRacingStarted());
      int tickInterval = this.plugin.getConfigManager().getRacingTickInterval();
      session.task = (new BukkitRunnable() {
         public void run() {
            if (RacingGame.this.tickRace(session)) {
               RacingGame.this.resolveRace(player, session);
               this.cancel();
            } else {
               if (!session.blind) {
                  RacingGame.this.renderTrack(session);
                  RacingGame.this.playSound(player, RacingGame.this.plugin.getConfigManager().getRacingSoundStart());
               }

            }
         }
      }).runTaskTimer(this.plugin, (long)tickInterval, (long)tickInterval);
   }

   private boolean tickRace(Session session) {
      for(int h = 0; h < HORSE_KEYS.length; ++h) {
         if (!session.finished[h] && this.random.nextDouble() < this.plugin.getConfigManager().getRacingHorseStepChance(HORSE_KEYS[h])) {
            int var10002 = session.positions[h]++;
            if (session.positions[h] >= 8) {
               session.positions[h] = 8;
               session.finished[h] = true;
               session.finishOrder[session.finishedCount++] = h;
            }
         }
      }

      return session.finishedCount == HORSE_KEYS.length;
   }

   private void resolveRace(Player player, Session session) {
      int chosenPlace = HORSE_KEYS.length;

      for(int place = 0; place < session.finishedCount; ++place) {
         if (session.finishOrder[place] == session.chosenHorse) {
            chosenPlace = place + 1;
            break;
         }
      }

      double multiplier = this.plugin.getConfigManager().getRacingPlaceMultiplier(chosenPlace);
      double winAmount = session.bet * multiplier;
      String horseName = this.plugin.getConfigManager().getRacingHorseName(HORSE_KEYS[session.chosenHorse]);
      ConfigManager cfg = this.plugin.getConfigManager();
      if (winAmount > (double)0.0F) {
         this.plugin.getEconomyManager().deposit(player, winAmount);
         this.plugin.getStatsManager().recordGame(player, "Скачки", session.bet, winAmount);
         MessageUtils.sendMsg(player, cfg.getMsgRacingWinChat(), "{horse}", horseName, "{place}", String.valueOf(chosenPlace), "{mult}", String.valueOf(multiplier), "{amount}", MessageUtils.formatMoney(winAmount));
         if (!session.blind) {
            MessageUtils.sendTitleMsg(player, cfg.getMsgRacingWinTitle(), cfg.getMsgRacingWinSub(), 5, 60, 10, "{horse}", horseName, "{place}", String.valueOf(chosenPlace), "{amount}", MessageUtils.formatMoney(winAmount));
            this.playSound(player, cfg.getRacingSoundFinish());
         }
      } else {
         this.plugin.getStatsManager().recordGame(player, "Скачки", session.bet, 0);
         MessageUtils.sendMsg(player, cfg.getMsgRacingLoseChat(), "{horse}", horseName, "{place}", String.valueOf(chosenPlace), "{mult}", String.valueOf(multiplier));
         if (!session.blind) {
            MessageUtils.sendTitleMsg(player, cfg.getMsgRacingLoseTitle(), cfg.getMsgRacingLoseSub(), 5, 60, 10, "{horse}", horseName, "{place}", String.valueOf(chosenPlace));
            this.playSound(player, cfg.getRacingSoundLose());
         }
      }

      if (!session.blind) {
         this.renderTrack(session);
         Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.cleanup(player, session), 80L);
      } else {
         this.cleanup(player, session);
      }

   }

   private Inventory createRaceInventory(Session session) {
      Inventory inv = Bukkit.createInventory((InventoryHolder)null, 54, MessageUtils.parse("<gradient:#1b4332:#52b788>✦ Конные Скачки ✦</gradient>"));

      for(int i = 0; i < 54; ++i) {
         inv.setItem(i, GuiUtils.blackPane());
      }

      this.renderTrack(session, inv);
      return inv;
   }

   private void renderTrack(Session session) {
      if (session.inventory != null) {
         this.renderTrack(session, session.inventory);
      }

   }

   private void renderTrack(Session session, Inventory inv) {
      for(int h = 0; h < HORSE_KEYS.length; ++h) {
         int horseCol = session.positions[h];

         for(int col = 0; col < 9; ++col) {
            int slotIdx = h * 9 + col;
            if (col < horseCol) {
               inv.setItem(slotIdx, GuiUtils.pane(TRAIL_PANES[h]));
            } else if (col == horseCol) {
               boolean isChosen = h == session.chosenHorse;
               String name = this.plugin.getConfigManager().getRacingHorseName(HORSE_KEYS[h]);
               List<String> lore = new ArrayList();
               lore.add("<#95d5b2>Позиция: " + (horseCol + 1) + "/9");
               if (isChosen) {
                  lore.add("<gradient:#52b788:#d8f3dc>← Ваша лошадь</gradient>");
               }

               inv.setItem(slotIdx, this.createHorseArmor(h, name, lore));
            } else {
               inv.setItem(slotIdx, GuiUtils.blackPane());
            }
         }
      }

   }

   private ItemStack createHorseArmor(int horseIdx, String name, List<String> lore) {
      ItemStack item = new ItemStack(Material.LEATHER_HORSE_ARMOR);
      LeatherArmorMeta meta = (LeatherArmorMeta)item.getItemMeta();
      if (meta == null) {
         return item;
      } else {
         meta.setColor(HORSE_COLORS[horseIdx]);
         meta.displayName(MessageUtils.getMM().deserialize("<!italic>" + name));
         if (lore != null && !lore.isEmpty()) {
            List<Component> loreCmps = new ArrayList();

            for(String line : lore) {
               loreCmps.add(MessageUtils.getMM().deserialize("<!italic>" + line));
            }

            meta.lore(loreCmps);
         }

         item.setItemMeta(meta);
         return item;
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
         player.playSound(player.getLocation(), sound, 0.8F, 1.0F);
      } catch (IllegalArgumentException var4) {
      }

   }

   static {
      HORSE_COLORS = new Color[]{Color.RED, Color.BLUE, Color.LIME, Color.YELLOW, Color.PURPLE, Color.ORANGE};
      TRAIL_PANES = new Material[]{Material.RED_STAINED_GLASS_PANE, Material.BLUE_STAINED_GLASS_PANE, Material.LIME_STAINED_GLASS_PANE, Material.YELLOW_STAINED_GLASS_PANE, Material.PURPLE_STAINED_GLASS_PANE, Material.ORANGE_STAINED_GLASS_PANE};
   }

   private static class Session {
      final UUID playerUuid;
      final double bet;
      int chosenHorse = -1;
      boolean blind = false;
      boolean isSelection = true;
      Inventory inventory;
      BukkitTask task;
      int[] positions;
      boolean[] finished;
      int[] finishOrder;
      int finishedCount = 0;

      Session(UUID playerUuid, double bet) {
         this.playerUuid = playerUuid;
         this.bet = bet;
         this.positions = new int[RacingGame.HORSE_KEYS.length];
         this.finished = new boolean[RacingGame.HORSE_KEYS.length];
         this.finishOrder = new int[RacingGame.HORSE_KEYS.length];
         Arrays.fill(this.positions, 0);
         Arrays.fill(this.finished, false);
      }
   }
}
