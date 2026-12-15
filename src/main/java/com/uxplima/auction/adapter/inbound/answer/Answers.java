package com.uxplima.auction.adapter.inbound.answer;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import com.uxplima.auction.adapter.outbound.config.MoneyWords;
import com.uxplima.auction.application.BuyListing;
import com.uxplima.auction.application.CancelBuyOrder;
import com.uxplima.auction.application.ClaimFromMailbox;
import com.uxplima.auction.application.CloseAuction;
import com.uxplima.auction.application.CreateBuyOrder;
import com.uxplima.auction.application.CreateListing;
import com.uxplima.auction.application.EndListing;
import com.uxplima.auction.application.FillBuyOrder;
import com.uxplima.auction.application.ForgetWatch;
import com.uxplima.auction.application.PlaceBid;
import com.uxplima.auction.application.RepriceListing;
import com.uxplima.auction.application.RestoreItem;
import com.uxplima.auction.application.WatchItem;
import com.uxplima.auction.application.message.Keys;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingKind;
import com.uxplima.uxmlib.common.Durations;
import com.uxplima.uxmlib.condition.currency.Money;

public final class Answers {

    private final MoneyWords money;

    public Answers(MoneyWords money) {
        this.money = Objects.requireNonNull(money, "money");
    }

    public Answer forListing(CreateListing.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case CreateListing.Outcome.Listed listed -> listed(listed);
            case CreateListing.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case CreateListing.Outcome.Refused ignored -> Answer.of(Keys.SELL_REFUSED);
            case CreateListing.Outcome.NothingToSell ignored -> Answer.of(Keys.SELL_NOTHING_TO_SELL);
            case CreateListing.Outcome.NotThatMany many ->
                Answer.of(Keys.SELL_NOT_THAT_MANY).with("held", many.held());
            case CreateListing.Outcome.TooManyListings many ->
                Answer.of(Keys.SELL_TOO_MANY_LISTINGS).with("limit", many.limit());
            case CreateListing.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case CreateListing.Outcome.PriceNotWhole not -> priceNotWhole(not.price());
            case CreateListing.Outcome.PriceTooLow low ->
                Answer.of(Keys.SELL_PRICE_TOO_LOW).with("limit", text(low.minimum()));
            case CreateListing.Outcome.PriceTooHigh high ->
                Answer.of(Keys.SELL_PRICE_TOO_HIGH).with("limit", text(high.maximum()));
            case CreateListing.Outcome.BadDuration bad ->
                Answer.of(Keys.SELL_BAD_DURATION).with("limit", span(bad.limit()));
            case CreateListing.Outcome.RetailNotAllowed ignored -> Answer.of(Keys.SELL_RETAIL_NOT_ALLOWED);
            case CreateListing.Outcome.CannotAffordTheFee poor ->
                Answer.of(Keys.SELL_CANNOT_AFFORD_FEE)
                        .with("fee", text(poor.fee()))
                        .with("balance", text(poor.balance()));
            case CreateListing.Outcome.ItemGone ignored -> Answer.of(Keys.SELL_ITEM_GONE);
            case CreateListing.Outcome.NotListed ignored -> Answer.of(Keys.SELL_NOT_LISTED);
        };
    }

    public Answer forEnding(EndListing.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case EndListing.Outcome.Ended ended -> Answer.of(Keys.LISTING_ENDED).with("returned", ended.returned());
            case EndListing.Outcome.Gone ignored -> Answer.of(Keys.LISTING_GONE);
            case EndListing.Outcome.NotYours ignored -> Answer.of(Keys.LISTING_NOT_YOURS);
            case EndListing.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case EndListing.Outcome.CancellingIsOff ignored -> Answer.of(Keys.LISTING_CANCELLING_IS_OFF);
            case EndListing.Outcome.MoneyIsHeld held ->
                Answer.of(Keys.LISTING_MONEY_IS_HELD).with("rows", held.rows());
        };
    }

    private Answer listed(CreateListing.Outcome.Listed listed) {
        Listing listing = listed.listing();
        Keys key;
        if (listed.soldAtOnce() > 0) {
            key = listing.retail() ? Keys.SELL_LISTED_AND_SOLD : Keys.SELL_LISTED_LOT_AND_SOLD;
        } else if (listing.kind() == ListingKind.BIDDING) {
            key = listed.fee().isZero() ? Keys.SELL_LISTED_BIDS : Keys.SELL_LISTED_BIDS_FEE;
        } else if (listing.retail()) {
            key = listed.fee().isZero() ? Keys.SELL_LISTED : Keys.SELL_LISTED_FEE;
        } else {
            key = listed.fee().isZero() ? Keys.SELL_LISTED_LOT : Keys.SELL_LISTED_LOT_FEE;
        }
        Moment moment = listed.soldAtOnce() > 0 ? Moment.LISTED_AND_SOLD : Moment.LISTED;
        return Answer.at(moment, key)
                .with("amount", listing.amount())
                .with("price", text(listing.unitPrice()))
                .with("total", text(listing.priceOf(listing.amount())))
                .with("fee", text(listed.fee()))
                .with("sold", listed.soldAtOnce())
                .with("earned", text(listed.earned()));
    }

    public Answer forReprice(RepriceListing.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case RepriceListing.Outcome.Repriced done ->
                Answer.of(done.fee().isZero() ? Keys.REPRICE_DONE : Keys.REPRICE_DONE_FEE)
                        .with("was", text(done.was()))
                        .with("now", text(done.now()))
                        .with("fee", text(done.fee()));
            case RepriceListing.Outcome.Gone ignored -> Answer.of(Keys.LISTING_GONE);
            case RepriceListing.Outcome.NotYours ignored -> Answer.of(Keys.LISTING_NOT_YOURS);
            case RepriceListing.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case RepriceListing.Outcome.NotForSale ignored -> Answer.of(Keys.REPRICE_NOT_FOR_SALE);
            case RepriceListing.Outcome.WrongCurrency wrong ->
                Answer.of(Keys.REPRICE_WRONG_CURRENCY)
                        .with("wanted", wrong.wanted().value());
            case RepriceListing.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case RepriceListing.Outcome.PriceNotWhole not -> priceNotWhole(not.price());
            case RepriceListing.Outcome.NotLower not ->
                Answer.of(Keys.REPRICE_NOT_LOWER).with("asking", text(not.asking()));
            case RepriceListing.Outcome.PriceTooLow low ->
                Answer.of(Keys.REPRICE_PRICE_TOO_LOW).with("limit", text(low.minimum()));
            case RepriceListing.Outcome.CannotAffordTheFee poor ->
                Answer.of(Keys.REPRICE_CANNOT_AFFORD_FEE)
                        .with("fee", text(poor.fee()))
                        .with("balance", text(poor.balance()));
        };
    }

    public Answer forPurchase(BuyListing.Outcome outcome) {
        return forPurchase(outcome, true);
    }

    public Answer forPurchase(BuyListing.Outcome outcome, boolean handedOver) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case BuyListing.Outcome.Bought bought ->
                Answer.at(Moment.BOUGHT, handedOver ? Keys.BUY_BOUGHT : Keys.BUY_BOUGHT_TO_MAILBOX)
                        .with("amount", bought.sale().units())
                        .with("paid", text(bought.paid()));
            case BuyListing.Outcome.Refused ignored -> Answer.of(Keys.BUY_REFUSED);
            case BuyListing.Outcome.Gone ignored -> Answer.of(Keys.BUY_GONE);
            case BuyListing.Outcome.NotEnough left ->
                Answer.of(Keys.BUY_NOT_ENOUGH).with("left", left.left());
            case BuyListing.Outcome.WholeLotOnly lot ->
                Answer.of(Keys.BUY_WHOLE_LOT).with("lot", lot.lot());
            case BuyListing.Outcome.NotForSale ignored -> Answer.of(Keys.BUY_NOT_FOR_SALE);
            case BuyListing.Outcome.YourOwn ignored -> Answer.of(Keys.BUY_YOUR_OWN);
            case BuyListing.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case BuyListing.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case BuyListing.Outcome.PriceNotWhole not -> priceNotWhole(not.price());
            case BuyListing.Outcome.CannotAfford poor ->
                Answer.of(Keys.BUY_CANNOT_AFFORD)
                        .with("price", text(poor.price()))
                        .with("balance", text(poor.balance()));
            case BuyListing.Outcome.PaymentFailed ignored -> Answer.of(Keys.BUY_PAYMENT_FAILED);
        };
    }

    public Answer forBid(PlaceBid.Outcome outcome, Instant now) {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(now, "now");
        return switch (outcome) {
            case PlaceBid.Outcome.Leading leading ->
                Answer.at(Moment.BID_LEADING, Keys.BID_LEADING)
                        .with("amount", text(leading.bid().amount()))
                        .with("time", span(Duration.between(now, leading.endsAt())));
            case PlaceBid.Outcome.Outbid outbid ->
                Answer.at(Moment.BID_OUTBID, Keys.BID_OUTBID).with("leading", text(outbid.leading()));
            case PlaceBid.Outcome.Refused ignored -> Answer.of(Keys.BID_REFUSED);
            case PlaceBid.Outcome.Gone ignored -> Answer.of(Keys.BID_GONE);
            case PlaceBid.Outcome.NotAnAuction ignored -> Answer.of(Keys.BID_NOT_AN_AUCTION);
            case PlaceBid.Outcome.TooLate ignored -> Answer.of(Keys.BID_TOO_LATE);
            case PlaceBid.Outcome.YourOwn ignored -> Answer.of(Keys.BID_YOUR_OWN);
            case PlaceBid.Outcome.AlreadyWinning winning ->
                Answer.of(Keys.BID_ALREADY_WINNING).with("yours", text(winning.yours()));
            case PlaceBid.Outcome.WrongCurrency wrong ->
                Answer.of(Keys.BID_WRONG_CURRENCY).with("wanted", wrong.wanted().value());
            case PlaceBid.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case PlaceBid.Outcome.PriceNotWhole not -> priceNotWhole(not.offer());
            case PlaceBid.Outcome.TooLow low -> Answer.of(Keys.BID_TOO_LOW).with("least", text(low.least()));
            case PlaceBid.Outcome.CannotAfford poor ->
                Answer.of(Keys.BID_CANNOT_AFFORD)
                        .with("offer", text(poor.offer()))
                        .with("balance", text(poor.balance()));
            case PlaceBid.Outcome.PaymentFailed ignored -> Answer.of(Keys.BID_PAYMENT_FAILED);
        };
    }

    public Answer forBeaten(Money leading) {
        return Answer.at(Moment.BID_BEATEN, Keys.BID_BEATEN).with("leading", text(leading));
    }

    public Answer forWinner() {
        return Answer.at(Moment.AUCTION_WON, Keys.AUCTION_WON);
    }

    public Answer forAuction(CloseAuction.Outcome outcome, Instant now) {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(now, "now");
        return switch (outcome) {
            case CloseAuction.Outcome.Sold sold ->
                Answer.at(Moment.AUCTION_SOLD, Keys.AUCTION_SOLD).with("earned", text(sold.earned()));
            case CloseAuction.Outcome.NobodyBid nobody ->
                Answer.of(Keys.AUCTION_NOBODY_BID).with("returned", nobody.returned());
            case CloseAuction.Outcome.Gone ignored -> Answer.of(Keys.LISTING_GONE);
            case CloseAuction.Outcome.NotAnAuction ignored -> Answer.of(Keys.BID_NOT_AN_AUCTION);
            case CloseAuction.Outcome.NotYet yet ->
                Answer.of(Keys.AUCTION_NOT_YET).with("time", span(Duration.between(now, yet.endsAt())));
        };
    }

    public Answer forOrder(CreateBuyOrder.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case CreateBuyOrder.Outcome.Ordered ordered ->
                Answer.of(Keys.ORDER_ORDERED)
                        .with("amount", ordered.order().amount())
                        .with("price", text(ordered.order().unitPrice()))
                        .with("held", text(ordered.held()));
            case CreateBuyOrder.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case CreateBuyOrder.Outcome.NothingToBuy ignored -> Answer.of(Keys.ORDER_NOTHING_TO_BUY);
            case CreateBuyOrder.Outcome.TooManyOrders many ->
                Answer.of(Keys.ORDER_TOO_MANY).with("limit", many.limit());
            case CreateBuyOrder.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case CreateBuyOrder.Outcome.PriceNotWhole not -> priceNotWhole(not.price());
            case CreateBuyOrder.Outcome.PriceTooLow low ->
                Answer.of(Keys.ORDER_PRICE_TOO_LOW).with("limit", text(low.minimum()));
            case CreateBuyOrder.Outcome.PriceTooHigh high ->
                Answer.of(Keys.ORDER_PRICE_TOO_HIGH).with("limit", text(high.maximum()));
            case CreateBuyOrder.Outcome.BadDuration bad ->
                Answer.of(Keys.ORDER_BAD_DURATION).with("limit", span(bad.limit()));
            case CreateBuyOrder.Outcome.CannotAfford poor ->
                Answer.of(Keys.ORDER_CANNOT_AFFORD)
                        .with("total", text(poor.total()))
                        .with("balance", text(poor.balance()));
            case CreateBuyOrder.Outcome.PaymentFailed ignored -> Answer.of(Keys.ORDER_PAYMENT_FAILED);
            case CreateBuyOrder.Outcome.NotOrdered ignored -> Answer.of(Keys.ORDER_NOT_ORDERED);
        };
    }

    public Answer forOrderEnding(CancelBuyOrder.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case CancelBuyOrder.Outcome.Cancelled cancelled ->
                Answer.of(Keys.ORDER_CANCELLED).with("refunded", text(cancelled.refunded()));
            case CancelBuyOrder.Outcome.Gone ignored -> Answer.of(Keys.ORDER_GONE);
            case CancelBuyOrder.Outcome.NotYours ignored -> Answer.of(Keys.ORDER_NOT_YOURS);
            case CancelBuyOrder.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
        };
    }

    public Answer forFill(FillBuyOrder.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case FillBuyOrder.Outcome.Filled filled ->
                Answer.of(Keys.ORDER_FILLED).with("units", filled.units()).with("earned", text(filled.earned()));
            case FillBuyOrder.Outcome.Gone ignored -> Answer.of(Keys.ORDER_GONE);
            case FillBuyOrder.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case FillBuyOrder.Outcome.WrongItem ignored -> Answer.of(Keys.ORDER_WRONG_ITEM);
            case FillBuyOrder.Outcome.YourOwn ignored -> Answer.of(Keys.ORDER_YOUR_OWN);
            case FillBuyOrder.Outcome.NothingToFill ignored -> Answer.of(Keys.ORDER_NOTHING_TO_FILL);
            case FillBuyOrder.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case FillBuyOrder.Outcome.ItemGone ignored -> Answer.of(Keys.ORDER_ITEM_GONE);
            case FillBuyOrder.Outcome.NotPaid owed ->
                Answer.of(Keys.ORDER_NOT_PAID).with("units", owed.units()).with("owed", text(owed.owed()));
        };
    }

    public Answer forClaim(ClaimFromMailbox.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case ClaimFromMailbox.Outcome.TookItem took ->
                Answer.at(Moment.MAILBOX_TOOK, Keys.MAILBOX_TOOK_ITEM).with("units", took.units());
            case ClaimFromMailbox.Outcome.TookMoney took ->
                Answer.of(Keys.MAILBOX_TOOK_MONEY).with("amount", text(took.amount()));
            case ClaimFromMailbox.Outcome.Gone ignored -> Answer.of(Keys.MAILBOX_GONE);
            case ClaimFromMailbox.Outcome.NotYours ignored -> Answer.of(Keys.MAILBOX_NOT_YOURS);
            case ClaimFromMailbox.Outcome.HouseIsLocked ignored -> Answer.of(Keys.HOUSE_LOCKED);
            case ClaimFromMailbox.Outcome.NoRoom room ->
                Answer.of(Keys.MAILBOX_NO_ROOM).with("units", room.units());
            case ClaimFromMailbox.Outcome.CurrencyNotReady not ->
                currencyNotReady(not.currency().value());
            case ClaimFromMailbox.Outcome.CouldNotPay could ->
                Answer.of(Keys.MAILBOX_COULD_NOT_PAY).with("amount", text(could.amount()));
        };
    }

    public Answer forWatch(WatchItem.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case WatchItem.Outcome.Watching watching ->
                Answer.of(Keys.WATCH_WATCHING).with("item", watching.watch().itemName());
            case WatchItem.Outcome.Already already ->
                Answer.of(Keys.WATCH_ALREADY).with("item", already.watch().itemName());
            case WatchItem.Outcome.TooMany many ->
                Answer.of(Keys.WATCH_TOO_MANY).with("limit", many.limit());
        };
    }

    public Answer forForgetting(ForgetWatch.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case ForgetWatch.Outcome.Forgotten forgotten ->
                Answer.of(Keys.WATCH_FORGOTTEN).with("item", forgotten.watch().itemName());
            case ForgetWatch.Outcome.Gone ignored -> Answer.of(Keys.WATCH_GONE);
            case ForgetWatch.Outcome.NotYours ignored -> Answer.of(Keys.WATCH_NOT_YOURS);
        };
    }

    public Answer forWatched(Listing listing) {
        Objects.requireNonNull(listing, "listing");
        return Answer.of(Keys.WATCH_LISTED)
                .with("item", listing.item().plainName())
                .with("price", text(listing.unitPrice()));
    }

    public Answer forBareCommand() {
        return Answer.of(Keys.HOUSE_USAGE);
    }

    public Answer forBadNumber() {
        return Answer.of(Keys.HOUSE_BAD_NUMBER);
    }

    public Answer forBadAmount() {
        return Answer.of(Keys.HOUSE_BAD_AMOUNT);
    }

    public Answer forUnknownCurrency(String name) {
        Objects.requireNonNull(name, "name");
        return Answer.of(Keys.HOUSE_UNKNOWN_CURRENCY).with("name", name);
    }

    public Answer forBadTime() {
        return Answer.of(Keys.HOUSE_BAD_TIME);
    }

    public Answer forBadId() {
        return Answer.of(Keys.HOUSE_BAD_ID);
    }

    public Answer forNoListingNamed() {
        return Answer.of(Keys.HOUSE_WHICH_LISTING);
    }

    public Answer forRestore(RestoreItem.Restored answer, Instant now) {
        Objects.requireNonNull(answer, "answer");
        Objects.requireNonNull(now, "now");
        return switch (answer) {
            case RestoreItem.Restored.Back back ->
                Answer.of(Keys.RESTORE_DONE)
                        .with("units", String.valueOf(back.line().units()))
                        .with("reason", back.line().reason().name());
            case RestoreItem.Restored.Already already ->
                Answer.of(Keys.RESTORE_ALREADY).with("age", Durations.format(Duration.between(already.when(), now)));
            case RestoreItem.Restored.NotAnItem ignored -> Answer.of(Keys.RESTORE_NOT_AN_ITEM);
            case RestoreItem.Restored.StillHere ignored -> Answer.of(Keys.RESTORE_STILL_HERE);
            case RestoreItem.Restored.Gone ignored -> Answer.of(Keys.RESTORE_UNKNOWN);
        };
    }

    public Answer forEmptyHand() {
        return Answer.of(Keys.HOUSE_EMPTY_HAND);
    }

    public Answer forUnknownPlayer(String name) {
        Objects.requireNonNull(name, "name");
        return Answer.of(Keys.HOUSE_UNKNOWN_PLAYER).with("name", name);
    }

    public Answer forStandingBid() {
        return Answer.of(Keys.HOUSE_BID_STANDS);
    }

    public Answer forSearchQuestion(String stop) {
        Objects.requireNonNull(stop, "stop");
        return Answer.of(Keys.ASK_SEARCH).with("stop", stop);
    }

    public Answer forPriceQuestion(String stop) {
        Objects.requireNonNull(stop, "stop");
        return Answer.of(Keys.ASK_PRICE).with("stop", stop);
    }

    public Answer forUnitsQuestion(String stop) {
        Objects.requireNonNull(stop, "stop");
        return Answer.of(Keys.ASK_UNITS).with("stop", stop);
    }

    public Answer forTimeQuestion(String stop) {
        Objects.requireNonNull(stop, "stop");
        return Answer.of(Keys.ASK_TIME).with("stop", stop);
    }

    public Answer forNotANumber() {
        return Answer.of(Keys.ASK_NOT_A_NUMBER);
    }

    public Answer forNotATime() {
        return Answer.of(Keys.ASK_NOT_A_TIME);
    }

    public Answer forStoppedAsking() {
        return Answer.of(Keys.ASK_STOPPED);
    }

    public Answer forWaitedTooLong() {
        return Answer.of(Keys.ASK_TOO_LATE);
    }

    public Answer forMissingMenu(String menu) {
        Objects.requireNonNull(menu, "menu");
        return Answer.of(Keys.HOUSE_MENU_MISSING).with("menu", menu);
    }

    private static Answer currencyNotReady(String currency) {
        return Answer.of(Keys.HOUSE_CURRENCY_NOT_READY).with("currency", currency);
    }

    private static Answer priceNotWhole(Money price) {
        return Answer.of(Keys.HOUSE_PRICE_NOT_WHOLE)
                .with("currency", price.currency().value());
    }

    private String text(Money amount) {
        return money.of(amount);
    }

    private static String span(Duration length) {
        return Durations.format(length.isNegative() ? Duration.ZERO : length);
    }
}
