package com.uxplima.auction.adapter.outbound.config;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.auction.adapter.outbound.notice.DiscordNotices;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.config.HoconConfig;
import org.spongepowered.configurate.ConfigurationNode;

public record ConfiguredNotices(
        boolean enabled, Duration timeout, DiscordNotices.Lines lines, DiscordNotices.Floors floors) {

    public ConfiguredNotices {
        Objects.requireNonNull(timeout, "timeout");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(floors, "floors");
    }

    public boolean isOn() {
        return enabled && !lines.url().isBlank();
    }

    public static ConfiguredNotices read(HoconConfig config) {
        Objects.requireNonNull(config, "config");
        DiscordNotices.Lines lines = new DiscordNotices.Lines(
                config.getString("webhook.url", "").trim(),
                config.getString("webhook.listing", "A new listing: {amount} x {item} at {price} by {seller}"),
                config.getString("webhook.sale", "Sold: {amount} x {item} for {total} to {buyer}"),
                config.getString("webhook.admin", "{who} used {move} {about}"));
        return new ConfiguredNotices(
                config.getBoolean("webhook.enabled", false),
                Durations.parse(config.getString("webhook.timeout", "5s")),
                lines,
                new DiscordNotices.Floors(money(config, "webhook.least.listing"), money(config, "webhook.least.sale")));
    }

    private static Map<String, Money> money(HoconConfig config, String path) {
        Map<String, Money> read = new LinkedHashMap<>();
        ConfigurationNode section = config.nodeAt((Object[]) path.split("\\.", -1));
        for (Map.Entry<Object, ? extends ConfigurationNode> entry :
                section.childrenMap().entrySet()) {
            String currency = String.valueOf(entry.getKey());
            String amount = Objects.requireNonNullElse(entry.getValue().getString("0"), "0");
            try {
                read.put(currency, new Money(new CurrencyId(currency), new BigDecimal(amount.trim())));
            } catch (NumberFormatException wrong) {
                throw new IllegalArgumentException(path + "." + currency + " is not an amount: " + amount, wrong);
            }
        }
        return read;
    }
}
