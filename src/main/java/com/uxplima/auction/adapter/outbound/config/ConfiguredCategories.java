package com.uxplima.auction.adapter.outbound.config;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import com.uxplima.auction.adapter.outbound.item.ItemNames;
import com.uxplima.auction.domain.CategoryId;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public final class ConfiguredCategories {

    private final List<Category> ordered;
    private final Map<String, Category> byId;
    private final CategoryId fallback;

    private ConfiguredCategories(List<Category> ordered, CategoryId fallback) {
        this.ordered = List.copyOf(ordered);
        Map<String, Category> read = new LinkedHashMap<>();
        for (Category category : ordered) {
            read.put(category.id().value(), category);
        }
        this.byId = Map.copyOf(read);
        this.fallback = fallback;
    }

    public record Category(CategoryId id, String name, String icon, int order, List<Pattern> matches) {

        public Category {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(icon, "icon");
            matches = List.copyOf(Objects.requireNonNull(matches, "matches"));
        }

        boolean accepts(String material) {
            for (Pattern pattern : matches) {
                if (pattern.matcher(material).matches()) {
                    return true;
                }
            }
            return false;
        }
    }

    public static ConfiguredCategories read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        List<Category> read = new ArrayList<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                config.nodeAt("categories").childrenMap().entrySet()) {
            read.add(category(String.valueOf(entry.getKey()), entry.getValue()));
        }
        if (read.isEmpty()) {
            throw new IllegalArgumentException("categories.conf names no category");
        }
        read.sort(Comparator.comparingInt(Category::order)
                .thenComparing(category -> category.id().value()));

        CategoryId fallback =
                new CategoryId(config.getString("fallback", read.getLast().id().value()));
        boolean known = read.stream().anyMatch(category -> category.id().equals(fallback));
        if (!known) {
            throw new IllegalArgumentException("fallback names a category that does not exist: " + fallback);
        }
        return new ConfiguredCategories(read, fallback);
    }

    public CategoryId of(String material) {
        String looked = normalise(material);
        for (Category category : ordered) {
            if (category.accepts(looked)) {
                return category.id();
            }
        }
        return fallback;
    }

    public List<Category> ordered() {
        return ordered;
    }

    public String icon(CategoryId id) {
        Category category = byId.get(Objects.requireNonNull(id, "id").value());
        if (category == null) {
            throw new IllegalArgumentException("no such category: " + id);
        }
        return category.icon();
    }

    public CategoryId fallback() {
        return fallback;
    }

    private static Category category(String id, ConfigurationNode node) {
        CategoryId named = new CategoryId(id);
        String reads = Objects.requireNonNullElse(node.node("name").getString(ItemNames.readable(id)), id);
        String icon = normalise(
                Objects.requireNonNullElse(node.node("icon").getString("minecraft:paper"), "minecraft:paper"));
        int order = node.node("order").getInt(1000);
        List<Pattern> matches = new ArrayList<>();
        for (ConfigurationNode written : node.node("matches").childrenList()) {
            String value = written.getString("");
            if (value != null && !value.isBlank()) {
                matches.add(pattern(value));
            }
        }
        return new Category(named, reads, icon, order, matches);
    }

    private static Pattern pattern(String written) {
        StringBuilder built = new StringBuilder();
        for (String part : normalise(written).split("\\*", -1)) {
            if (built.length() > 0) {
                built.append(".*");
            }
            built.append(Pattern.quote(part));
        }
        return Pattern.compile(built.toString());
    }

    private static String normalise(String written) {
        String trimmed = written.trim().toLowerCase(Locale.ROOT);
        return trimmed.indexOf(':') < 0 ? "minecraft:" + trimmed : trimmed;
    }
}
