package com.uxplima.auction.adapter.inbound.command;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.outbound.item.BukkitHand;
import com.uxplima.auction.adapter.outbound.item.ItemCodec;
import com.uxplima.auction.application.BuyListing;
import com.uxplima.auction.application.CancelBuyOrder;
import com.uxplima.auction.application.ClaimFromMailbox;
import com.uxplima.auction.application.CreateBuyOrder;
import com.uxplima.auction.application.CreateListing;
import com.uxplima.auction.application.EndListing;
import com.uxplima.auction.application.FillBuyOrder;
import com.uxplima.auction.application.PlaceBid;
import com.uxplima.auction.application.RepriceListing;
import com.uxplima.auction.application.message.Keys;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.Flag;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.command.annotation.annotations.Switch;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = HouseCommand.KEY, fallbackName = "auction", description = "Buy and sell in the auction house")
@Permission("uxmauction.use")
public final class HouseCommand {

    public static final String KEY = "auction";

    public record Uses(
            CreateListing create,
            EndListing end,
            RepriceListing reprice,
            BuyListing buy,
            PlaceBid bid,
            CreateBuyOrder order,
            CancelBuyOrder cancelOrder,
            FillBuyOrder fill,
            ClaimFromMailbox claim) {

        public Uses {
            Objects.requireNonNull(create, "create");
            Objects.requireNonNull(end, "end");
            Objects.requireNonNull(reprice, "reprice");
            Objects.requireNonNull(buy, "buy");
            Objects.requireNonNull(bid, "bid");
            Objects.requireNonNull(order, "order");
            Objects.requireNonNull(cancelOrder, "cancelOrder");
            Objects.requireNonNull(fill, "fill");
            Objects.requireNonNull(claim, "claim");
        }
    }

    @FunctionalInterface
    public interface Window {

        void open(Player viewer);
    }

    @FunctionalInterface
    public interface Asked {

        void open(Player viewer, String text);
    }

    public record Windows(
            Window house,
            Window mailbox,
            Window mine,
            Window bids,
            Window orders,
            Window history,
            Window watches,
            Window sell,
            Window order,
            Asked search,
            Asked profile) {

        public Windows {
            Objects.requireNonNull(search, "search");
            Objects.requireNonNull(history, "history");
            Objects.requireNonNull(profile, "profile");
            Objects.requireNonNull(house, "house");
            Objects.requireNonNull(mailbox, "mailbox");
            Objects.requireNonNull(mine, "mine");
            Objects.requireNonNull(bids, "bids");
            Objects.requireNonNull(orders, "orders");
            Objects.requireNonNull(watches, "watches");
            Objects.requireNonNull(sell, "sell");
            Objects.requireNonNull(order, "order");
        }
    }

    private final Uses uses;
    private final Windows windows;
    private final ListingRepository listings;
    private final Currencies currencies;
    private final HouseRules rules;
    private final Scheduler scheduler;
    private final ItemCodec codec;
    private final Answers answers;
    private final Reports reports;
    private final Messages messages;
    private final LanguageChoices languageChoices;
    private final Supplier<LanguageSettings> languageSettings;

    public HouseCommand(
            Uses uses,
            Windows windows,
            ListingRepository listings,
            Currencies currencies,
            HouseRules rules,
            Scheduler scheduler,
            ItemCodec codec,
            Answers answers,
            Reports reports,
            Messages messages,
            LanguageChoices languageChoices,
            Supplier<LanguageSettings> languageSettings) {
        this.uses = Objects.requireNonNull(uses, "uses");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.listings = Objects.requireNonNull(listings, "listings");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.languageChoices = Objects.requireNonNull(languageChoices, "languageChoices");
        this.languageSettings = Objects.requireNonNull(languageSettings, "languageSettings");
    }

    @Subcommand("")
    @PlayerOnly
    public void open(Sender sender) {
        windows.house().open(player(sender));
    }

    @FromConfig(value = "mailbox", description = "Open the mailbox")
    @PlayerOnly
    @Permission("uxmauction.mailbox")
    public void mailbox(Sender sender) {
        windows.mailbox().open(player(sender));
    }

    @FromConfig(value = "mine", description = "Open the listings this player has on the shelf")
    @PlayerOnly
    @Permission("uxmauction.mine")
    public void mine(Sender sender) {
        windows.mine().open(player(sender));
    }

    @FromConfig(value = "bids", description = "Open the auctions this player is leading")
    @PlayerOnly
    @Permission("uxmauction.mine")
    public void bids(Sender sender) {
        windows.bids().open(player(sender));
    }

    @FromConfig(value = "orders", description = "Open the buy orders this player has standing")
    @PlayerOnly
    @Permission("uxmauction.mine")
    public void orders(Sender sender) {
        windows.orders().open(player(sender));
    }

    @FromConfig(value = "history", description = "What the item in hand has sold for")
    @PlayerOnly
    @Permission("uxmauction.history")
    public void history(Sender sender) {
        windows.history().open(player(sender));
    }

    @FromConfig(value = "watch", description = "Open what this player is waiting to see on the shelf")
    @PlayerOnly
    @Permission("uxmauction.watch")
    public void watch(Sender sender) {
        windows.watches().open(player(sender));
    }

    @FromConfig(value = "search", description = "Look for an item by what it is called")
    @PlayerOnly
    @Permission("uxmauction.search")
    public void search(Sender sender, @Arg("text") String text) {
        windows.search().open(player(sender), text);
    }

    @FromConfig(value = "profile", description = "Open the shelf of one seller, and what the house has paid them")
    @PlayerOnly
    @Permission("uxmauction.profile")
    public void profile(Sender sender, @Arg(value = "player", optional = true) @Nullable String player) {
        Player viewer = player(sender);
        windows.profile().open(viewer, player == null || player.isBlank() ? viewer.getName() : player.trim());
    }

    @FromConfig(value = "sell", description = "Put the item in hand on the shelf at a fixed price")
    @PlayerOnly
    @Permission("uxmauction.sell")
    public void sell(
            Sender sender,
            @Arg(value = "price", optional = true) @Nullable String price,
            @Arg(value = "amount", optional = true) int amount,
            @Flag(value = "time", shorthand = 't') @Nullable String time,
            @Flag(value = "currency", shorthand = 'c') @Nullable String currency,
            @Switch(value = "retail", shorthand = 'r') boolean retail) {
        if (price == null || price.isBlank()) {
            windows.sell().open(player(sender));
            return;
        }
        if (isNotACount(player(sender), amount)) {
            return;
        }
        list(sender, ListingKind.FIXED_PRICE, price, amount, time, currency, retail);
    }

    @FromConfig(value = "auction", description = "Put the item in hand up for bids, starting at a price")
    @PlayerOnly
    @Permission("uxmauction.auction")
    public void auction(
            Sender sender,
            @Arg(value = "price", optional = true) @Nullable String price,
            @Flag(value = "time", shorthand = 't') @Nullable String time,
            @Flag(value = "currency", shorthand = 'c') @Nullable String currency) {
        if (price == null || price.isBlank()) {
            windows.sell().open(player(sender));
            return;
        }
        list(sender, ListingKind.BIDDING, price, 0, time, currency, false);
    }

    @FromConfig(value = "reprice", description = "Lower the price of a listing that is still yours")
    @PlayerOnly
    @Permission("uxmauction.reprice")
    public void reprice(Sender sender, @Arg("listing") String listing, @Arg("price") String price) {
        Player player = player(sender);
        Optional<ListingId> id = listingId(player, listing);
        if (id.isEmpty()) {
            return;
        }
        Optional<Listing> found = listings.byId(id.get());
        if (found.isEmpty()) {
            reports.send(player, answers.forReprice(new RepriceListing.Outcome.Gone()));
            return;
        }
        Optional<BigDecimal> asked = Arguments.number(price);
        if (asked.isEmpty()) {
            reports.send(player, answers.forBadNumber());
            return;
        }
        Money money = new Money(found.get().unitPrice().currency(), asked.get());
        reports.send(
                player, answers.forReprice(uses.reprice().run(id.get(), player.getUniqueId(), money, Instant.now())));
    }

    @FromConfig(value = "buy", description = "Buy from a listing that has a price")
    @PlayerOnly
    @Permission("uxmauction.buy")
    public void buy(Sender sender, @Arg("listing") String listing, @Arg(value = "amount", optional = true) int amount) {
        Player player = player(sender);
        if (isNotACount(player, amount)) {
            return;
        }
        Optional<ListingId> id = listingId(player, listing);
        if (id.isEmpty()) {
            return;
        }
        Optional<Listing> found = listings.byId(id.get());
        if (found.isEmpty()) {
            reports.send(player, answers.forPurchase(new BuyListing.Outcome.Gone()));
            return;
        }
        int wanted = amount > 0 ? amount : found.get().remaining();
        BuyListing.Outcome outcome =
                uses.buy().run(player.getUniqueId(), player.getName(), id.get(), wanted, Instant.now());
        reports.send(
                player,
                answers.forPurchase(outcome, uses.claim().handOver(outcome, player.getUniqueId(), Instant.now())));
    }

    @FromConfig(value = "bid", description = "Offer money for a listing that takes bids")
    @PlayerOnly
    @Permission("uxmauction.bid")
    public void bid(
            Sender sender,
            @Arg("amount") String amount,
            @Arg(value = "listing", optional = true) @Nullable String listing) {
        Player player = player(sender);
        if (listing == null || listing.isBlank()) {
            reports.send(player, answers.forNoListingNamed());
            return;
        }
        Optional<ListingId> id = listingId(player, listing);
        if (id.isEmpty()) {
            return;
        }
        Optional<Listing> found = listings.byId(id.get());
        if (found.isEmpty()) {
            reports.send(player, answers.forBid(new PlaceBid.Outcome.Gone(), Instant.now()));
            return;
        }
        Optional<BigDecimal> offered = Arguments.number(amount);
        if (offered.isEmpty()) {
            reports.send(player, answers.forBadNumber());
            return;
        }
        Money offer = new Money(found.get().unitPrice().currency(), offered.get());
        Instant now = Instant.now();
        reports.send(
                player,
                answers.forBid(uses.bid().run(id.get(), player.getUniqueId(), player.getName(), offer, now), now));
    }

    @FromConfig(value = "order", description = "Ask the house to buy an item for you, and hold the money until it does")
    @PlayerOnly
    @Permission("uxmauction.order")
    public void order(
            Sender sender,
            @Arg(value = "price", optional = true) @Nullable String price,
            @Arg(value = "amount", optional = true) int amount,
            @Flag(value = "time", shorthand = 't') @Nullable String time,
            @Flag(value = "currency", shorthand = 'c') @Nullable String currency,
            @Flag(value = "match", shorthand = 'm') @Nullable MatchStrictness match,
            @Switch(value = "manual", shorthand = 'x') boolean manual) {
        Player player = player(sender);
        if (price == null || price.isBlank()) {
            windows.order().open(player);
            return;
        }
        if (isNotACount(player, amount)) {
            return;
        }
        if (amount < 1) {
            reports.send(player, answers.forBadNumber());
            return;
        }
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, player, codec);
        if (hand.isEmpty()) {
            reports.send(player, answers.forOrder(new CreateBuyOrder.Outcome.NothingToBuy()));
            return;
        }
        Optional<Money> money = priceOf(player, price, currency);
        if (money.isEmpty()) {
            return;
        }
        Optional<Duration> length = timeOf(player, time);
        if (length.isEmpty()) {
            return;
        }
        CreateBuyOrder.Request request = new CreateBuyOrder.Request(
                player.getUniqueId(),
                player.getName(),
                hand.get().describe().identity(),
                match == null ? MatchStrictness.MATERIAL : match,
                money.get(),
                amount,
                !manual,
                length.get());
        reports.send(player, answers.forOrder(uses.order().run(request, Instant.now())));
    }

    @FromConfig(value = "fill", description = "Sell the item in hand into somebody's buy order")
    @PlayerOnly
    @Permission("uxmauction.fill")
    public void fill(Sender sender, @Arg("order") String order, @Arg(value = "amount", optional = true) int amount) {
        Player player = player(sender);
        if (isNotACount(player, amount)) {
            return;
        }
        Optional<UUID> id = Arguments.id(order);
        if (id.isEmpty()) {
            reports.send(player, answers.forBadId());
            return;
        }
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, player, codec);
        if (hand.isEmpty()) {
            reports.send(player, answers.forFill(new FillBuyOrder.Outcome.ItemGone()));
            return;
        }
        int units = amount > 0 ? amount : hand.get().amount();
        reports.send(
                player,
                answers.forFill(uses.fill()
                        .run(new OrderId(id.get()), player.getUniqueId(), units, hand.get(), Instant.now())));
    }

    @FromConfig(value = "cancel", description = "Take a listing or an order back")
    @PlayerOnly
    @Permission("uxmauction.cancel")
    public void cancel(Sender sender, @Arg("id") String id) {
        Player player = player(sender);
        Optional<UUID> parsed = Arguments.id(id);
        if (parsed.isEmpty()) {
            reports.send(player, answers.forBadId());
            return;
        }
        Instant now = Instant.now();
        EndListing.Outcome listing = uses.end().cancel(new ListingId(parsed.get()), player.getUniqueId(), now);
        if (!(listing instanceof EndListing.Outcome.Gone)) {
            reports.send(player, answers.forEnding(listing));
            return;
        }
        reports.send(
                player,
                answers.forOrderEnding(
                        uses.cancelOrder().cancel(new OrderId(parsed.get()), player.getUniqueId(), now)));
    }

    @FromConfig(value = "claim", description = "Take one row out of the mailbox")
    @PlayerOnly
    @Permission("uxmauction.claim")
    public void claim(Sender sender, @Arg("row") String row) {
        Player player = player(sender);
        Optional<UUID> id = Arguments.id(row);
        if (id.isEmpty()) {
            reports.send(player, answers.forBadId());
            return;
        }
        reports.send(
                player,
                answers.forClaim(uses.claim().run(new MailboxId(id.get()), player.getUniqueId(), Instant.now())));
    }

    private void list(
            Sender sender,
            ListingKind kind,
            String price,
            int amount,
            @Nullable String time,
            @Nullable String currency,
            boolean retail) {
        Player player = player(sender);
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, player, codec);
        if (hand.isEmpty()) {
            reports.send(player, answers.forListing(new CreateListing.Outcome.NothingToSell()));
            return;
        }
        Optional<Money> money = priceOf(player, price, currency);
        if (money.isEmpty()) {
            return;
        }
        Optional<Duration> length = timeOf(player, time);
        if (length.isEmpty()) {
            return;
        }
        int units = amount > 0 ? amount : hand.get().amount();
        CreateListing.Request request = new CreateListing.Request(
                new Seller.Player(player.getUniqueId(), player.getName()),
                kind,
                money.get(),
                units,
                retail,
                length.get());
        reports.send(player, answers.forListing(uses.create().run(request, hand.get(), Instant.now())));
    }

    private boolean isNotACount(Audience viewer, int amount) {
        if (amount < 0) {
            reports.send(viewer, answers.forBadAmount());
            return true;
        }
        return false;
    }

    private Optional<Money> priceOf(Audience viewer, String amount, @Nullable String currency) {
        return switch (Arguments.price(amount, currency, currencies)) {
            case Arguments.Priced.Ok ok -> Optional.of(ok.money());
            case Arguments.Priced.NotANumber ignored -> {
                reports.send(viewer, answers.forBadNumber());
                yield Optional.empty();
            }
            case Arguments.Priced.NoSuchCurrency no -> {
                reports.send(viewer, answers.forUnknownCurrency(no.name()));
                yield Optional.empty();
            }
        };
    }

    private Optional<Duration> timeOf(Audience viewer, @Nullable String time) {
        return switch (Arguments.time(time, rules.defaultDuration())) {
            case Arguments.Timed.Ok ok -> Optional.of(ok.length());
            case Arguments.Timed.NotATime ignored -> {
                reports.send(viewer, answers.forBadTime());
                yield Optional.empty();
            }
        };
    }

    private Optional<ListingId> listingId(Audience viewer, String text) {
        Optional<UUID> id = Arguments.id(text);
        if (id.isEmpty()) {
            reports.send(viewer, answers.forBadId());
            return Optional.empty();
        }
        return Optional.of(new ListingId(id.get()));
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }

    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @Permission("uxmauction.language")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = languagePlayer(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", availableLanguages(player)));
    }

    @FromConfig(
            value = "lang set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
    @Permission("uxmauction.language")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = languagePlayer(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = languageChoices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", availableLanguages(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        languageChoices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @FromConfig(
            value = "lang reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
    @Permission("uxmauction.language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = languagePlayer(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        languageChoices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission("uxmauction.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission("uxmauction.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, languageChoices, () -> languageSettings.get().forcedLocale());
    }

    private Component availableLanguages(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                languageChoices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = languageSettings.get().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player languagePlayer(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
