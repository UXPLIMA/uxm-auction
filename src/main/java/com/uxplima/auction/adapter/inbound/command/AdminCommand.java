package com.uxplima.auction.adapter.inbound.command;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.inbound.gui.EnumWords;
import com.uxplima.auction.adapter.outbound.PluginSettings;
import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.application.CancelBuyOrder;
import com.uxplima.auction.application.CloseAuction;
import com.uxplima.auction.application.EndListing;
import com.uxplima.auction.application.RestoreItem;
import com.uxplima.auction.application.ReturnEverything;
import com.uxplima.auction.application.message.Keys;
import com.uxplima.auction.application.port.HouseBus;
import com.uxplima.auction.application.port.HouseFacts;
import com.uxplima.auction.application.port.HouseLock;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.Housekeeping;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.application.port.TransactionLog;
import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.Escrow;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.Transaction;
import com.uxplima.auction.domain.TransactionId;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.KnownPlayers;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthLines;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmauction", description = "Manage the auction house")
public final class AdminCommand {

    public static final String KEY = "uxmauction";

    private final PluginSettings settings;
    private final Messages messages;
    private final String version;
    private final HouseBus bus;
    private final HouseLock lock;
    private final HouseFacts facts;
    private final MoneyWords money;
    private final Answers answers;
    private final Reports reports;
    private final Uses uses;
    private final Window window;

    public record Uses(
            CloseAuction auctions,
            EndListing listings,
            CancelBuyOrder orders,
            ReturnEverything everything,
            RestoreItem restore,
            Housekeeping housekeeping,
            KnownPlayers players,
            TransactionLog log,
            HouseRules rules,
            Notices notices) {

        public Uses {
            Objects.requireNonNull(auctions, "auctions");
            Objects.requireNonNull(listings, "listings");
            Objects.requireNonNull(orders, "orders");
            Objects.requireNonNull(everything, "everything");
            Objects.requireNonNull(restore, "restore");
            Objects.requireNonNull(housekeeping, "housekeeping");
            Objects.requireNonNull(players, "players");
            Objects.requireNonNull(log, "log");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(notices, "notices");
        }
    }

    @FunctionalInterface
    public interface Window {

        void open(Player operator, String about);
    }

    private final Scheduler scheduler;
    private final Supplier<List<HealthCheck>> health;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            String version,
            HouseBus bus,
            HouseLock lock,
            HouseFacts facts,
            MoneyWords money,
            Answers answers,
            Reports reports,
            Uses uses,
            Window window,
            Scheduler scheduler,
            Supplier<List<HealthCheck>> health) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.lock = Objects.requireNonNull(lock, "lock");
        this.facts = Objects.requireNonNull(facts, "facts");
        this.money = Objects.requireNonNull(money, "money");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.uses = Objects.requireNonNull(uses, "uses");
        this.window = Objects.requireNonNull(window, "window");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.health = Objects.requireNonNull(health, "health");
    }

    @FromConfig(value = "cancel", description = "Take any listing or order down")
    @Permission("uxmauction.admin.cancel")
    public void cancel(Sender sender, @Arg("id") String written) {
        Optional<UUID> id = Arguments.id(written);
        if (id.isEmpty()) {
            messages.send(sender.bukkit(), Keys.HOUSE_BAD_ID);
            return;
        }
        String operator = sender.bukkit().getName();
        Instant now = Instant.now();
        if (takeTheListing(sender, new ListingId(id.get()), operator, now)) {
            return;
        }
        if (uses.orders().remove(new OrderId(id.get()), operator, now)
                instanceof CancelBuyOrder.Outcome.Cancelled cancelled) {
            messages.send(
                    sender.bukkit(),
                    Keys.CANCEL_ORDER,
                    Text.placeholder("amount", money.of(cancelled.refunded(), sender.bukkit())),
                    Text.placeholder("buyer", cancelled.order().buyerName()));
            told(sender, "cancel", written);
            return;
        }
        messages.send(sender.bukkit(), Keys.CANCEL_UNKNOWN);
    }

    private boolean takeTheListing(Sender sender, ListingId id, String operator, Instant now) {
        CloseAuction.Removed auction = uses.auctions().remove(id, operator, now);
        if (auction instanceof CloseAuction.Removed.Off off) {
            tellTheOperator(sender, off.listing(), off.returned());
            told(sender, "cancel", id.toString());
            off.refunded()
                    .ifPresent(bid -> messages.send(
                            sender.bukkit(),
                            Keys.CANCEL_REFUNDED,
                            Text.placeholder("bidder", bid.bidderName()),
                            Text.placeholder("amount", money.of(bid.amount(), sender.bukkit()))));
            return true;
        }
        if (!(auction instanceof CloseAuction.Removed.NotAnAuction)) {
            return false;
        }
        if (uses.listings().remove(id, operator, now) instanceof EndListing.Outcome.Ended ended) {
            tellTheOperator(sender, ended.listing(), ended.returned());
            told(sender, "cancel", id.toString());
            return true;
        }
        return false;
    }

    @FromConfig(value = "return", description = "Return everything a player has in the auction house")
    @Permission("uxmauction.admin.return")
    public void giveBack(Sender sender, @Arg("player") @SuggestUsing(PlayerSuggestions.KEY) String who) {
        Optional<UUID> player = Arguments.name(who)
                .flatMap(name -> Arguments.id(name).or(() -> uses.players().byName(name)));
        if (player.isEmpty()) {
            messages.send(sender.bukkit(), Keys.RETURN_UNKNOWN, Text.placeholder("name", who));
            return;
        }
        ReturnEverything.Given given =
                uses.everything().run(player.get(), sender.bukkit().getName(), Instant.now());
        if (given.isNothing()) {
            messages.send(sender.bukkit(), Keys.RETURN_NOTHING);
            return;
        }
        told(sender, "return", who);
        messages.send(
                sender.bukkit(),
                Keys.RETURN_DONE,
                Text.placeholder("listings", String.valueOf(given.listings())),
                Text.placeholder("orders", String.valueOf(given.orders())),
                Text.placeholder("player", who));
    }

    @FromConfig(value = "purge", description = "Delete closed listings older than a number of days")
    @Permission("uxmauction.admin.purge")
    public void purge(Sender sender, @Arg("days") int days) {
        if (days < 1) {
            messages.send(sender.bukkit(), Keys.PURGE_DAYS);
            return;
        }
        Housekeeping.Deleted deleted = uses.housekeeping().purge(Instant.now().minus(Duration.ofDays(days)));
        told(sender, "purge", days + " days");
        messages.send(
                sender.bukkit(),
                Keys.PURGE,
                Text.placeholder("rows", String.valueOf(deleted.total())),
                Text.placeholder("days", String.valueOf(days)));
    }

    @FromConfig(value = "log", description = "Read the log, or one player's part of it")
    @Permission("uxmauction.admin.log")
    public void log(Sender sender, @Arg(value = "player", optional = true) @Nullable String who) {
        Optional<String> asked = Arguments.name(who);
        if (sender.bukkit() instanceof Player operator) {
            window.open(operator, asked.orElse(""));
            return;
        }
        int lines = uses.rules().logLines();
        List<Transaction> found;
        if (asked.isEmpty()) {
            found = uses.log().recent(lines);
        } else {
            String name = asked.get();
            Optional<UUID> player = Arguments.id(name).or(() -> uses.players().byName(name));
            if (player.isEmpty()) {
                messages.send(sender.bukkit(), Keys.RETURN_UNKNOWN, Text.placeholder("name", name));
                return;
            }
            found = uses.log().of(player.get(), lines);
        }
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.LOG_EMPTY);
            return;
        }
        Instant now = Instant.now();
        for (Transaction line : found) {
            tellOneLine(sender, line, now);
        }
    }

    private void tellOneLine(Sender sender, Transaction line, Instant now) {
        String age = span(Duration.between(line.happenedAt(), now));
        if (line.holdsAnItem()) {
            messages.send(
                    sender.bukkit(),
                    Keys.LOG_ITEM,
                    Text.component("kind", messages.render(sender.bukkit(), EnumWords.of(line.kind()))),
                    Text.placeholder("units", String.valueOf(line.units())),
                    Text.component("reason", messages.render(sender.bukkit(), EnumWords.of(line.reason()))),
                    Text.placeholder("age", age),
                    Text.placeholder("id", line.id().toString()));
            return;
        }
        messages.send(
                sender.bukkit(),
                Keys.LOG_MONEY,
                Text.component("kind", messages.render(sender.bukkit(), EnumWords.of(line.kind()))),
                Text.placeholder("amount", money.of(line.amount().orElseThrow(), sender.bukkit())),
                Text.component("reason", messages.render(sender.bukkit(), EnumWords.of(line.reason()))),
                Text.placeholder("age", age),
                Text.placeholder("id", line.id().toString()));
    }

    @FromConfig(value = "restore", description = "Give back the item of one log line")
    @Permission("uxmauction.admin.restore")
    public void restore(Sender sender, @Arg("transaction") String written) {
        Optional<UUID> id = Arguments.id(written);
        if (id.isEmpty()) {
            messages.send(sender.bukkit(), Keys.HOUSE_BAD_ID);
            return;
        }
        Instant now = Instant.now();
        RestoreItem.Restored answer = uses.restore().run(new TransactionId(id.get()), now);
        if (answer instanceof RestoreItem.Restored.Back) {
            told(sender, "restore", written);
        }
        reports.send(sender.bukkit(), answers.forRestore(answer, now));
    }

    private void told(Sender sender, String move, String about) {
        uses.notices().operator(sender.bukkit().getName(), move, about);
    }

    private void tellTheOperator(Sender sender, Listing listing, int returned) {
        messages.send(
                sender.bukkit(),
                Keys.CANCEL_LISTING,
                Text.placeholder("amount", String.valueOf(returned)),
                Text.placeholder("seller", seller(listing)));
    }

    private static String seller(Listing listing) {
        return listing.seller().displayName();
    }

    @FromConfig(value = "stats", description = "Show how many listings and orders there are")
    @Permission("uxmauction.admin.stats")
    public void stats(Sender sender) {
        HouseFacts.Numbers numbers = facts.numbers();
        messages.send(
                sender.bukkit(),
                Keys.STATS,
                Text.placeholder("listings", String.valueOf(numbers.listings())),
                Text.placeholder("auctions", String.valueOf(numbers.auctions())),
                Text.placeholder("orders", String.valueOf(numbers.orders())),
                Text.placeholder("mailbox", String.valueOf(numbers.mailbox())),
                Text.placeholder("escrow", String.valueOf(numbers.escrow())),
                Text.placeholder("unsettled", String.valueOf(numbers.halfSales())));
    }

    @FromConfig(value = "lookup", description = "Show everything about one listing")
    @Permission("uxmauction.admin.lookup")
    public void lookup(Sender sender, @Arg("listing") String listing) {
        Optional<ListingId> id = Arguments.id(listing).map(ListingId::new);
        if (id.isEmpty()) {
            messages.send(sender.bukkit(), Keys.HOUSE_BAD_ID);
            return;
        }
        Optional<HouseFacts.About> found = facts.about(id.get());
        if (found.isEmpty()) {
            messages.send(sender.bukkit(), Keys.LOOKUP_UNKNOWN);
            return;
        }
        tell(sender, found.get(), Instant.now());
    }

    private void tell(Sender sender, HouseFacts.About about, Instant now) {
        Listing row = about.listing();
        messages.send(
                sender.bukkit(),
                Keys.LOOKUP,
                Text.component("kind", messages.render(sender.bukkit(), EnumWords.of(row.kind()))),
                Text.placeholder("seller", row.seller().displayName()),
                Text.placeholder("remaining", String.valueOf(row.remaining())),
                Text.placeholder("amount", String.valueOf(row.amount())),
                Text.placeholder("price", money.of(row.unitPrice(), sender.bukkit())),
                Text.component("state", messages.render(sender.bukkit(), EnumWords.of(row.state()))));
        messages.send(
                sender.bukkit(),
                Keys.LOOKUP_ITEM,
                Text.placeholder("item", row.item().material()),
                Text.placeholder("category", row.item().category().value()));
        messages.send(
                sender.bukkit(),
                Keys.LOOKUP_TIMES,
                Text.placeholder("age", span(Duration.between(row.createdAt(), now))),
                Text.placeholder("time", span(Duration.between(now, row.expiresAt()))));
        String closedBy = about.closedBy();
        Instant closedAt = about.closedAt();
        if (closedBy != null && closedAt != null) {
            messages.send(
                    sender.bukkit(),
                    Keys.LOOKUP_CLOSED,
                    Text.placeholder("who", closedBy),
                    Text.placeholder("age", span(Duration.between(closedAt, now))));
        }
        for (Bid bid : about.bids()) {
            messages.send(
                    sender.bukkit(),
                    Keys.LOOKUP_BID,
                    Text.placeholder("bidder", bid.bidderName()),
                    Text.placeholder("amount", money.of(bid.amount(), sender.bukkit())),
                    Text.component("state", messages.render(sender.bukkit(), EnumWords.of(bid.state()))));
        }
        for (Escrow escrow : about.held()) {
            messages.send(
                    sender.bukkit(),
                    Keys.LOOKUP_HELD,
                    Text.placeholder("amount", money.of(escrow.amount(), sender.bukkit())),
                    Text.component("purpose", messages.render(sender.bukkit(), EnumWords.of(escrow.purpose()))));
        }
    }

    private static String span(Duration length) {
        return Durations.format(length.isNegative() ? Duration.ZERO : length);
    }

    public enum Door {
        ON,
        OFF
    }

    @FromConfig(value = "lock", description = "Close or open the auction house")
    @Permission("uxmauction.admin.lock")
    public void lock(Sender sender, @Arg(value = "state", optional = true) @Nullable Door state) {
        if (state == null) {
            messages.send(
                    sender.bukkit(),
                    lock.isLocked() ? Keys.LOCK_IS_CLOSED : Keys.LOCK_IS_OPEN,
                    Text.placeholder("who", lock.lockedBy().orElse("")));
            return;
        }
        if (state == Door.ON) {
            lock.lock(sender.bukkit().getName(), Instant.now());
            told(sender, "lock", "on");
            messages.send(sender.bukkit(), Keys.LOCK_CLOSED);
            return;
        }
        lock.unlock();
        told(sender, "lock", "off");
        messages.send(sender.bukkit(), Keys.LOCK_OPENED);
    }

    @Subcommand("")
    @Permission("uxmauction.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reload", description = "Reload the config and content files")
    @Permission("uxmauction.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        bus.publish(new HouseBus.Message.FilesReloaded());
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", description = "Show the plugin version")
    @Permission("uxmauction.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Check the plugin and list any problem")
    @Permission("uxmauction.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        HealthLines lines = new HealthLines(messages, Keys.DOCTOR_CHECKS);
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.component("check", lines.name(sender.bukkit(), entry)),
                    Text.component("said", lines.said(sender.bukkit(), entry)));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }
}
