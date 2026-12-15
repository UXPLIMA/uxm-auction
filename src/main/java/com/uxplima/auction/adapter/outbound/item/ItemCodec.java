package com.uxplima.auction.adapter.outbound.item;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.function.Supplier;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import com.uxplima.auction.adapter.outbound.config.ConfiguredCategories;
import com.uxplima.auction.domain.ItemIdentity;
import com.uxplima.auction.domain.ListedItem;
import org.jspecify.annotations.Nullable;

public final class ItemCodec {

    private static final int NAME_LIMIT = 255;

    private static final int LORE_LIMIT = 1024;

    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final Supplier<ConfiguredCategories> categories;

    public ItemCodec(Supplier<ConfiguredCategories> categories) {
        this.categories = Objects.requireNonNull(categories, "categories");
    }

    public byte[] encode(ItemStack stack) {
        return Objects.requireNonNull(stack, "stack").serializeAsBytes();
    }

    public ItemStack decode(byte[] data) {
        return ItemStack.deserializeBytes(Objects.requireNonNull(data, "data"));
    }

    public ListedItem describe(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        @Nullable ItemMeta meta = stack.hasItemMeta() ? stack.getItemMeta() : null;
        String material = material(stack);
        return new ListedItem(
                identity(stack),
                plainName(meta, material),
                plainLore(meta),
                categories.get().of(material));
    }

    public ItemIdentity identity(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        String material = material(stack);
        ItemStack one = stack.clone();
        one.setAmount(1);
        return new ItemIdentity(
                material,
                Fingerprints.of(material + '|' + enchantments(stack)),
                Fingerprints.of(one.serializeAsBytes()));
    }

    private static String material(ItemStack stack) {
        return stack.getType().key().asString();
    }

    private static String enchantments(ItemStack stack) {
        Map<String, Integer> sorted = new TreeMap<>();
        for (Map.Entry<Enchantment, Integer> held : stack.getEnchantments().entrySet()) {
            sorted.put(held.getKey().key().asString(), held.getValue());
        }
        if (stack.getItemMeta() instanceof EnchantmentStorageMeta book) {
            for (Map.Entry<Enchantment, Integer> stored :
                    book.getStoredEnchants().entrySet()) {
                sorted.put(stored.getKey().key().asString(), stored.getValue());
            }
        }
        StringJoiner written = new StringJoiner(",");
        for (Map.Entry<String, Integer> one : sorted.entrySet()) {
            written.add(one.getKey() + '=' + one.getValue());
        }
        return written.toString();
    }

    private static String plainName(@Nullable ItemMeta meta, String material) {
        if (meta != null && meta.hasDisplayName()) {
            @Nullable Component given = meta.displayName();
            if (given != null) {
                String plain = PLAIN.serialize(given).trim();
                if (!plain.isEmpty()) {
                    return clip(plain, NAME_LIMIT);
                }
            }
        }
        return clip(ItemNames.readable(material), NAME_LIMIT);
    }

    private static String plainLore(@Nullable ItemMeta meta) {
        if (meta == null || !meta.hasLore()) {
            return "";
        }
        @Nullable List<Component> lines = meta.lore();
        if (lines == null) {
            return "";
        }
        StringJoiner written = new StringJoiner("\n");
        for (Component line : lines) {
            written.add(PLAIN.serialize(line));
        }
        return clip(written.toString(), LORE_LIMIT);
    }

    private static String clip(String value, int limit) {
        return value.length() <= limit ? value : value.substring(0, limit);
    }
}
