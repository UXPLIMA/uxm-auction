package com.uxplima.auction.adapter.inbound.gui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.auction.adapter.inbound.answer.Answer;
import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.adapter.outbound.item.BukkitHand;
import com.uxplima.auction.adapter.outbound.item.ItemCodec;
import com.uxplima.auction.application.CreateBuyOrder;
import com.uxplima.auction.application.CreateListing;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.Seller;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;

public final class SellMenus {

    public static final String SELL = "sell";

    public static final String ORDER = "order-create";

    public static final String SELLING_LIST = "auction:selling";

    public static final String WANTED_LIST = "auction:wanted";

    public record Moves(CreateListing create, CreateBuyOrder order) {

        public Moves {
            Objects.requireNonNull(create, "create");
            Objects.requireNonNull(order, "order");
        }
    }

    @FunctionalInterface
    public interface Home {

        void open(Player viewer);
    }

    public record Desk(Ticket ticket, Map<String, String> values) implements AuctionTokens.Window {

        public Desk {
            Objects.requireNonNull(ticket, "ticket");
            values = Map.copyOf(Objects.requireNonNull(values, "values"));
        }
    }

    private static final BigDecimal MOST_UNITS = BigDecimal.valueOf(Integer.MAX_VALUE);

    private static final int MOST_DIGITS = 18;

    private final Tickets tickets;
    private final Menus menus;
    private final Moves moves;
    private final Currencies currencies;
    private final HouseRules rules;
    private final ItemCodec codec;
    private final MoneyWords money;
    private final Scheduler scheduler;
    private final Answers answers;
    private final Reports reports;
    private final HouseMenus.Asking asking;
    private final Home home;

    public SellMenus(
            MenuBindings bindings,
            Menus menus,
            Tickets tickets,
            Moves moves,
            Currencies currencies,
            HouseRules rules,
            ItemCodec codec,
            MoneyWords money,
            Scheduler scheduler,
            Answers answers,
            Reports reports,
            HouseMenus.Asking asking,
            Home home) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.tickets = Objects.requireNonNull(tickets, "tickets");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.money = Objects.requireNonNull(money, "money");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.asking = Objects.requireNonNull(asking, "asking");
        this.home = Objects.requireNonNull(home, "home");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("auction:price", ctx -> price(ctx.player(), ctx.arg()));
        bindings.action("auction:units", ctx -> units(ctx.player(), ctx.arg()));
        bindings.action("auction:time", ctx -> time(ctx.player(), ctx.arg()));
        bindings.action("auction:currency", ctx -> currency(ctx.player(), ctx.arg()));
        bindings.action("auction:kind", ctx -> kind(ctx.player(), ctx.arg()));
        bindings.action("auction:retail", ctx -> retail(ctx.player()));
        bindings.action("auction:match", ctx -> match(ctx.player(), ctx.arg()));
        bindings.action("auction:auto", ctx -> auto(ctx.player()));
        bindings.action("auction:type", ctx -> type(ctx.player(), ctx.arg()));
        bindings.action("auction:list", ctx -> list(ctx.player()));
        bindings.action("auction:ask", ctx -> ask(ctx.player()));
        bindings.action("auction:home", ctx -> home.open(ctx.player()));

        bindings.condition("is-fixed", (ctx, args) -> is(ctx, ListingKind.FIXED_PRICE));
        bindings.condition("is-auction", (ctx, args) -> is(ctx, ListingKind.BIDDING));
        bindings.condition(
                "is-retail", (ctx, args) -> ticket(ctx).map(Ticket::retail).orElse(false));
        bindings.condition(
                "can-retail",
                (ctx, args) -> rules.allowsRetail()
                        && ticket(ctx).map(held -> held.hand().held() > 1).orElse(false));
        bindings.condition(
                "fills-itself", (ctx, args) -> ticket(ctx).map(Ticket::autoFill).orElse(false));
        bindings.condition("is-material", (ctx, args) -> matches(ctx, MatchStrictness.MATERIAL));
        bindings.condition("is-enchanted", (ctx, args) -> matches(ctx, MatchStrictness.ENCHANTED));
        bindings.condition("is-exact", (ctx, args) -> matches(ctx, MatchStrictness.EXACT));

        bindings.list(SELLING_LIST, this::row);
        bindings.list(WANTED_LIST, this::row);
    }

    public void openSell(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, viewer, codec);
        if (hand.isEmpty()) {
            reports.send(viewer, answers.forListing(new CreateListing.Outcome.NothingToSell()));
            return;
        }
        keep(viewer, ticketFor(hand.get(), SELL));
        open(viewer, SELL);
    }

    public void openOrder(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, viewer, codec);
        if (hand.isEmpty()) {
            reports.send(viewer, answers.forOrder(new CreateBuyOrder.Outcome.NothingToBuy()));
            return;
        }
        keep(viewer, ticketFor(hand.get(), ORDER).withUnits(1));
        open(viewer, ORDER);
    }

    public void open(Player viewer, String menu) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(menu, "menu");
        if (menus.registeredSpec(menu).isEmpty()) {
            reports.send(viewer, answers.forMissingMenu(menu));
            return;
        }
        menus.open(viewer, menu, desk(viewer).orElse(null));
    }

    private Optional<Desk> desk(Player viewer) {
        return tickets.of(viewer.getUniqueId()).map(held -> new Desk(held, values(held)));
    }

    Ticket ticketFor(BukkitHand hand, String menu) {
        ListedItem item = hand.describe();
        CurrencyId currency = currencies.preferred().id();
        return new Ticket(
                ListingKind.FIXED_PRICE,
                currency,
                rules.minimumPrice(currency).map(Money::amount).orElse(BigDecimal.ZERO),
                hand.amount(),
                false,
                rules.defaultDuration(),
                MatchStrictness.MATERIAL,
                true,
                new Ticket.Hand(item.plainName(), item.material(), hand.amount(), item.identity()),
                menu);
    }

    private void price(Player viewer, String written) {
        Optional<BigDecimal> step = step(written);
        if (step.isEmpty()) {
            return;
        }
        change(viewer, ticket -> ticket.withPrice(priced(ticket.price().add(step.get()), ticket.currency())));
    }

    private void units(Player viewer, String written) {
        Optional<BigDecimal> step = step(written);
        if (step.isEmpty()) {
            return;
        }
        change(
                viewer,
                ticket -> ticket.withUnits(
                        counted(ticket, ticket.units() + step.get().intValue())));
    }

    private void type(Player viewer, String written) {
        String field = written.trim().toLowerCase(Locale.ROOT);
        Optional<Answer> question = questionFor(field);
        if (question.isEmpty()) {
            return;
        }
        if (ticket(viewer).isEmpty()) {
            reports.send(viewer, answers.forEmptyHand());
            return;
        }
        scheduler.entity(viewer, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            viewer.closeInventory();
            asking.ask(viewer, question.get(), line -> wrote(viewer, field, line));
        });
    }

    private Optional<Answer> questionFor(String field) {
        return switch (field) {
            case "price" -> Optional.of(answers.forPriceQuestion(asking.stopWord()));
            case "units" -> Optional.of(answers.forUnitsQuestion(asking.stopWord()));
            case "time" -> Optional.of(answers.forTimeQuestion(asking.stopWord()));
            default -> Optional.empty();
        };
    }

    private void wrote(Player viewer, String field, String line) {
        switch (field) {
            case "price" -> wroteAPrice(viewer, line);
            case "units" -> wroteACount(viewer, line);
            case "time" -> wroteALength(viewer, line);
            default -> {}
        }
    }

    private void wroteAPrice(Player viewer, String line) {
        Optional<BigDecimal> written = number(line);
        if (written.isEmpty()) {
            reports.send(viewer, answers.forNotANumber());
            change(viewer, ticket -> ticket);
            return;
        }
        change(viewer, ticket -> ticket.withPrice(priced(written.get(), ticket.currency())));
    }

    private void wroteACount(Player viewer, String line) {
        Optional<BigDecimal> written = number(line);
        if (written.isEmpty()) {
            reports.send(viewer, answers.forNotANumber());
            change(viewer, ticket -> ticket);
            return;
        }
        int units = written.get().compareTo(MOST_UNITS) > 0
                ? MOST_UNITS.intValue()
                : written.get().intValue();
        change(viewer, ticket -> ticket.withUnits(counted(ticket, units)));
    }

    private void wroteALength(Player viewer, String line) {
        Optional<Duration> asked = Durations.tryParse(line.trim());
        if (asked.isEmpty() || asked.get().isZero() || asked.get().isNegative()) {
            reports.send(viewer, answers.forNotATime());
            change(viewer, ticket -> ticket);
            return;
        }
        Duration longest = rules.maximumDuration();
        Duration length = asked.get().compareTo(longest) > 0 ? longest : asked.get();
        change(viewer, ticket -> ticket.withDuration(length));
    }

    private static Optional<BigDecimal> number(String line) {
        String written = line.trim().replace(",", "").replace(" ", "");
        if (written.isEmpty()) {
            return Optional.empty();
        }
        try {
            BigDecimal read = new BigDecimal(written);
            return read.precision() > MOST_DIGITS ? Optional.empty() : Optional.of(read);
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private void time(Player viewer, String written) {
        Optional<Duration> asked = Durations.tryParse(written.trim());
        if (asked.isEmpty() || asked.get().isZero() || asked.get().isNegative()) {
            return;
        }
        Duration longest = rules.maximumDuration();
        Duration length = asked.get().compareTo(longest) > 0 ? longest : asked.get();
        change(viewer, ticket -> ticket.withDuration(length));
    }

    private void currency(Player viewer, String written) {
        String named = written.trim();
        if (!named.isEmpty()) {
            Optional<Currency> found = currencies.byId(new CurrencyId(named));
            if (found.isEmpty()) {
                reports.send(viewer, answers.forUnknownCurrency(named));
                return;
            }
            change(viewer, ticket -> priced(ticket, found.get().id()));
            return;
        }
        List<Currency> ready = currencies.ready();
        if (ready.isEmpty()) {
            return;
        }
        change(viewer, ticket -> priced(ticket, next(ready, ticket.currency())));
    }

    private void kind(Player viewer, String written) {
        String asked = written.trim().toLowerCase(Locale.ROOT);
        boolean fixed = asked.equals("fixed");
        boolean bidding = asked.equals("auction");
        if (!asked.isEmpty() && !fixed && !bidding) {
            return;
        }
        change(
                viewer,
                ticket -> ticket.withKind(
                        asked.isEmpty()
                                ? other(ticket.kind())
                                : bidding ? ListingKind.BIDDING : ListingKind.FIXED_PRICE));
    }

    private void retail(Player viewer) {
        if (!rules.allowsRetail()) {
            return;
        }
        change(viewer, ticket -> ticket.withRetail(!ticket.retail()));
    }

    private void match(Player viewer, String written) {
        String asked = written.trim().toUpperCase(Locale.ROOT);
        for (MatchStrictness strictness : MatchStrictness.values()) {
            if (strictness.name().equals(asked)) {
                change(viewer, ticket -> ticket.withMatch(strictness));
                return;
            }
        }
        if (asked.isEmpty()) {
            change(viewer, ticket -> ticket.withMatch(after(ticket.match())));
        }
    }

    private void auto(Player viewer) {
        change(viewer, ticket -> ticket.withAutoFill(!ticket.autoFill()));
    }

    private void list(Player viewer) {
        Optional<Ticket> held = ticket(viewer);
        if (held.isEmpty()) {
            reports.send(viewer, answers.forEmptyHand());
            return;
        }
        Ticket ticket = held.get();
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, viewer, codec);
        if (hand.isEmpty()) {
            reports.send(viewer, answers.forListing(new CreateListing.Outcome.NothingToSell()));
            return;
        }
        CreateListing.Request request = new CreateListing.Request(
                new Seller.Player(viewer.getUniqueId(), viewer.getName()),
                ticket.kind(),
                new Money(ticket.currency(), ticket.price()),
                Math.min(ticket.units(), hand.get().amount()),
                ticket.retail(),
                ticket.duration());
        scheduler.async(() -> {
            CreateListing.Outcome outcome = moves.create().run(request, hand.get(), Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forListing(outcome));
                if (outcome instanceof CreateListing.Outcome.Listed) {
                    home.open(viewer);
                } else {
                    open(viewer, SELL);
                }
            });
        });
    }

    private void ask(Player viewer) {
        Optional<Ticket> held = ticket(viewer);
        if (held.isEmpty()) {
            reports.send(viewer, answers.forEmptyHand());
            return;
        }
        Ticket ticket = held.get();
        CreateBuyOrder.Request request = new CreateBuyOrder.Request(
                viewer.getUniqueId(),
                viewer.getName(),
                ticket.hand().identity(),
                ticket.match(),
                new Money(ticket.currency(), ticket.price()),
                ticket.units(),
                ticket.autoFill(),
                ticket.duration());
        scheduler.async(() -> {
            CreateBuyOrder.Outcome outcome = moves.order().run(request, Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forOrder(outcome));
                if (outcome instanceof CreateBuyOrder.Outcome.Ordered) {
                    home.open(viewer);
                } else {
                    open(viewer, ORDER);
                }
            });
        });
    }

    private void change(Player viewer, UnaryOperator<Ticket> move) {
        Optional<Ticket> held = ticket(viewer);
        if (held.isEmpty()) {
            reports.send(viewer, answers.forEmptyHand());
            return;
        }
        Ticket ticket = keep(viewer, move.apply(held.get()));
        open(viewer, ticket.menu());
    }

    Ticket keep(Player viewer, Ticket ticket) {
        Ticket held = tidied(ticket);
        tickets.put(viewer.getUniqueId(), held);
        return held;
    }

    Ticket tidied(Ticket ticket) {
        Ticket held = ticket;
        if (held.kind() == ListingKind.BIDDING) {
            held = held.withRetail(false).withUnits(held.hand().held());
        }
        if (!rules.allowsRetail() && held.retail()) {
            held = held.withRetail(false);
        }
        return held.withUnits(counted(held, held.units())).withPrice(priced(held.price(), held.currency()));
    }

    Map<String, String> values(Ticket ticket) {
        Money each = new Money(ticket.currency(), ticket.price());
        Map<String, String> values = new LinkedHashMap<>();
        values.put("item", ticket.hand().item());
        values.put("units", String.valueOf(ticket.units()));
        values.put("held", String.valueOf(ticket.hand().held()));
        values.put("price", money.of(each));
        values.put("total", money.of(each.times(ticket.units())));
        values.put("time", Durations.format(ticket.duration()));
        values.put("currency", ticket.currency().value());
        values.put("match", ticket.match().name().toLowerCase(Locale.ROOT));
        return values;
    }

    private List<AuctionRow> row(MenuContext ctx) {
        Optional<Ticket> held = ticket(ctx);
        if (held.isEmpty()) {
            return List.of();
        }
        return List.of(AuctionRow.of(stack(held.get().hand().material()), Map.of()));
    }

    private Optional<Ticket> ticket(Player viewer) {
        return tickets.of(viewer.getUniqueId());
    }

    private Optional<Ticket> ticket(MenuContext ctx) {
        return ticket(ctx.viewer());
    }

    private boolean is(MenuContext ctx, ListingKind kind) {
        return ticket(ctx).map(ticket -> ticket.kind() == kind).orElse(false);
    }

    private boolean matches(MenuContext ctx, MatchStrictness strictness) {
        return ticket(ctx).map(ticket -> ticket.match() == strictness).orElse(false);
    }

    private static Optional<BigDecimal> step(String written) {
        try {
            return Optional.of(new BigDecimal(written.trim()));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }

    private BigDecimal priced(BigDecimal price, CurrencyId currency) {
        BigDecimal asked = price.signum() < 0 ? BigDecimal.ZERO : price;
        boolean whole = currencies.byId(currency).map(Currency::isWhole).orElse(false);
        BigDecimal held = whole ? asked.setScale(0, RoundingMode.DOWN) : asked;
        Optional<Money> most = rules.maximumPrice(currency);
        if (most.isPresent() && held.compareTo(most.get().amount()) > 0) {
            return most.get().amount();
        }
        return held;
    }

    private Ticket priced(Ticket ticket, CurrencyId currency) {
        return ticket.withCurrency(currency).withPrice(priced(ticket.price(), currency));
    }

    private static int counted(Ticket ticket, int units) {
        if (units < 1) {
            return 1;
        }
        return ticket.menu().equals(ORDER)
                ? units
                : Math.min(units, ticket.hand().held());
    }

    private static ListingKind other(ListingKind kind) {
        return kind == ListingKind.FIXED_PRICE ? ListingKind.BIDDING : ListingKind.FIXED_PRICE;
    }

    private static MatchStrictness after(MatchStrictness strictness) {
        return switch (strictness) {
            case MATERIAL -> MatchStrictness.ENCHANTED;
            case ENCHANTED -> MatchStrictness.EXACT;
            case EXACT -> MatchStrictness.MATERIAL;
        };
    }

    private static CurrencyId next(List<Currency> ready, CurrencyId current) {
        for (int at = 0; at < ready.size(); at++) {
            if (ready.get(at).id().equals(current)) {
                return ready.get((at + 1) % ready.size()).id();
            }
        }
        return ready.get(0).id();
    }

    private static @Nullable ItemStack stack(String material) {
        Material found = Material.matchMaterial(material);
        return found == null || found.isAir() ? null : new ItemStack(found);
    }
}
