package com.uxplima.auction.adapter.outbound.config;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import net.kyori.adventure.audience.Audience;

import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.condition.currency.MoneyText;
import com.uxplima.uxmlib.text.message.CatalogLine;
import com.uxplima.uxmlib.text.message.Messages;

public final class MoneyWords {

    private static final String KEY_PREFIX = "currency.";

    private final MoneyText text;
    private final Messages messages;
    private final Supplier<Locale> serverLanguage;

    public MoneyWords(MoneyText text, Messages messages, Supplier<Locale> serverLanguage) {
        this.text = Objects.requireNonNull(text, "text");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.serverLanguage = Objects.requireNonNull(serverLanguage, "serverLanguage");
    }

    public String of(Money money) {
        return text.of(money, shape -> isMoneyLine(shape) ? shape + " amount=\"{amount}\"" : shape);
    }

    public String of(Money money, Audience reader) {
        return expand(messages, reader, of(money));
    }

    public String ofServer(Money money) {
        return expandIn(messages, serverLanguage.get(), of(money));
    }

    public static String expand(Messages messages, Audience reader, String value) {
        return expandIn(messages, messages.localeOf(reader), value);
    }

    private static String expandIn(Messages messages, Locale locale, String value) {
        if (!value.contains("@" + KEY_PREFIX)) {
            return value;
        }
        String[] parts = value.split(", ", -1);
        for (int at = 0; at < parts.length; at++) {
            if (isMoneyLine(parts[at])) {
                parts[at] = messages.expandLine(locale, parts[at]);
            }
        }
        return String.join(", ", parts);
    }

    private static boolean isMoneyLine(String value) {
        return CatalogLine.parse(value)
                .filter(line -> line.key().startsWith(KEY_PREFIX))
                .isPresent();
    }
}
