package me.joycasino.utils;

import java.util.logging.Logger;
import me.joycasino.JoyCasino;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyManager {
   private final JoyCasino plugin;
   private final Logger log;
   private Economy economy;
   private boolean usingMock = false;

   public EconomyManager(JoyCasino plugin) {
      this.plugin = plugin;
      this.log = plugin.getLogger();
   }

   public boolean setup() {
      try {
         if (this.plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            this.activateMock("Vault не найден");
            return false;
         } else {
            RegisteredServiceProvider<Economy> rsp = this.plugin.getServer().getServicesManager().getRegistration(Economy.class);
            if (rsp != null && rsp.getProvider() != null) {
               this.economy = (Economy)rsp.getProvider();
               this.log.info("Vault Economy подключён: " + this.economy.getName());
               return true;
            } else {
               this.activateMock("Economy-провайдер не зарегистрирован (нет плагина экономики?)");
               return false;
            }
         }
      } catch (Exception e) {
         this.activateMock("Ошибка при подключении к Vault: " + e.getMessage());
         return false;
      }
   }

   public boolean isUsingMock() {
      return this.usingMock;
   }

   public double getBalance(Player player) {
      if (this.usingMock) {
         this.warnOp("getBalance", Double.MAX_VALUE);
         return Double.MAX_VALUE;
      } else {
         return this.economy.getBalance(player);
      }
   }

   public boolean has(Player player, double amount) {
      if (this.usingMock) {
         this.warnOp("has", amount);
         return true;
      } else {
         return this.economy.has(player, amount);
      }
   }

   public boolean withdraw(Player player, double amount) {
      if (this.usingMock) {
         this.warnOp("withdraw", amount);
         return true;
      } else {
         return this.economy.withdrawPlayer(player, amount).transactionSuccess();
      }
   }

   public boolean deposit(Player player, double amount) {
      if (this.usingMock) {
         this.warnOp("deposit", amount);
         return true;
      } else {
         return this.economy.depositPlayer(player, amount).transactionSuccess();
      }
   }

   public String format(double amount) {
      if (this.usingMock) {
         return amount == Double.MAX_VALUE ? "∞" : String.format("$%.2f", amount);
      } else {
         return this.economy.format(amount);
      }
   }

   private void activateMock(String reason) {
      this.usingMock = true;
      this.log.warning("════════════════════════════════════════════════════════");
      this.log.warning("[JoyCasino] Vault Economy недоступна: " + reason);
      this.log.warning("[JoyCasino] Используется MOCK-экономика (бесконечный баланс).");
      this.log.warning("[JoyCasino] Все игры работают штатно. Для реальных балансов");
      this.log.warning("[JoyCasino] установите Vault + плагин экономики (EssentialsX и т.п.).");
      this.log.warning("════════════════════════════════════════════════════════");
   }

   private void warnOp(String op, double amount) {
      this.log.warning("[ЭКОНОМИКА] Попытка операции '" + op + "' с балансом без Vault! Сумма: " + String.format("%.2f", amount));
   }
}
