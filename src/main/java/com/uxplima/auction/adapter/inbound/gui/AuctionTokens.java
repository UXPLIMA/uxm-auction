package com.uxplima.auction.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class AuctionTokens {

    public static final List<String> NAMES = List.of(
            "amount",
            "bid",
            "category",
            "currency",
            "each",
            "earned",
            "found",
            "held",
            "holding",
            "id",
            "item",
            "kind",
            "leader",
            "leading",
            "left",
            "match",
            "name",
            "next",
            "page",
            "pages",
            "price",
            "reason",
            "restore",
            "restored",
            "sales",
            "scope",
            "seller",
            "sort",
            "text",
            "time",
            "total",
            "units",
            "who");

    private AuctionTokens() {}

    @FunctionalInterface
    public interface Window {

        Map<String, String> values();
    }

    public static void register(MenuBindings bindings, Messages messages) {
        Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(messages, "messages");
        for (String name : NAMES) {
            bindings.placeholder(name, ctx -> {
                String said = worded(ctx, name, answer(ctx, name), messages);
                return said == null ? "" : said;
            });
        }
        bindings.placeholder(
                "glint",
                ctx -> String.valueOf(iconOf(ctx).map(AuctionTokens::glints).orElse(false)));
        bindings.placeholder(
                "stack",
                ctx -> String.valueOf(iconOf(ctx).map(ItemStack::getAmount).orElse(1)));
        bindings.placeholder(
                "enchants",
                ctx -> iconOf(ctx)
                        .map(item -> enchantments(item, messages, ctx))
                        .orElse(""));
    }

    private static final int FACT_WIDTH = 30;

    private static String enchantments(ItemStack item, Messages messages, MenuContext ctx) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return "";
        }
        java.util.Map<org.bukkit.enchantments.Enchantment, Integer> held =
                meta instanceof EnchantmentStorageMeta stored ? stored.getStoredEnchants() : meta.getEnchants();
        java.util.Locale locale = messages.localeOf(ctx.viewer());
        java.util.List<String> named = new java.util.ArrayList<>();
        int width = 0;
        int left = held.size();
        for (java.util.Map.Entry<org.bukkit.enchantments.Enchantment, Integer> entry : held.entrySet()) {
            org.bukkit.enchantments.Enchantment enchantment = entry.getKey();
            int level = entry.getValue();
            int cost = enchantment.getKey().getKey().length() + (enchantment.getMaxLevel() == 1 ? 0 : 4) + 2;
            if (!named.isEmpty() && width + cost > FACT_WIDTH) {
                break;
            }
            String vanilla = "enchantment." + enchantment.getKey().getNamespace() + "."
                    + enchantment.getKey().getKey();
            String ours = com.uxplima.uxmlib.item.VanillaNames.mini(enchantment, messages.catalog(), locale);
            String name = ours.equals(vanilla) || ours.isBlank() ? "<lang:'" + vanilla + "'>" : ours;
            named.add(enchantment.getMaxLevel() == 1 ? name : name + " " + roman(level));
            width += cost;
            left--;
        }
        String shown = String.join(", ", named);
        return left > 0 ? shown + " +" + left : shown;
    }

    private static String roman(int level) {
        String[] numerals = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return level >= 1 && level <= numerals.length ? numerals[level - 1] : String.valueOf(level);
    }

    private static Optional<ItemStack> iconOf(MenuContext ctx) {
        Object entry = ctx.entry().orElse(null);
        return entry instanceof AuctionIcons.HasIcon carrying ? Optional.ofNullable(carrying.icon()) : Optional.empty();
    }

    private static boolean glints(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        if (meta.hasEnchantmentGlintOverride()) {
            return Boolean.TRUE.equals(meta.getEnchantmentGlintOverride());
        }
        return meta.hasEnchants() || (meta instanceof EnchantmentStorageMeta stored && stored.hasStoredEnchants());
    }

    private static @Nullable String worded(MenuContext ctx, String name, @Nullable String token, Messages messages) {
        if (token == null) {
            return null;
        }
        if (!EnumWords.WORDED.contains(name)) {
            return MoneyWords.expand(messages, ctx.viewer(), token);
        }
        return EnumWords.forToken(name, token)
                .map(key -> PlainTextComponentSerializer.plainText().serialize(messages.render(ctx.viewer(), key)))
                .orElse(token);
    }

    private static @Nullable String answer(MenuContext ctx, String name) {
        String fromRow = fromRow(ctx, name);
        return fromRow != null ? fromRow : fromWindow(ctx, name);
    }

    private static @Nullable String fromRow(MenuContext ctx, String name) {
        Object entry = ctx.entry().orElse(null);
        return entry instanceof AuctionRow row ? row.values().get(name) : null;
    }

    private static @Nullable String fromWindow(MenuContext ctx, String name) {
        Object subject = ctx.subjectRaw().orElse(null);
        return subject instanceof Window window ? window.values().get(name) : null;
    }
}
