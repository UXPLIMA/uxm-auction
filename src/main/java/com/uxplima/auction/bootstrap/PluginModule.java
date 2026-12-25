package com.uxplima.auction.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.auction.adapter.inbound.answer.Answers;
import com.uxplima.auction.adapter.inbound.answer.ConfiguredMoments;
import com.uxplima.auction.adapter.inbound.answer.Reports;
import com.uxplima.auction.adapter.inbound.command.AdminCommand;
import com.uxplima.auction.adapter.inbound.command.HouseCommand;
import com.uxplima.auction.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.auction.adapter.inbound.command.PlayerSuggestions;
import com.uxplima.auction.adapter.inbound.gui.AdminMenus;
import com.uxplima.auction.adapter.inbound.gui.AuctionIcons;
import com.uxplima.auction.adapter.inbound.gui.AuctionTokens;
import com.uxplima.auction.adapter.inbound.gui.HouseMenus;
import com.uxplima.auction.adapter.inbound.gui.MenuFolder;
import com.uxplima.auction.adapter.inbound.gui.SellMenus;
import com.uxplima.auction.adapter.inbound.gui.Tickets;
import com.uxplima.auction.adapter.inbound.listener.ChatQuestions;
import com.uxplima.auction.adapter.inbound.listener.HouseListeners;
import com.uxplima.auction.adapter.inbound.listener.LanguageListener;
import com.uxplima.auction.adapter.inbound.listener.Questions;
import com.uxplima.auction.adapter.inbound.placeholder.HouseNumbers;
import com.uxplima.auction.adapter.inbound.placeholder.PlaceholderAnswers;
import com.uxplima.auction.adapter.outbound.BukkitPermissions;
import com.uxplima.auction.adapter.outbound.PluginHealth;
import com.uxplima.auction.adapter.outbound.PluginSettings;
import com.uxplima.auction.adapter.outbound.config.ConfiguredAsking;
import com.uxplima.auction.adapter.outbound.config.ConfiguredCategories;
import com.uxplima.auction.adapter.outbound.config.ConfiguredDatabase;
import com.uxplima.auction.adapter.outbound.config.ConfiguredItemLines;
import com.uxplima.auction.adapter.outbound.config.ConfiguredNetwork;
import com.uxplima.auction.adapter.outbound.config.ConfiguredNotices;
import com.uxplima.auction.adapter.outbound.config.ConfiguredPlaceholders;
import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.adapter.outbound.item.BukkitDelivery;
import com.uxplima.auction.adapter.outbound.item.ClientLines;
import com.uxplima.auction.adapter.outbound.item.ItemCodec;
import com.uxplima.auction.adapter.outbound.network.LettuceWire;
import com.uxplima.auction.adapter.outbound.network.NetworkSettings;
import com.uxplima.auction.adapter.outbound.network.NoNetwork;
import com.uxplima.auction.adapter.outbound.network.RedisNetwork;
import com.uxplima.auction.adapter.outbound.network.SqlNetwork;
import com.uxplima.auction.adapter.outbound.notice.BukkitApprovals;
import com.uxplima.auction.adapter.outbound.notice.BukkitNotices;
import com.uxplima.auction.adapter.outbound.notice.BukkitWhispers;
import com.uxplima.auction.adapter.outbound.notice.DiscordNotices;
import com.uxplima.auction.adapter.outbound.notice.Post;
import com.uxplima.auction.adapter.outbound.region.ServerPlayers;
import com.uxplima.auction.adapter.outbound.store.AuctionDatabase;
import com.uxplima.auction.adapter.outbound.store.LoggingMailbox;
import com.uxplima.auction.adapter.outbound.store.RecordingSales;
import com.uxplima.auction.adapter.outbound.store.SqlBidLedger;
import com.uxplima.auction.adapter.outbound.store.SqlEscrowLedger;
import com.uxplima.auction.adapter.outbound.store.SqlHouseFacts;
import com.uxplima.auction.adapter.outbound.store.SqlHouseLock;
import com.uxplima.auction.adapter.outbound.store.SqlHousekeeping;
import com.uxplima.auction.adapter.outbound.store.SqlListingCloser;
import com.uxplima.auction.adapter.outbound.store.SqlListingRepository;
import com.uxplima.auction.adapter.outbound.store.SqlMailbox;
import com.uxplima.auction.adapter.outbound.store.SqlOrderBook;
import com.uxplima.auction.adapter.outbound.store.SqlPlayerTotals;
import com.uxplima.auction.adapter.outbound.store.SqlPriceHistory;
import com.uxplima.auction.adapter.outbound.store.SqlSaleLedger;
import com.uxplima.auction.adapter.outbound.store.SqlShelf;
import com.uxplima.auction.adapter.outbound.store.SqlTransactionLog;
import com.uxplima.auction.adapter.outbound.store.SqlWatchlist;
import com.uxplima.auction.adapter.outbound.store.TellingListings;
import com.uxplima.auction.adapter.outbound.store.TellingSales;
import com.uxplima.auction.adapter.outbound.store.TellingWatchers;
import com.uxplima.auction.application.BuyListing;
import com.uxplima.auction.application.CancelBuyOrder;
import com.uxplima.auction.application.ClaimFromMailbox;
import com.uxplima.auction.application.CloseAuction;
import com.uxplima.auction.application.CreateBuyOrder;
import com.uxplima.auction.application.CreateListing;
import com.uxplima.auction.application.EndListing;
import com.uxplima.auction.application.ExpireListings;
import com.uxplima.auction.application.ExpireOrders;
import com.uxplima.auction.application.FillBuyOrder;
import com.uxplima.auction.application.ForgetWatch;
import com.uxplima.auction.application.MatchOrders;
import com.uxplima.auction.application.Payout;
import com.uxplima.auction.application.PlaceBid;
import com.uxplima.auction.application.RecoverHalfSales;
import com.uxplima.auction.application.RepriceListing;
import com.uxplima.auction.application.RestoreItem;
import com.uxplima.auction.application.ReturnEverything;
import com.uxplima.auction.application.WatchItem;
import com.uxplima.auction.application.message.Keys;
import com.uxplima.auction.application.port.Approvals;
import com.uxplima.auction.application.port.FeeSchedule;
import com.uxplima.auction.application.port.HouseBus;
import com.uxplima.auction.application.port.HouseFacts;
import com.uxplima.auction.application.port.HouseRules;
import com.uxplima.auction.application.port.ItemDelivery;
import com.uxplima.auction.application.port.ListingRepository;
import com.uxplima.auction.application.port.Mailbox;
import com.uxplima.auction.application.port.Notices;
import com.uxplima.auction.application.port.PlayerTotals;
import com.uxplima.auction.application.port.PriceHistory;
import com.uxplima.auction.application.port.SaleLedger;
import com.uxplima.auction.application.port.Whispers;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.Currencies;
import com.uxplima.uxmlib.condition.currency.Currency;
import com.uxplima.uxmlib.condition.currency.CurrencyBuilder;
import com.uxplima.uxmlib.condition.currency.CurrencyFile;
import com.uxplima.uxmlib.condition.currency.CurrencyRegistry;
import com.uxplima.uxmlib.condition.currency.CurrencyWallet;
import com.uxplima.uxmlib.condition.currency.Items;
import com.uxplima.uxmlib.condition.currency.KnownPlayers;
import com.uxplima.uxmlib.condition.currency.MoneyText;
import com.uxplima.uxmlib.condition.currency.ServerConsole;
import com.uxplima.uxmlib.condition.currency.ServerPlaceholderReader;
import com.uxplima.uxmlib.condition.wallet.ServerEconomyProviders;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.PlaceholderApi;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.providers.IconProviderRegistry;
import com.uxplima.uxmlib.menu.providers.IconProviders;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.scheduler.OnlinePlayers;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.LocaleSource;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final String[] SHIPPED_MENUS = {
        "house",
        "listing",
        "mailbox",
        "mine",
        "bids",
        "orders",
        "category",
        "search",
        "profile",
        "history",
        "sell",
        "order-create",
        "watch",
        "admin/log"
    };

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable LanguageResolver resolver;

    private @Nullable Languages languages;

    private com.uxplima.uxmlib.scheduler.@Nullable TaskHandle saveTask;

    private static final java.time.Duration SAVE_PERIOD = java.time.Duration.ofMinutes(5L);
    private static final String THEME_FOLDER = "uxmTheme";

    private @Nullable MenuListener menuClicks;

    private @Nullable MenuFolder menuFolder;

    private @Nullable AuctionDatabase database;

    private @Nullable HouseBus bus;

    private @Nullable Runnable unpublish;

    private final List<TaskHandle> timers = new ArrayList<>();

    private volatile ConfiguredCategories categories;

    private @Nullable ClientLines clientLines;

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"), new BukkitPermissions());
        this.categories = readCategories(null);
    }

    void wire() {
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        Scheduler scheduler = new PaperScheduler(plugin);
        this.languages = readLanguages();
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver languageResolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);
        this.resolver = languageResolver;
        LanguageChoices languageChoices = new LanguageChoices(
                this::foundLocales, languageResolver, settings.current().language());

        Messages messages = buildMessages(languageResolver);
        this.messages = messages;
        settings.afterReload(this::reloadFiles);

        Path dataFolder = plugin.getDataFolder().toPath();
        HoconConfig mainFile = HoconConfig.load(dataFolder.resolve("config.conf"));
        AuctionDatabase opened = AuctionDatabase.open(ConfiguredDatabase.read(mainFile), dataFolder);
        this.database = opened;

        HouseBus channel = openTheChannel(scheduler, opened, ConfiguredNetwork.read(mainFile));
        this.bus = channel;

        HoconConfig currencyFile = HoconConfig.load(dataFolder.resolve("currencies.conf"));
        MoneyWords money = new MoneyWords(
                MoneyText.read(currencyFile),
                messages,
                () -> settings.current().language().defaultLocale());
        OnlinePlayers players = OnlinePlayers.ofServer();
        KnownPlayers known = new ServerPlayers();
        List<Currency> built = CurrencyBuilder.build(
                CurrencyFile.read(currencyFile, plugin.getName()),
                Items.ofServer(),
                players,
                scheduler,
                new ServerEconomyProviders(logger()),
                new ServerPlaceholderReader(scheduler),
                new ServerConsole(scheduler),
                known,
                logger());
        sayWhatTheHousePricesIn(built);
        Currencies currencies = new CurrencyRegistry(built);

        ItemCodec codec = new ItemCodec(() -> categories);
        ItemDelivery delivery = new BukkitDelivery(scheduler, players, codec);

        HouseRules rules = settings.rules();
        FeeSchedule fees = settings.fees();
        SqlHouseLock lock = new SqlHouseLock(
                opened.database(), opened.tables(), channel, settings.current().lockedAtStart());

        ConfiguredNotices told = ConfiguredNotices.read(mainFile);
        boolean events = mainFile.getBoolean("events.enabled", true);
        boolean history = mainFile.getBoolean("history.enabled", true);
        Duration keepPrices = Durations.parse(mainFile.getString("history.keep-for", "30d"));
        SqlPriceHistory prices = new SqlPriceHistory(opened.database(), opened.tables());
        List<Notices> ways = new ArrayList<>();
        if (told.isOn()) {
            ways.add(new DiscordNotices(
                    Post.overHttp(told.timeout(), logger()), scheduler::async, money, told.lines(), told.floors()));
        }
        if (events) {
            ways.add(new BukkitNotices(BukkitNotices.ofServer(), scheduler::global));
        }
        if (history) {
            ways.add(new RecordingSales(prices, Instant::now));
        }
        Approvals asked = events
                ? new BukkitApprovals(BukkitApprovals.ofServer(), question -> askOnTheGlobalThread(scheduler, question))
                : Approvals.everything();
        Notices notices = ways.isEmpty() ? Notices.silent() : Notices.all(ways.toArray(new Notices[0]));
        boolean tells = !ways.isEmpty();

        SqlListingRepository shelf = new SqlListingRepository(opened.database(), opened.tables());
        ListingRepository listings = tells ? new TellingListings(shelf, notices) : shelf;
        SqlWatchlist watches = new SqlWatchlist(opened.database(), opened.tables());
        SqlTransactionLog log = new SqlTransactionLog(opened.database(), opened.tables());
        Mailbox mailbox = new LoggingMailbox(new SqlMailbox(opened.database(), opened.tables()), log);
        SqlOrderBook orders = new SqlOrderBook(opened.database(), opened.tables());
        SqlEscrowLedger escrow = new SqlEscrowLedger(opened.database(), opened.tables());
        SqlBidLedger bids = new SqlBidLedger(opened.database(), opened.tables());
        SqlSaleLedger written = new SqlSaleLedger(opened.database(), opened.tables());
        SaleLedger sales = tells ? new TellingSales(written, shelf, notices) : written;
        SqlListingCloser closer = new SqlListingCloser(opened.database(), opened.tables());
        SqlPlayerTotals totals = new SqlPlayerTotals(opened.database(), opened.tables());
        Payout payout = new Payout(currencies, fees, mailbox, totals, log);

        Answers answers = new Answers(money);
        Reports reports = new Reports(
                messages,
                new ConfiguredMoments(
                        plugin.getServer(), scheduler, messages, settings, new CurrencyWallet(currencies), styler()));
        Whispers whispers = new BukkitWhispers(BukkitWhispers.ofServer(), answers, reports);

        listings = new TellingWatchers(listings, watches, whispers, rules);

        EndListing ending = new EndListing(listings, closer, escrow, lock, rules);
        CancelBuyOrder cancelOrder = new CancelBuyOrder(orders, escrow, mailbox, currencies, lock);
        CloseAuction auctions =
                new CloseAuction(listings, bids, escrow, mailbox, currencies, payout, ending, notices, whispers);

        MatchOrders matcher = new MatchOrders(orders, sales, escrow, payout, currencies, rules);
        WatchItem watching = new WatchItem(watches, rules);
        ForgetWatch forgetting = new ForgetWatch(watches);

        HouseCommand.Uses uses = new HouseCommand.Uses(
                new CreateListing(listings, mailbox, currencies, lock, rules, fees, matcher::run, asked),
                ending,
                new RepriceListing(listings, mailbox, currencies, lock, rules, fees),
                new BuyListing(listings, sales, payout, currencies, fees, lock, rules, asked),
                new PlaceBid(listings, bids, escrow, mailbox, currencies, lock, rules, asked, whispers),
                new CreateBuyOrder(orders, escrow, mailbox, currencies, lock, rules),
                cancelOrder,
                new FillBuyOrder(orders, escrow, mailbox, currencies, lock, rules, payout),
                new ClaimFromMailbox(mailbox, delivery, currencies, lock));

        SqlHouseFacts facts = new SqlHouseFacts(opened.database(), opened.tables());
        HouseNumbers numbers =
                publishPlaceholders(scheduler, facts, totals, money, ConfiguredPlaceholders.read(mainFile));

        ConfiguredCommands commands = ConfiguredCommands.load(dataFolder.resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(languageChoices))
                .suggestions(PlayerSuggestions.KEY, new PlayerSuggestions(plugin.getServer()));

        Tickets tickets = new Tickets();
        MenuBindings bindings = new MenuBindings();
        IconProviderRegistry iconProviders = new IconProviderRegistry();
        iconProviders.register(new AuctionIcons());
        MenuRenderer menuRenderer = new MenuRenderer(
                new ItemRenderer(
                        new CatalogueWords(messages, styler()),
                        () -> styler().theme(),
                        bindings.placeholders(),
                        IconProviders.defaults().withRuntime(iconProviders)),
                bindings.conditions());
        Menus engine = Menus.builder(menuRenderer, scheduler, bindings.lists())
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(BedrockDetector.forServer(plugin.getServer()), BedrockScreen.forServer(plugin.getServer()))
                .pagedLists(bindings.pagedLists())
                .build();
        MenuBasics.register(bindings, engine);
        AuctionTokens.register(bindings, messages);
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        menuRenderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .pagedLists(bindings.pagedLists())
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;
        MenuFolder folder = new MenuFolder(new MenuFolder.Sink() {

            @Override
            public void put(String name, com.uxplima.uxmlib.menu.spec.MenuSpec spec) {
                engine.registerSpec(name, spec);
            }

            @Override
            public void drop(String name) {
                engine.unregisterSpec(name);
            }
        });
        this.menuFolder = folder;
        readMenus(folder);

        RestoreItem restore = new RestoreItem(log, mailbox);
        AdminMenus admin = new AdminMenus(
                bindings,
                engine,
                new AdminMenus.Books(log, known, codec),
                new AdminMenus.Moves(restore, notices),
                money,
                scheduler,
                answers,
                reports);

        if (commands.isEnabled(AdminCommand.KEY, "uxmauction")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            messages,
                            plugin.getPluginMeta().getVersion(),
                            channel,
                            lock,
                            facts,
                            money,
                            answers,
                            reports,
                            new AdminCommand.Uses(
                                    auctions,
                                    ending,
                                    cancelOrder,
                                    new ReturnEverything(listings, orders, auctions, ending, cancelOrder),
                                    restore,
                                    new SqlHousekeeping(opened.database(), opened.tables()),
                                    known,
                                    log,
                                    rules,
                                    notices),
                            admin::openLog,
                            scheduler,
                            this::healthChecks),
                    resolvers,
                    scheduler);
        }
        ConfiguredAsking asking = ConfiguredAsking.read(mainFile);
        ChatQuestions questions =
                new ChatQuestions(new Questions(asking.stopWord()), scheduler, asking.waitFor(), answers, reports);
        plugin.getServer().getPluginManager().registerEvents(questions, plugin);

        ClientLines clientLines = readClientLines(mainFile);
        this.clientLines = clientLines;

        HouseMenus menus = new HouseMenus(
                bindings,
                engine,
                new HouseMenus.Books(
                        new SqlShelf(opened.database(), opened.tables()),
                        listings,
                        bids,
                        orders,
                        mailbox,
                        rules,
                        totals,
                        known,
                        prices,
                        watches,
                        () -> categories),
                new HouseMenus.Moves(
                        uses.buy(), uses.bid(), uses.claim(), uses.end(), uses.cancelOrder(), watching, forgetting),
                codec,
                clientLines,
                money,
                scheduler,
                answers,
                reports,
                questions);
        plugin.getServer().getPluginManager().registerEvents(new HouseListeners(tickets), plugin);
        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(languageResolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());

        SellMenus desk = new SellMenus(
                bindings,
                engine,
                tickets,
                new SellMenus.Moves(uses.create(), uses.order()),
                currencies,
                rules,
                codec,
                money,
                scheduler,
                answers,
                reports,
                questions,
                menus::openHouse);

        reportMenuProblems(bindings, folder, engine);

        if (commands.isEnabled(HouseCommand.KEY, "auction")) {
            AnnotatedCommands.register(
                    plugin,
                    new HouseCommand(
                            uses,
                            new HouseCommand.Windows(
                                    menus::openHouse,
                                    menus::openMailbox,
                                    viewer -> menus.openMine(viewer, HouseMenus.Tab.LISTINGS),
                                    viewer -> menus.openMine(viewer, HouseMenus.Tab.BIDS),
                                    viewer -> menus.openMine(viewer, HouseMenus.Tab.ORDERS),
                                    menus::openHistory,
                                    menus::openWatches,
                                    desk::openSell,
                                    desk::openOrder,
                                    menus::openSearch,
                                    menus::openProfile),
                            listings,
                            currencies,
                            rules,
                            scheduler,
                            codec,
                            answers,
                            reports,
                            messages,
                            languageChoices,
                            () -> settings.current().language()),
                    resolvers,
                    scheduler);
        }

        startTheSweep(
                scheduler,
                lock,
                new ExpireListings(closer, ending, auctions, lock, rules),
                new ExpireOrders(orders, cancelOrder, lock, rules),
                new RecoverHalfSales(sales, listings, payout, rules),
                numbers,
                history ? prices : null,
                keepPrices);
    }

    private static Optional<Boolean> askOnTheGlobalThread(Scheduler scheduler, Supplier<Boolean> question) {
        if (Bukkit.isGlobalTickThread()) {
            return Optional.ofNullable(question.get());
        }
        CompletableFuture<Boolean> answer = new CompletableFuture<>();
        scheduler.global(() -> {
            try {
                answer.complete(question.get());
            } catch (Throwable failure) {
                answer.completeExceptionally(failure);
                if (failure instanceof Error error) {
                    throw error;
                }
            }
        });
        try {
            return Optional.ofNullable(answer.get(5, TimeUnit.SECONDS));
        } catch (ExecutionException | TimeoutException unanswered) {
            return Optional.empty();
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private void sayWhatTheHousePricesIn(List<Currency> built) {
        List<String> ready = new ArrayList<>();
        for (Currency currency : built) {
            if (currency.isReady()) {
                ready.add(currency.id().value());
            } else {
                logger().log(
                                System.Logger.Level.WARNING,
                                "The {0} currency is not ready. The plugin behind it is not on this server, or"
                                        + " it does not hold the currency this house names. It stays in the list,"
                                        + " and a listing priced in it is refused until it answers.",
                                currency.id().value());
            }
        }
        if (ready.isEmpty()) {
            logger().log(
                            System.Logger.Level.WARNING,
                            "No currency of currencies.conf is ready. The house cannot price anything until one"
                                    + " of them is.");
            return;
        }
        logger().log(System.Logger.Level.INFO, "The house prices in {0}.", String.join(", ", ready));
    }

    private @Nullable HouseNumbers publishPlaceholders(
            Scheduler scheduler,
            HouseFacts facts,
            PlayerTotals totals,
            MoneyWords money,
            ConfiguredPlaceholders published) {
        if (!published.enabled()) {
            return null;
        }
        HouseNumbers numbers = new HouseNumbers(facts, totals, scheduler::async, published.freshFor(), Instant::now);
        PlaceholderAnswers answers = new PlaceholderAnswers(
                numbers, money, new PlaceholderAnswers.Words(published.waiting(), published.none()));
        Optional<Runnable> taken = PlaceholderExpansions.registered(
                published.identifier(),
                new PlaceholderRegistry()
                        .fallback((viewer, params) -> answers.of(viewer == null ? null : viewer.getUniqueId(), params)
                                .orElse(null)),
                "UXPLIMA",
                plugin.getPluginMeta().getVersion());
        if (taken.isEmpty()) {
            if (PlaceholderApi.isAvailable()) {
                plugin.getSLF4JLogger()
                        .warn("PlaceholderAPI refused the expansion, so no board of this server shows our numbers.");
            }
            return null;
        }
        unpublish = taken.get();
        return numbers;
    }

    private HouseBus openTheChannel(Scheduler scheduler, AuctionDatabase opened, NetworkSettings network) {
        if (network.transport() == NetworkSettings.Transport.NONE) {
            return new NoNetwork();
        }
        HouseBus channel;
        if (network.transport() == NetworkSettings.Transport.REDIS) {
            channel = new RedisNetwork(
                    LettuceWire.open(
                            network.redis(), warning -> plugin.getSLF4JLogger().warn(warning)),
                    network.redis().channel(),
                    network.serverId());
        } else {
            SqlNetwork rows = new SqlNetwork(opened.database(), opened.tables(), network.serverId(), network.keepFor());
            rows.startReading(scheduler, network.pollEvery());
            channel = rows;
        }
        channel.subscribe(message -> {
            if (message instanceof HouseBus.Message.FilesReloaded) {
                scheduler.global(settings::reload);
            }
        });
        return channel;
    }

    private void startTheSweep(
            Scheduler scheduler,
            SqlHouseLock lock,
            ExpireListings listings,
            ExpireOrders orders,
            RecoverHalfSales recovery,
            @Nullable HouseNumbers numbers,
            @Nullable PriceHistory prices,
            Duration keepPrices) {
        Duration every = settings.current().rules().sweepEvery();
        timers.add(scheduler.asyncTimer(every, every, handle -> {
            Instant now = Instant.now();
            try {
                lock.refresh();
                listings.run(now);
                orders.run(now);
                recovery.run(now);
                if (numbers != null) {
                    numbers.forget(now.minus(every));
                }
                if (prices != null) {
                    prices.forget(now.minus(keepPrices));
                }
            } catch (RuntimeException sweepFailed) {
                plugin.getSLF4JLogger().warn("A sweep of the house failed. The next one runs as usual.", sweepFailed);
            }
        }));
    }

    private java.util.List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        MenuFolder drawn = this.menuFolder;
        AuctionDatabase opened = this.database;
        return java.util.List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.database().ping(),
                        () -> opened == null ? "not open" : opened.describe()),
                PluginHealth.windows(() -> drawn == null ? 0 : drawn.names().size()),
                PluginHealth.placeholders(() -> unpublish != null));
    }

    void shutdown() {
        Operands.forgetEverything();
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        saveChoices();
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        menuFolder = null;
        for (TaskHandle timer : timers) {
            timer.cancel();
        }
        timers.clear();
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
        if (bus != null) {
            bus.close();
            bus = null;
        }
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private ConfiguredCategories readCategories(@Nullable ConfiguredCategories inPlace) {
        Path file = plugin.getDataFolder().toPath().resolve("categories.conf");
        try {
            return ConfiguredCategories.read(HoconConfig.load(file));
        } catch (RuntimeException unreadable) {
            if (inPlace == null) {
                throw unreadable;
            }
            plugin.getSLF4JLogger().warn("Cannot read {}. The tabs stay as they were.", file, unreadable);
            return inPlace;
        }
    }

    private void reportMenuProblems(MenuBindings bindings, MenuFolder folder, Menus engine) {
        List<MenuSpec> specs = new ArrayList<>();
        for (String name : folder.names()) {
            engine.registeredSpec(name).ifPresent(specs::add);
        }
        for (String unanswered : bindings.validate(specs)) {
            plugin.getSLF4JLogger().warn("A window of the house names '{}', and nothing answers it.", unanswered);
        }
    }

    private void readMenus(MenuFolder folder) {
        folder.read(
                plugin.getDataFolder().toPath().resolve("menus"),
                plugin::getResource,
                (menu, why) ->
                        plugin.getSLF4JLogger().warn("Cannot read the {} menu. The shipped one is used.", menu, why));
    }

    private System.Logger logger() {
        return System.getLogger("uxmAuction");
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private Messages buildMessages(LocaleSource locales) {
        return new Messages(loadCatalog(), locales);
    }

    private Locale defaultLocale() {
        return settings.current().language().defaultLocale();
    }

    private void reloadFiles() {
        extractDefaults(plugin.getDataFolder().toPath());
        categories = readCategories(categories);
        if (clientLines != null) {
            clientLines.quiet(
                    ConfiguredItemLines.read(HoconConfig.load(
                                    plugin.getDataFolder().toPath().resolve("config.conf")))
                            .hidden(),
                    this::sayTheNameIsUnknown);
        }
        if (messages == null) {
            return;
        }
        styler().reload(loadTheme());
        if (menuFolder != null) {
            readMenus(menuFolder);
        }
        this.languages = readLanguages();
        reportLanguageProblems();
        LanguageResolver current = resolver;
        messages.reload(
                loadCatalog(),
                current == null ? LocaleSource.ofDefault(defaultLocale()) : current,
                Map.of(),
                TagResolver.empty());
    }

    private ClientLines readClientLines(HoconConfig config) {
        return ClientLines.of(ConfiguredItemLines.read(config).hidden(), this::sayTheNameIsUnknown);
    }

    private void sayTheNameIsUnknown(String name) {
        plugin.getSLF4JLogger()
                .warn(
                        "config.conf names '{}' under item.hide-lines and this server has no such"
                                + " component. The house draws that line.",
                        name);
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        Languages read = languages;
        if (read == null) {
            return;
        }
        for (String problem : read.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private MessageCatalog loadCatalog() {
        Languages read = languages;
        if (read == null) {
            read = readLanguages();
            this.languages = read;
        }
        return styler().style(read.catalog(), List.of(Keys.values()), read.entries(), defaultLocale());
    }

    private java.util.Set<Locale> foundLocales() {
        Languages read = languages;
        return read == null ? java.util.Set.of(defaultLocale()) : read.locales();
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, "categories.conf");
        saveIfAbsent(dataFolder, "currencies.conf");
        for (String menu : SHIPPED_MENUS) {
            saveIfAbsent(dataFolder, "menus/" + menu + ".conf");
        }
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
