package com.uxplima.auction.adapter.outbound.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import net.kyori.adventure.audience.Audience;

import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.condition.currency.MoneyText;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MoneyWordsTest {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final CurrencyId COINS = new CurrencyId("coins");

    @TempDir
    Path folder;

    private MoneyWords words(String display, Locale reader) throws IOException {
        Path file = folder.resolve("currencies.conf");
        Files.writeString(file, "currencies { coins { type = \"vault\", display { " + display + " } } }\n");
        MessageCatalog catalog = new MessageCatalog(
                Map.of(
                        Locale.ENGLISH,
                        Map.of("currency.coins", "{amount} coins", "currency.coin", "{amount} coin"),
                        TURKISH,
                        Map.of("currency.coins", "{amount} jeton", "currency.coin", "{amount} jeton")),
                Locale.ENGLISH);
        LocaleSource locales = LocaleSource.ofDefault(reader);
        return new MoneyWords(MoneyText.read(HoconConfig.load(file)), new Messages(catalog, locales), () -> TURKISH);
    }

    @Test
    void aCurrencyLineReadsInTheReadersLanguage() throws IOException {
        MoneyWords money = words("format = \"@currency.coins\", format-one = \"@currency.coin\"", TURKISH);

        assertThat(money.of(Money.of(COINS, "1250"), Audience.empty())).isEqualTo("1,250 jeton");
        assertThat(money.ofServer(Money.of(COINS, "1"))).isEqualTo("1 jeton");
    }

    @Test
    void aTileValueWaitsForItsReaderAndSeveralAmountsReadTogether() throws IOException {
        MoneyWords money = words("format = \"@currency.coins\", format-one = \"@currency.coin\"", Locale.ENGLISH);
        String later = money.of(Money.of(COINS, "5")) + ", " + money.of(Money.of(COINS, "1"));

        assertThat(later).startsWith("@currency.coins");
        assertThat(MoneyWords.expand(
                        new Messages(
                                new MessageCatalog(
                                        Map.of(
                                                Locale.ENGLISH,
                                                Map.of(
                                                        "currency.coins",
                                                        "{amount} coins",
                                                        "currency.coin",
                                                        "{amount} coin")),
                                        Locale.ENGLISH),
                                LocaleSource.ofDefault(Locale.ENGLISH)),
                        Audience.empty(),
                        later))
                .isEqualTo("5 coins, 1 coin");
    }

    @Test
    void aFormatOfItsOwnWordsAndANameAPlayerTypedStayAsTheyAre() throws IOException {
        MoneyWords money = words("format = \"{amount} gold\"", TURKISH);

        assertThat(money.of(Money.of(COINS, "3"), Audience.empty())).isEqualTo("3 gold");
        assertThat(MoneyWords.expand(
                        new Messages(new MessageCatalog(Map.of(), Locale.ENGLISH), LocaleSource.ofDefault(TURKISH)),
                        Audience.empty(),
                        "@menu.title"))
                .isEqualTo("@menu.title");
    }
}
