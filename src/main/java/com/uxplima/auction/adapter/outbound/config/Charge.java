package com.uxplima.auction.adapter.outbound.config;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.application.port.Permissions;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.config.HoconConfig;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurationNode;

public record Charge(
        Kind kind,
        BigDecimal value,
        @Nullable BigDecimal minimum,
        @Nullable BigDecimal cap,
        Map<String, BigDecimal> groups) {

    public enum Kind {
        FLAT,
        PERCENT
    }

    public Charge {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(value, "value");
        groups = Map.copyOf(Objects.requireNonNull(groups, "groups"));
        if (value.signum() < 0) {
            throw new IllegalArgumentException("a charge cannot be less than nothing: " + value);
        }
    }

    public static Charge free() {
        return new Charge(Kind.FLAT, BigDecimal.ZERO, null, null, Map.of());
    }

    public static Charge read(HoconConfig config, String path) {
        Objects.requireNonNull(config, "config");
        Objects.requireNonNull(path, "path");
        ConfigurationNode section = config.nodeAt((Object[]) path.split("\\.", -1));
        Kind kind = kind(text(section.node("type"), "flat"), path);
        BigDecimal value = amount(section.node("value"), "0", path);
        BigDecimal minimum = optional(section.node("minimum"), path);
        BigDecimal cap = optional(section.node("cap"), path);
        Map<String, BigDecimal> groups = new LinkedHashMap<>();
        for (Map.Entry<Object, ? extends ConfigurationNode> group :
                section.node("groups").childrenMap().entrySet()) {
            String node = String.valueOf(group.getKey());
            groups.put(node, amount(group.getValue().node("value"), "0", path + ".groups." + node));
        }
        return new Charge(kind, value, minimum, cap, groups);
    }

    public Money of(UUID player, Money price, Permissions permissions) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(permissions, "permissions");
        BigDecimal rate = rateFor(player, permissions);
        if (rate.signum() == 0) {
            return Money.zero(price.currency());
        }
        Money charged = kind == Kind.FLAT ? new Money(price.currency(), rate) : price.percent(rate);
        if (minimum != null && charged.amount().compareTo(minimum) < 0) {
            charged = new Money(price.currency(), minimum);
        }
        if (cap != null && charged.amount().compareTo(cap) > 0) {
            charged = new Money(price.currency(), cap);
        }
        return charged;
    }

    private BigDecimal rateFor(UUID player, Permissions permissions) {
        BigDecimal lowest = value;
        for (Map.Entry<String, BigDecimal> group : groups.entrySet()) {
            if (permissions.has(player, group.getKey()) && group.getValue().compareTo(lowest) < 0) {
                lowest = group.getValue();
            }
        }
        return lowest;
    }

    private static @Nullable BigDecimal optional(ConfigurationNode node, String path) {
        return node.virtual() ? null : amount(node, "0", path);
    }

    private static String text(ConfigurationNode node, String fallback) {
        return Objects.requireNonNullElse(node.getString(fallback), fallback);
    }

    private static BigDecimal amount(ConfigurationNode node, String fallback, String path) {
        String written = text(node, fallback);
        try {
            return new BigDecimal(written.trim());
        } catch (NumberFormatException wrong) {
            throw new IllegalArgumentException(path + " is not an amount: " + written, wrong);
        }
    }

    private static Kind kind(String written, String path) {
        try {
            return Kind.valueOf(written.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException wrong) {
            throw new IllegalArgumentException(path + ".type must be flat or percent, not: " + written, wrong);
        }
    }
}
