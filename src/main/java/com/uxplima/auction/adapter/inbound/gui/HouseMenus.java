package com.uxplima.auction.adapter.inbound.gui;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.uxplima.auction.adapter.inbound.answer.Answer;
import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.outbound.config.ConfiguredCategories;
import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.adapter.outbound.item.BukkitHand;
import com.uxplima.auction.adapter.outbound.item.ClientLines;
import com.uxplima.auction.adapter.outbound.item.ItemCodec;
import com.uxplima.auction.adapter.outbound.item.ItemNames;
import com.uxplima.auction.application.BuyListing;
import com.uxplima.auction.application.CancelBuyOrder;
import com.uxplima.auction.application.ClaimFromMailbox;
import com.uxplima.auction.application.EndListing;
import com.uxplima.auction.application.ForgetWatch;
import com.uxplima.auction.application.PlaceBid;
import com.uxplima.auction.application.WatchItem;
import com.uxplima.auction.application.port.BidLedger;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.OrderBook;
import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.auction.application.port.PriceHistory;
import com.uxplima.auction.application.port.Shelf;
import com.uxplima.auction.application.port.Watchlist;
import com.uxplima.auction.domain.Bid;
import com.uxplima.auction.domain.BuyOrder;
import com.uxplima.auction.domain.CategoryId;
import com.uxplima.auction.domain.ListedItem;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingId;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.auction.domain.MailboxEntry;
import com.uxplima.auction.domain.MailboxId;
import com.uxplima.auction.domain.MatchStrictness;
import com.uxplima.auction.domain.OrderId;
import com.uxplima.auction.domain.PricePoint;
import com.uxplima.auction.domain.Seller;
import com.uxplima.auction.domain.Watch;
import com.uxplima.auction.domain.WatchId;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.KnownPlayers;
import com.uxplima.uxmlib.condition.currency.Money;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.eval.PageRequest;
import com.uxplima.uxmlib.menu.eval.PagedResult;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.menu.runtime.PagedListView;
import com.uxplima.uxmlib.menu.spec.ListControlSyntax;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;

public final class HouseMenus {

    public static final String HOUSE = "house";

    public static final String LISTING = "listing";

    public static final String SHELF_LIST = "auction:shelf";

    public static final String SELECTED_LIST = "auction:selected";

    public static final String MAILBOX = "mailbox";

    public static final String MAILBOX_LIST = "auction:mailbox";

    public static final String MINE = "mine";

    public static final String BIDS = "bids";

    public static final String ORDERS = "orders";

    public static final String MINE_LIST = "auction:mine";

    public static final String BIDS_LIST = "auction:bids";

    public static final String ORDERS_LIST = "auction:orders";

    public static final String HISTORY = "history";

    public static final String HISTORY_LIST = "auction:history";

    public static final String PROFILE = "profile";

    public static final String SEARCH = "search";

    public static final String WATCH = "watch";

    public static final String WATCHES_LIST = "auction:watches";

    public static final String CATEGORY = "category";

    public static final String CATEGORIES_LIST = "auction:categories";

    public record Books(
            Shelf shelf,
            ListingRepository listings,
            BidLedger bids,
            OrderBook orders,
            Mailbox mailbox,
            HouseRules rules,
            PlayerTotals totals,
            KnownPlayers players,
            PriceHistory history,
            Watchlist watches,
            Supplier<ConfiguredCategories> categories) {

        public Books {
            Objects.requireNonNull(shelf, "shelf");
            Objects.requireNonNull(listings, "listings");
            Objects.requireNonNull(bids, "bids");
            Objects.requireNonNull(orders, "orders");
            Objects.requireNonNull(mailbox, "mailbox");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(totals, "totals");
            Objects.requireNonNull(players, "players");
            Objects.requireNonNull(history, "history");
            Objects.requireNonNull(watches, "watches");
            Objects.requireNonNull(categories, "categories");
        }
    }

    public record Moves(
            BuyListing buy,
            PlaceBid bid,
            ClaimFromMailbox claim,
            EndListing end,
            CancelBuyOrder cancelOrder,
            WatchItem watch,
            ForgetWatch forget) {

        public Moves {
            Objects.requireNonNull(buy, "buy");
            Objects.requireNonNull(bid, "bid");
            Objects.requireNonNull(claim, "claim");
            Objects.requireNonNull(end, "end");
            Objects.requireNonNull(cancelOrder, "cancelOrder");
            Objects.requireNonNull(watch, "watch");
            Objects.requireNonNull(forget, "forget");
        }
    }

    public interface Asking {

        String stopWord();

        void ask(Player viewer, Answer question, Consumer<String> answer);
    }

    public enum Tab {
        LISTINGS,
        BIDS,
        ORDERS
    }

    public static final class Browsing implements AuctionTokens.Window {

        private record Read(int page, int pages, int total, Shelf.Sort sort) {}

        private final String menu;
        private final Shelf.Query query;
        private final Map<String, String> about;

        private volatile Read read;

        public Browsing(String menu, Shelf.Query query, Map<String, String> about) {
            this.menu = Objects.requireNonNull(menu, "menu");
            this.query = Objects.requireNonNull(query, "query");
            this.about = Map.copyOf(Objects.requireNonNull(about, "about"));
            this.read = new Read(0, 1, 0, query.sort());
        }

        public String menu() {
            return menu;
        }

        public Shelf.Query query() {
            return query;
        }

        public Map<String, String> about() {
            return about;
        }

        public Browsing again() {
            return new Browsing(menu, query, about);
        }

        void answered(int page, int pages, int total, Shelf.Sort sort) {
            this.read = new Read(page, pages, total, sort);
        }

        @Override
        public Map<String, String> values() {
            Read seen = read;
            Map<String, String> values = new LinkedHashMap<>();
            values.put("text", query.text() == null ? "" : query.text());
            values.put(
                    "category", query.category() == null ? "" : query.category().value());
            values.put("sort", seen.sort().name().toLowerCase(Locale.ROOT));
            values.put("page", String.valueOf(seen.page() + 1));
            values.put("pages", String.valueOf(seen.pages()));
            values.put("found", String.valueOf(seen.total()));
            values.putAll(about);
            return Map.copyOf(values);
        }
    }

    public record Selected(
            Listing listing,
            @Nullable ItemStack icon,
            Money nextBid,
            Map<String, String> values,
            @Nullable Browsing from)
            implements AuctionTokens.Window {

        public Selected {
            Objects.requireNonNull(listing, "listing");
            Objects.requireNonNull(nextBid, "nextBid");
            values = Map.copyOf(Objects.requireNonNull(values, "values"));
        }
    }

    public record Holding(List<AuctionRow> rows) {

        public Holding {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record Mine(Tab tab, List<AuctionRow> rows) {

        public Mine {
            Objects.requireNonNull(tab, "tab");
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record Watching(List<AuctionRow> rows) {

        public Watching {
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }
    }

    public record Sales(String item, List<AuctionRow> rows) implements AuctionTokens.Window {

        public Sales {
            Objects.requireNonNull(item, "item");
            rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
        }

        @Override
        public Map<String, String> values() {
            return Map.of("item", item, "found", String.valueOf(rows.size()));
        }
    }

    private final Menus menus;
    private final Books books;
    private final Moves moves;
    private final ItemCodec codec;

    private final ClientLines lines;
    private final MoneyWords money;
    private final Scheduler scheduler;
    private final Answers answers;
    private final Reports reports;
    private final Asking asking;

    public HouseMenus(
            MenuBindings bindings,
            Menus menus,
            Books books,
            Moves moves,
            ItemCodec codec,
            ClientLines lines,
            MoneyWords money,
            Scheduler scheduler,
            Answers answers,
            Reports reports,
            Asking asking) {
        this.menus = Objects.requireNonNull(menus, "menus");
        this.books = Objects.requireNonNull(books, "books");
        this.moves = Objects.requireNonNull(moves, "moves");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.lines = Objects.requireNonNull(lines, "lines");
        this.money = Objects.requireNonNull(money, "money");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.answers = Objects.requireNonNull(answers, "answers");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.asking = Objects.requireNonNull(asking, "asking");

        Objects.requireNonNull(bindings, "bindings");
        bindings.action("auction:sort", this::sortBy);
        bindings.action("auction:tabs", this::openTabs);
        bindings.action("auction:category", this::inCategory);
        bindings.action("auction:select", this::select);
        bindings.action("auction:buy", this::buy);
        bindings.action("auction:bid", this::bid);
        bindings.action("auction:claim", this::claim);
        bindings.action("auction:mine", this::mine);
        bindings.action("auction:mailbox", ctx -> openMailbox(ctx.player()));
        bindings.action("auction:cancel", this::cancel);
        bindings.action("auction:watch", this::watch);
        bindings.action("auction:unwatch", this::unwatch);
        bindings.action("auction:search", ctx -> askForASearch(ctx.player()));

        bindings.condition(
                "has-previous",
                (ctx, args) -> page(ctx).map(seen -> seen.page() > 0).orElse(false));
        bindings.condition(
                "has-next",
                (ctx, args) -> page(ctx)
                        .map(seen -> seen.page() + 1 < seen.pageCount())
                        .orElse(false));
        bindings.condition(
                "shelf-empty",
                (ctx, args) -> page(ctx).map(seen -> seen.totalCount() == 0).orElse(true));
        bindings.condition("listing-is-auction", (ctx, args) -> is(ctx, ListingKind.BIDDING));
        bindings.condition("listing-is-fixed", (ctx, args) -> is(ctx, ListingKind.FIXED_PRICE));
        bindings.condition(
                "has-bid",
                (ctx, args) -> selection(ctx)
                        .map(selected ->
                                !selected.values().getOrDefault("leader", "").isEmpty())
                        .orElse(false));
        bindings.condition(
                "i-lead",
                (ctx, args) -> selection(ctx)
                        .map(selected -> selected.values()
                                .getOrDefault("leader-id", "")
                                .equals(ctx.viewer().getUniqueId().toString()))
                        .orElse(false));
        bindings.condition(
                "listing-is-retail",
                (ctx, args) -> selection(ctx)
                        .map(selected -> selected.listing().retail())
                        .orElse(false));
        bindings.condition(
                "mailbox-empty",
                (ctx, args) -> subject(ctx, Holding.class)
                        .map(held -> held.rows().isEmpty())
                        .orElse(true));
        bindings.condition(
                "history-empty",
                (ctx, args) -> subject(ctx, Sales.class)
                        .map(sales -> sales.rows().isEmpty())
                        .orElse(true));
        bindings.condition(
                "mine-empty",
                (ctx, args) -> subject(ctx, Mine.class)
                        .map(mine -> mine.rows().isEmpty())
                        .orElse(true));
        bindings.condition(
                "watch-empty",
                (ctx, args) -> subject(ctx, Watching.class)
                        .map(watching -> watching.rows().isEmpty())
                        .orElse(true));
        bindings.condition(
                "is-mine",
                (ctx, args) -> selection(ctx)
                        .map(selected -> isSeller(ctx.viewer(), selected.listing()))
                        .orElse(false));

        bindings.pagedList(SHELF_LIST, this::shelf);
        bindings.list(
                SELECTED_LIST,
                ctx -> selection(ctx)
                        .map(selected -> List.of(AuctionRow.of(selected.icon(), selected.values())))
                        .orElseGet(List::of));

        bindings.list(
                MAILBOX_LIST,
                ctx -> subject(ctx, Holding.class).map(Holding::rows).orElseGet(List::of));
        bindings.list(CATEGORIES_LIST, ctx -> tabs());
        bindings.list(
                HISTORY_LIST, ctx -> subject(ctx, Sales.class).map(Sales::rows).orElseGet(List::of));
        bindings.list(
                WATCHES_LIST,
                ctx -> subject(ctx, Watching.class).map(Watching::rows).orElseGet(List::of));
        bindings.list(MINE_LIST, ctx -> under(ctx, Tab.LISTINGS));
        bindings.list(BIDS_LIST, ctx -> under(ctx, Tab.BIDS));
        bindings.list(ORDERS_LIST, ctx -> under(ctx, Tab.ORDERS));
        bindings.action(BACK_TO_HOUSE, ctx -> openHouse(ctx.player()));
    }

    private static final String BACK_TO_HOUSE = "auction:house";

    public void openHouse(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        show(viewer, HOUSE, new Browsing(HOUSE, Shelf.Query.everything(Shelf.Sort.NEWEST), Map.of()));
    }

    public void openHistory(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, viewer, codec);
        if (hand.isEmpty()) {
            reports.send(viewer, answers.forEmptyHand());
            return;
        }
        ListedItem item = hand.get().describe();
        scheduler.async(() -> {
            Sales sales = new Sales(item.plainName(), drawn(sold(item, Instant.now())));
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                show(viewer, HISTORY, sales);
            });
        });
    }

    List<Held> sold(ListedItem item, Instant now) {
        List<Held> rows = new ArrayList<>();
        for (PricePoint point : books.history().of(item.identity().enchanted(), historySize())) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("item", ItemNames.readable(point.material()));
            values.put("each", money.of(point.perUnit()));
            values.put("price", money.of(point.total()));
            values.put("units", String.valueOf(point.units()));
            values.put("time", Durations.format(since(point.happenedAt(), now)));
            rows.add(Held.wanted(values, point.material()));
        }
        return rows;
    }

    int historySize() {
        return menus.registeredSpec(HISTORY).map(Specs::listSlots).orElse(45);
    }

    public void openProfile(Player viewer, String name) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(name, "name");
        scheduler.async(() -> {
            Optional<UUID> who = books.players().byName(name.trim());
            if (who.isEmpty()) {
                scheduler.entity(viewer, () -> reports.send(viewer, answers.forUnknownPlayer(name.trim())));
                return;
            }
            Map<String, String> facts = profile(who.get(), name.trim());
            Browsing browsing = new Browsing(
                    PROFILE, Shelf.Query.everything(Shelf.Sort.NEWEST).soldBy(who.get()), facts);
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                show(viewer, PROFILE, browsing);
            });
        });
    }

    Map<String, String> profile(UUID player, String name) {
        PlayerTotals.Totals totals = books.totals().of(player);
        Map<String, String> facts = new LinkedHashMap<>();
        facts.put("who", books.players().nameOf(player).orElse(name));
        facts.put("sales", String.valueOf(totals.sales()));
        facts.put("earned", earned(totals));
        return facts;
    }

    private String earned(PlayerTotals.Totals totals) {
        List<String> written = new ArrayList<>();
        for (Money amount : totals.earned().values()) {
            written.add(money.of(amount));
        }
        return String.join(", ", written);
    }

    public void askForASearch(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.entity(viewer, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            viewer.closeInventory();
            asking.ask(viewer, answers.forSearchQuestion(asking.stopWord()), text -> openSearch(viewer, text));
        });
    }

    public void openSearch(Player viewer, String text) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(text, "text");
        show(
                viewer,
                SEARCH,
                new Browsing(SEARCH, Shelf.Query.everything(Shelf.Sort.NEWEST).matching(text), Map.of()));
    }

    public void openWatches(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> {
            Watching watching = new Watching(waiting(viewer.getUniqueId(), Instant.now()));
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                show(viewer, WATCH, watching);
            });
        });
    }

    List<AuctionRow> waiting(UUID viewer, Instant now) {
        List<AuctionRow> rows = new ArrayList<>();
        for (Watch watch : books.watches().of(viewer)) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("id", watch.id().toString());
            values.put("item", watch.itemName());
            values.put("match", watch.strictness().name().toLowerCase(Locale.ROOT));
            values.put("time", Durations.format(since(watch.createdAt(), now)));
            rows.add(AuctionRow.of(values));
        }
        return List.copyOf(rows);
    }

    private void watch(MenuActionContext ctx) {
        Player viewer = ctx.player();
        MatchStrictness level = strictness(ctx.arg());
        Optional<BukkitHand> hand = BukkitHand.of(scheduler, viewer, codec);
        if (hand.isEmpty()) {
            reports.send(viewer, answers.forEmptyHand());
            return;
        }
        ListedItem item = hand.get().describe();
        scheduler.async(() -> {
            WatchItem.Outcome outcome =
                    moves.watch().run(viewer.getUniqueId(), viewer.getName(), item, level, Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forWatch(outcome));
                openWatches(viewer);
            });
        });
    }

    private void unwatch(MenuActionContext ctx) {
        Player viewer = ctx.player();
        WatchId id;
        try {
            id = WatchId.parse(idOf(ctx).trim());
        } catch (IllegalArgumentException notAnId) {
            reports.send(viewer, answers.forBadId());
            return;
        }
        scheduler.async(() -> {
            ForgetWatch.Outcome outcome = moves.forget().run(id, viewer.getUniqueId());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forForgetting(outcome));
                openWatches(viewer);
            });
        });
    }

    private static MatchStrictness strictness(String written) {
        String asked = written.trim().toUpperCase(Locale.ROOT);
        for (MatchStrictness level : MatchStrictness.values()) {
            if (level.name().equals(asked)) {
                return level;
            }
        }
        return MatchStrictness.MATERIAL;
    }

    public void openMailbox(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        scheduler.async(() -> {
            Holding holding = new Holding(rows(waiting(viewer.getUniqueId())));
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                show(viewer, MAILBOX, holding);
            });
        });
    }

    public void open(Player viewer, String menu) {
        show(Objects.requireNonNull(viewer, "viewer"), Objects.requireNonNull(menu, "menu"), null);
    }

    private void show(Player viewer, String menu, @Nullable Object about) {
        if (menus.registeredSpec(menu).isEmpty()) {
            reports.send(viewer, answers.forMissingMenu(menu));
            return;
        }
        menus.open(viewer, menu, about);
    }

    int pageSize() {
        return menus.registeredSpec(HOUSE).map(Specs::listSlots).orElse(45);
    }

    private static <T> Optional<T> subject(MenuContext ctx, Class<T> kind) {
        return ctx.subjectRaw().filter(kind::isInstance).map(kind::cast);
    }

    private static Optional<Selected> selection(MenuContext ctx) {
        return subject(ctx, Selected.class);
    }

    private static Optional<PagedListView> page(MenuContext ctx) {
        return Optional.ofNullable(ctx.pagedViews().get(SHELF_LIST));
    }

    private static String idOf(MenuActionContext ctx) {
        Object row = ctx.context().entry().orElse(null);
        return row instanceof AuctionRow clicked ? clicked.values().getOrDefault("id", "") : "";
    }

    private static boolean is(MenuContext ctx, ListingKind kind) {
        return selection(ctx).map(selected -> selected.listing().kind() == kind).orElse(false);
    }

    private static boolean isSeller(Player viewer, Listing listing) {
        return listing.seller() instanceof Seller.Player seller && seller.id().equals(viewer.getUniqueId());
    }

    private PagedResult<AuctionRow> shelf(MenuContext ctx, PageRequest request) {
        Browsing browsing = subject(ctx, Browsing.class)
                .orElseGet(() -> new Browsing(HOUSE, Shelf.Query.everything(Shelf.Sort.NEWEST), Map.of()));
        Shelf.Query query = ordered(browsing.query(), request.sort());
        Fetched fetched = fetch(query, request.page(), request.size());
        Shelf.Page page = fetched.page();
        browsing.answered(page.number(), page.pages(), page.total(), query.sort());
        return PagedResult.of(drawn(fetched, Instant.now()), page.total());
    }

    private static Shelf.Query ordered(Shelf.Query query, String named) {
        Shelf.Sort sort = sort(named);
        if (sort == null || sort == query.sort()) {
            return query;
        }
        if ((sort == Shelf.Sort.PRICE_LOW || sort == Shelf.Sort.PRICE_HIGH) && query.currency() == null) {
            return query;
        }
        return query.sortedBy(sort);
    }

    private void sortBy(MenuActionContext ctx) {
        ListControlSyntax.SortDirection direction =
                ListControlSyntax.SortDirection.fromToken(ctx.arg()).orElse(ListControlSyntax.SortDirection.NEXT);
        ctx.control().sortList(SHELF_LIST, direction);
    }

    private void openTabs(MenuActionContext ctx) {
        show(ctx.player(), CATEGORY, subject(ctx.context(), Browsing.class).orElse(null));
    }

    private void inCategory(MenuActionContext ctx) {
        String asked = ctx.arg().isBlank() ? idOf(ctx) : ctx.arg();
        Browsing from = subject(ctx.context(), Browsing.class)
                .orElseGet(() -> new Browsing(HOUSE, Shelf.Query.everything(Shelf.Sort.NEWEST), Map.of()));
        Shelf.Query query = from.query();
        Shelf.Query moved = asked.isBlank() || "all".equalsIgnoreCase(asked.trim())
                ? new Shelf.Query(null, query.text(), query.material(), query.seller(), query.currency(), query.sort())
                : query.in(new CategoryId(asked.trim()));
        show(ctx.player(), from.menu(), new Browsing(from.menu(), moved, from.about()));
    }

    private void select(MenuActionContext ctx) {
        Player viewer = ctx.player();
        Optional<ListingId> id = listingId(idOf(ctx));
        if (id.isEmpty()) {
            reports.send(viewer, answers.forBadId());
            return;
        }
        Browsing from = subject(ctx.context(), Browsing.class).orElse(null);
        scheduler.async(() -> {
            Optional<Found> found = read(id.get(), Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                if (found.isEmpty()) {
                    reports.send(viewer, answers.forPurchase(new BuyListing.Outcome.Gone()));
                    return;
                }
                show(viewer, LISTING, selected(found.get(), from));
            });
        });
    }

    private void buy(MenuActionContext ctx) {
        Player viewer = ctx.player();
        Optional<Selected> selected = selection(ctx.context());
        if (selected.isEmpty()) {
            reports.send(viewer, answers.forNoListingNamed());
            return;
        }
        Listing listing = selected.get().listing();
        Browsing from = selected.get().from();
        int wanted = wanted(ctx.arg(), listing);
        scheduler.async(() -> {
            BuyListing.Outcome outcome =
                    moves.buy().run(viewer.getUniqueId(), viewer.getName(), listing.id(), wanted, Instant.now());
            boolean handedOver = moves.claim().handOver(outcome, viewer.getUniqueId(), Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forPurchase(outcome, handedOver));
                if (from == null) {
                    openHouse(viewer);
                } else {
                    show(viewer, from.menu(), from.again());
                }
            });
        });
    }

    private void bid(MenuActionContext ctx) {
        Player viewer = ctx.player();
        Optional<Selected> selected = selection(ctx.context());
        if (selected.isEmpty()) {
            reports.send(viewer, answers.forNoListingNamed());
            return;
        }
        Listing listing = selected.get().listing();
        Money offer = selected.get().nextBid();
        Browsing from = selected.get().from();
        scheduler.async(() -> {
            Instant now = Instant.now();
            PlaceBid.Outcome outcome =
                    moves.bid().run(listing.id(), viewer.getUniqueId(), viewer.getName(), offer, now);
            Optional<Found> again = read(listing.id(), now);
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forBid(outcome, now));
                again.ifPresent(fresh -> show(viewer, LISTING, selected(fresh, from)));
            });
        });
    }

    private static int wanted(String written, Listing listing) {
        String asked = written.trim().toLowerCase(Locale.ROOT);
        if (asked.equals("one")) {
            return 1;
        }
        try {
            int number = Integer.parseInt(asked);
            return number > 0 ? Math.min(number, listing.remaining()) : listing.remaining();
        } catch (NumberFormatException notANumber) {
            return listing.remaining();
        }
    }

    private static Optional<ListingId> listingId(String written) {
        try {
            return Optional.of(ListingId.parse(written.trim()));
        } catch (IllegalArgumentException notAnId) {
            return Optional.empty();
        }
    }

    record Fetched(Shelf.Query query, Shelf.Page page, Map<ListingId, byte[]> items) {

        Fetched {
            items = Map.copyOf(items);
        }
    }

    Fetched fetch(Shelf.Query query, int page) {
        return fetch(query, page, pageSize());
    }

    Fetched fetch(Shelf.Query query, int page, int size) {
        Shelf.Page found = books.shelf().page(query, page, size);
        return new Fetched(
                query,
                found,
                books.listings()
                        .itemDataOf(found.rows().stream().map(Listing::id).toList()));
    }

    List<AuctionRow> drawn(Fetched fetched, Instant now) {
        List<AuctionRow> rows = new ArrayList<>();
        for (Listing listing : fetched.page().rows()) {
            rows.add(AuctionRow.of(icon(fetched.items().get(listing.id()), listing.remaining()), values(listing, now)));
        }
        return List.copyOf(rows);
    }

    record Found(Listing listing, Optional<byte[]> item, Money next, Map<String, String> values) {

        Found {
            values = Map.copyOf(values);
        }
    }

    Optional<Found> read(ListingId id, Instant now) {
        Optional<Listing> found = books.listings().byId(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        Listing listing = found.get();
        Optional<Bid> leader =
                listing.kind() == ListingKind.BIDDING ? books.bids().leaderOf(id) : Optional.empty();
        Money next = leader.map(bid -> bid.amount()
                        .plus(books.rules().bidStep(listing.unitPrice().currency())))
                .orElse(listing.unitPrice());
        Map<String, String> values = new LinkedHashMap<>(values(listing, now));
        values.put("next", money.of(next));
        values.put("leader", leader.map(Bid::bidderName).orElse(""));
        values.put("leader-id", leader.map(bid -> bid.bidder().toString()).orElse(""));
        values.put("leading", leader.map(bid -> money.of(bid.amount())).orElse(money.of(listing.unitPrice())));
        return Optional.of(new Found(listing, books.listings().itemDataOf(id), next, values));
    }

    Selected selected(Found found) {
        return selected(found, null);
    }

    Selected selected(Found found, @Nullable Browsing from) {
        return new Selected(
                found.listing(),
                icon(found.item().orElse(null), found.listing().remaining()),
                found.next(),
                found.values(),
                from);
    }

    record Waiting(MailboxEntry entry, Optional<byte[]> item) {

        Waiting {
            Objects.requireNonNull(entry, "entry");
            Objects.requireNonNull(item, "item");
        }
    }

    List<Waiting> waiting(UUID owner) {
        List<MailboxEntry> rows = books.mailbox().visibleOf(owner);
        Map<MailboxId, byte[]> items =
                books.mailbox().itemDataOf(rows.stream().map(MailboxEntry::id).toList());
        List<Waiting> waiting = new ArrayList<>();
        for (MailboxEntry entry : rows) {
            waiting.add(new Waiting(entry, Optional.ofNullable(items.get(entry.id()))));
        }
        return List.copyOf(waiting);
    }

    List<AuctionRow> rows(List<Waiting> waiting) {
        List<AuctionRow> rows = new ArrayList<>();
        for (Waiting one : waiting) {
            MailboxEntry entry = one.entry();
            Map<String, String> values = new LinkedHashMap<>();
            values.put("id", entry.id().toString());
            values.put("reason", entry.reason().name().toLowerCase(Locale.ROOT));
            values.put("units", String.valueOf(entry.units()));
            values.put("amount", entry.amount().map(money::of).orElse(""));
            values.put("holding", entry.amount().map(money::of).orElse(String.valueOf(entry.units())));
            rows.add(AuctionRow.of(icon(one.item().orElse(null), entry.units()), values));
        }
        return List.copyOf(rows);
    }

    private void claim(MenuActionContext ctx) {
        Player viewer = ctx.player();
        MailboxId id;
        try {
            id = MailboxId.parse(idOf(ctx).trim());
        } catch (IllegalArgumentException notAnId) {
            reports.send(viewer, answers.forBadId());
            return;
        }
        scheduler.async(() -> {
            ClaimFromMailbox.Outcome outcome = moves.claim().run(id, viewer.getUniqueId(), Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forClaim(outcome));
                openMailbox(viewer);
            });
        });
    }

    List<AuctionRow> tabs() {
        List<AuctionRow> rows = new ArrayList<>();
        for (ConfiguredCategories.Category category : books.categories().get().ordered()) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("id", category.id().value());
            values.put("name", category.name());
            rows.add(AuctionRow.of(stack(category.icon()), values));
        }
        return List.copyOf(rows);
    }

    public void openMine(Player viewer, Tab tab) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(tab, "tab");
        scheduler.async(() -> {
            Mine mine = new Mine(tab, rows(owned(viewer.getUniqueId(), tab, Instant.now())));
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                show(viewer, menuOf(tab), mine);
            });
        });
    }

    private static List<AuctionRow> under(MenuContext ctx, Tab tab) {
        return subject(ctx, Mine.class)
                .filter(mine -> mine.tab() == tab)
                .map(Mine::rows)
                .orElseGet(List::of);
    }

    private void mine(MenuActionContext ctx) {
        Tab tab = tab(ctx.arg());
        if (tab == null) {
            return;
        }
        openMine(ctx.player(), tab);
    }

    private static @Nullable Tab tab(String written) {
        String asked = written.trim().toUpperCase(Locale.ROOT);
        for (Tab tab : Tab.values()) {
            if (tab.name().equals(asked)) {
                return tab;
            }
        }
        return null;
    }

    private static String menuOf(Tab tab) {
        return switch (tab) {
            case LISTINGS -> MINE;
            case BIDS -> BIDS;
            case ORDERS -> ORDERS;
        };
    }

    private void cancel(MenuActionContext ctx) {
        Player viewer = ctx.player();
        String id = idOf(ctx).trim();
        Tab tab = subject(ctx.context(), Mine.class).map(Mine::tab).orElse(Tab.LISTINGS);
        switch (tab) {
            case LISTINGS -> cancelListing(viewer, id);
            case ORDERS -> cancelOrder(viewer, id);
            case BIDS -> reports.send(viewer, answers.forStandingBid());
        }
    }

    private void cancelListing(Player viewer, String written) {
        Optional<ListingId> id = listingId(written);
        if (id.isEmpty()) {
            reports.send(viewer, answers.forBadId());
            return;
        }
        scheduler.async(() -> {
            EndListing.Outcome outcome = moves.end().cancel(id.get(), viewer.getUniqueId(), Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forEnding(outcome));
                openMine(viewer, Tab.LISTINGS);
            });
        });
    }

    private void cancelOrder(Player viewer, String written) {
        OrderId id;
        try {
            id = OrderId.parse(written);
        } catch (IllegalArgumentException notAnId) {
            reports.send(viewer, answers.forBadId());
            return;
        }
        scheduler.async(() -> {
            CancelBuyOrder.Outcome outcome = moves.cancelOrder().cancel(id, viewer.getUniqueId(), Instant.now());
            scheduler.entity(viewer, () -> {
                if (!viewer.isOnline()) {
                    return;
                }
                reports.send(viewer, answers.forOrderEnding(outcome));
                openMine(viewer, Tab.ORDERS);
            });
        });
    }

    record Held(Map<String, String> values, Optional<byte[]> item, Optional<String> material) {

        Held {
            values = Map.copyOf(values);
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(material, "material");
        }

        static Held listed(Map<String, String> values, byte @Nullable [] item) {
            return new Held(values, Optional.ofNullable(item), Optional.empty());
        }

        static Held wanted(Map<String, String> values, String material) {
            return new Held(values, Optional.empty(), Optional.of(material));
        }
    }

    record Owned(Tab tab, List<Held> rows) {

        Owned {
            Objects.requireNonNull(tab, "tab");
            rows = List.copyOf(rows);
        }
    }

    Owned owned(UUID owner, Tab tab, Instant now) {
        return new Owned(
                tab,
                switch (tab) {
                    case LISTINGS -> onTheShelf(owner, now);
                    case BIDS -> leading(owner, now);
                    case ORDERS -> standing(owner, now);
                });
    }

    private List<Held> onTheShelf(UUID owner, Instant now) {
        List<Listing> listings = books.listings().activeOf(owner);
        Map<ListingId, byte[]> items =
                books.listings().itemDataOf(listings.stream().map(Listing::id).toList());
        List<Held> rows = new ArrayList<>();
        for (Listing listing : listings) {
            rows.add(Held.listed(values(listing, now), items.get(listing.id())));
        }
        return rows;
    }

    private List<Held> leading(UUID owner, Instant now) {
        record Standing(Listing listing, Money offer) {}

        List<Standing> standing = new ArrayList<>();
        for (Bid bid : books.bids().leadingOf(owner)) {
            books.listings()
                    .byId(bid.listing())
                    .ifPresent(listing -> standing.add(new Standing(listing, bid.amount())));
        }
        Map<ListingId, byte[]> items = books.listings()
                .itemDataOf(standing.stream().map(one -> one.listing().id()).toList());
        List<Held> rows = new ArrayList<>();
        for (Standing one : standing) {
            Map<String, String> values = new LinkedHashMap<>(values(one.listing(), now));
            values.put("bid", money.of(one.offer()));
            rows.add(Held.listed(values, items.get(one.listing().id())));
        }
        return rows;
    }

    private List<Held> standing(UUID owner, Instant now) {
        List<Held> rows = new ArrayList<>();
        for (BuyOrder order : books.orders().openOf(owner)) {
            Map<String, String> values = new LinkedHashMap<>();
            values.put("id", order.id().toString());
            values.put("item", ItemNames.readable(order.wanted().material()));
            values.put("match", order.strictness().name().toLowerCase(Locale.ROOT));
            values.put("amount", String.valueOf(order.amount()));
            values.put("left", String.valueOf(order.remaining()));
            values.put("each", money.of(order.unitPrice()));
            values.put("price", money.of(order.escrowLeft()));
            values.put("time", Durations.format(remaining(order.expiresAt(), now)));
            rows.add(Held.wanted(values, order.wanted().material()));
        }
        return rows;
    }

    List<AuctionRow> rows(Owned owned) {
        return drawn(owned.rows());
    }

    List<AuctionRow> drawn(List<Held> held) {
        List<AuctionRow> rows = new ArrayList<>();
        for (Held one : held) {
            ItemStack icon = icon(one.item().orElse(null), countOf(one.values()));
            if (icon == null && one.material().isPresent()) {
                icon = stack(one.material().get());
            }
            rows.add(AuctionRow.of(icon, one.values()));
        }
        return List.copyOf(rows);
    }

    private static @Nullable ItemStack stack(String material) {
        Material found = Material.matchMaterial(material);
        return found == null || found.isAir() ? null : new ItemStack(found);
    }

    private static int countOf(Map<String, String> values) {
        for (String name : List.of("left", "units")) {
            String written = values.get(name);
            if (written != null && written.matches("\\d{1,9}")) {
                return Integer.parseInt(written);
            }
        }
        return 1;
    }

    private @Nullable ItemStack icon(byte @Nullable [] data, int left) {
        if (data == null || data.length == 0) {
            return null;
        }
        try {
            ItemStack drawn = codec.decode(data);
            lines.applyTo(drawn);
            drawn.setAmount(Math.max(1, Math.min(left, drawn.getMaxStackSize())));
            return drawn;
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    private Map<String, String> values(Listing listing, Instant now) {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("id", listing.id().toString());
        values.put("seller", listing.seller().displayName());
        values.put("kind", listing.kind().name().toLowerCase(Locale.ROOT));
        values.put("item", listing.item().plainName());
        values.put("category", listing.item().category().value());
        values.put("amount", String.valueOf(listing.amount()));
        values.put("left", String.valueOf(listing.remaining()));
        values.put("each", money.of(listing.unitPrice()));
        values.put("price", money.of(listing.priceOfRest()));
        values.put("time", left(listing, now));
        if (listing.kind() == ListingKind.BIDDING) {
            values.put("each", "");
            values.put("price", "");
            values.put(
                    "leading",
                    books.bids()
                            .leaderOf(listing.id())
                            .map(bid -> money.of(bid.amount()))
                            .orElse(money.of(listing.unitPrice())));
        }
        return values;
    }

    private static String left(Listing listing, Instant now) {
        return Durations.format(remaining(listing.expiresAt(), now));
    }

    private static Duration since(Instant moment, Instant now) {
        return remaining(now, moment);
    }

    private static Duration remaining(Instant until, Instant now) {
        Duration left = Duration.between(now, until);
        return left.isNegative() ? Duration.ZERO : left;
    }

    private static Shelf.@Nullable Sort sort(String named) {
        String asked = named.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (Shelf.Sort sort : Shelf.Sort.values()) {
            if (sort.name().equals(asked)) {
                return sort;
            }
        }
        return null;
    }
}
