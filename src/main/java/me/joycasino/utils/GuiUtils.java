package me.joycasino.utils;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class GuiUtils {
   private static final MiniMessage MM = MiniMessage.miniMessage();

   private GuiUtils() {
   }

   public static ItemStack createItem(Material material, String name, List<String> lore, int amount) {
      ItemStack item = new ItemStack(material, amount);
      ItemMeta meta = item.getItemMeta();
      if (meta == null) {
         return item;
      } else {
         if (name != null) {
            meta.displayName(MM.deserialize("<!italic>" + name));
         }

         if (lore != null && !lore.isEmpty()) {
            List<Component> loreComponents = new ArrayList();

            for(String line : lore) {
               loreComponents.add(MM.deserialize("<!italic>" + line));
            }

            meta.lore(loreComponents);
         }

         item.setItemMeta(meta);
         return item;
      }
   }

   public static ItemStack createItem(Material material, String name) {
      return createItem(material, name, (List)null, 1);
   }

   public static ItemStack createItem(Material material, String name, List<String> lore) {
      return createItem(material, name, lore, 1);
   }

   public static ItemStack pane(Material material) {
      return createItem(material, " ");
   }

   public static ItemStack darkGreenPane() {
      return pane(Material.GREEN_STAINED_GLASS_PANE);
   }

   public static ItemStack limePane() {
      return pane(Material.LIME_STAINED_GLASS_PANE);
   }

   public static ItemStack cyanPane() {
      return pane(Material.CYAN_STAINED_GLASS_PANE);
   }

   public static ItemStack blackPane() {
      return pane(Material.BLACK_STAINED_GLASS_PANE);
   }

   public static void fillShimmerRow(Inventory inv, int rowStart) {
      for(int i = 0; i < 9; ++i) {
         inv.setItem(rowStart + i, i % 2 == 0 ? limePane() : darkGreenPane());
      }

   }

   public static void fillShimmerBorder(Inventory inv, int rows) {
      int size = rows * 9;
      fillShimmerRow(inv, 0);
      fillShimmerRow(inv, size - 9);

      for(int row = 1; row < rows - 1; ++row) {
         inv.setItem(row * 9, row % 2 == 0 ? limePane() : darkGreenPane());
         inv.setItem(row * 9 + 8, row % 2 == 1 ? limePane() : darkGreenPane());
      }

   }

   public static ItemStack mintPane() {
      return limePane();
   }
}
