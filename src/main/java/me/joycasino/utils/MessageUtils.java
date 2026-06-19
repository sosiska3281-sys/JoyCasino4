package me.joycasino.utils;

import java.time.Duration;
import me.joycasino.JoyCasino;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.entity.Player;

public class MessageUtils {
   private static final MiniMessage MM = MiniMessage.miniMessage();

   private MessageUtils() {
   }

   public static Component parse(String miniMsg) {
      return MM.deserialize(miniMsg);
   }

   public static Component prefixed(String miniMsg) {
      String prefix = JoyCasino.getInstance().getConfigManager().getPrefix();
      return MM.deserialize(prefix + miniMsg);
   }

   public static void send(Player player, String miniMsg) {
      player.sendMessage(prefixed(miniMsg));
   }

   public static void sendRaw(Player player, String miniMsg) {
      player.sendMessage(parse(miniMsg));
   }

   public static void sendTitle(Player player, String titleMsg, String subtitleMsg, int fadeInTicks, int stayTicks, int fadeOutTicks) {
      player.showTitle(Title.title(parse(titleMsg), parse(subtitleMsg), Times.times(Duration.ofMillis((long)fadeInTicks * 50L), Duration.ofMillis((long)stayTicks * 50L), Duration.ofMillis((long)fadeOutTicks * 50L))));
   }

   public static void sendMsg(Player player, String template, String... replacements) {
      String result = applyReplacements(template, replacements);
      player.sendMessage(prefixed(result));
   }

   public static void sendMsgRaw(Player player, String template, String... replacements) {
      String result = applyReplacements(template, replacements);
      player.sendMessage(parse(result));
   }

   public static void sendTitleMsg(Player player, String titleTemplate, String subTemplate, int fadeIn, int stay, int fadeOut, String... replacements) {
      String title = applyReplacements(titleTemplate, replacements);
      String sub = applyReplacements(subTemplate, replacements);
      sendTitle(player, title, sub, fadeIn, stay, fadeOut);
   }

   public static String applyReplacements(String template, String... replacements) {
      String result = template;

      for(int i = 0; i + 1 < replacements.length; i += 2) {
         result = result.replace(replacements[i], replacements[i + 1]);
      }

      return result;
   }

   public static String formatMoney(double amount) {
      return JoyCasino.getInstance().getEconomyManager().format(amount);
   }

   public static String formatMultiplier(double multiplier) {
      Object[] var10001 = new Object[]{multiplier};
      return String.format("%.2f", var10001) + "x";
   }

   public static MiniMessage getMM() {
      return MM;
   }
}
