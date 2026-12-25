package com.uxplima.auction.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    LANGUAGE_CURRENT("language.current", "<tag:'AUCTION'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'AUCTION'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'AUCTION'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'AUCTION'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'AUCTION'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'AUCTION'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'AUCTION'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'AUCTION'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'AUCTION'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'AUCTION'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    USAGE("admin.usage", "<tag:'AUCTION'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'AUCTION'> <body>uxmAuction <value><version>"),
    RELOADED("admin.reloaded", "<tag:'AUCTION'> <body>The configuration is loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    LOCK_CLOSED(
            "admin.lock.closed",
            "<tag:'AUCTION'> <body>The house is closed. Every server of it moves nothing until you open it."),
    LOCK_OPENED("admin.lock.opened", "<tag:'AUCTION'> <body>The house is open again."),
    LOCK_IS_CLOSED("admin.lock.is-closed", "<tag:'AUCTION'> <body>The house is closed. <value><who><body> closed it."),
    LOCK_IS_OPEN("admin.lock.is-open", "<tag:'AUCTION'> <body>The house is open."),
    STATS(
            "admin.stats",
            "<tag:'AUCTION'> <body>Listings <value><listings><body>, of them auctions <value><auctions><body>."
                    + " Orders <value><orders><body>. Mailbox rows <value><mailbox><body>."
                    + " Held amounts <value><escrow><body>. Half sales <value><unsettled><body>."),
    LOOKUP(
            "admin.lookup.listing",
            "<tag:'AUCTION'> <body><value><caps><kind></caps><body> by <value><seller><body>: <value><remaining><body> of"
                    + " <value><caps><amount></caps><body> at <money><caps><price></caps><body> each. State <value><caps><state></caps><body>."),
    LOOKUP_ITEM(
            "admin.lookup.item",
            "<tag:'AUCTION'> <body>The item is <value><caps><item></caps><body>, in the <value><caps><category></caps><body> tab."),
    LOOKUP_TIMES(
            "admin.lookup.times",
            "<tag:'AUCTION'> <body>It was written <value><caps><age></caps><body> ago and it ends in <value><caps><time></caps><body>."),
    LOOKUP_CLOSED(
            "admin.lookup.closed",
            "<tag:'AUCTION'> <body><value><who><body> closed it <value><caps><age></caps><body> ago."),
    LOOKUP_BID(
            "admin.lookup.bid",
            "<tag:'AUCTION'> <body><value><bidder><body> bid <money><caps><amount></caps><body>, and it is"
                    + " <value><caps><state></caps><body>."),
    LOOKUP_HELD(
            "admin.lookup.held",
            "<tag:'AUCTION'> <body>The house holds <money><caps><amount></caps><body> for <value><purpose><body>."),
    LOOKUP_UNKNOWN("admin.lookup.unknown", "<etag:'ERROR'> <body>The house has no listing under that id."),
    CANCEL_LISTING(
            "admin.cancel.listing",
            "<tag:'AUCTION'> <body>You took the listing off. <value><caps><amount></caps><body> went back to"
                    + " <value><seller><body>."),
    CANCEL_REFUNDED(
            "admin.cancel.refunded",
            "<tag:'AUCTION'> <body><value><bidder><body> has <money><caps><amount></caps><body> back."),
    CANCEL_ORDER(
            "admin.cancel.order",
            "<tag:'AUCTION'> <body>You took the order off. <money><caps><amount></caps><body> went back to"
                    + " <value><buyer><body>."),
    CANCEL_UNKNOWN("admin.cancel.unknown", "<etag:'ERROR'> <body>The house has no listing and no order under that id."),
    RETURN_DONE(
            "admin.return.done",
            "<tag:'AUCTION'> <body><value><listings><body> listings and <value><orders><body> orders of"
                    + " <value><player><body> went back to them."),
    RETURN_NOTHING("admin.return.nothing", "<tag:'AUCTION'> <body>That player has nothing in the house."),
    RETURN_UNKNOWN(
            "admin.return.unknown",
            "<etag:'ERROR'> <body>This server has never seen a player called <value><name><body>."),
    PURGE_DAYS("admin.purge-days", "<etag:'ERROR'> <body>Write a number of days, <value>1<body> or more."),
    PURGE(
            "admin.purge",
            "<tag:'AUCTION'> <body>You deleted <value><rows><body> closed rows that are older than"
                    + " <value><days><body> days."),
    LOG_ITEM(
            "admin.log.item",
            "<tag:'AUCTION'> <body><value><caps><kind></caps><body>, <value><units><body> of them, <value><caps><reason></caps><body>,"
                    + " <value><caps><age></caps><body> ago. <value><id><body>"),
    LOG_MONEY(
            "admin.log.money",
            "<tag:'AUCTION'> <body><value><caps><kind></caps><body>, <money><caps><amount></caps><body>, <value><caps><reason></caps><body>,"
                    + " <value><caps><age></caps><body> ago. <value><id><body>"),
    LOG_EMPTY("admin.log.empty", "<tag:'AUCTION'> <body>The log has nothing to show."),
    RESTORE_DONE(
            "admin.restore.done",
            "<tag:'AUCTION'> <body><value><units><body> of the <value><caps><reason></caps><body> item are in the mailbox"
                    + " of the player that line names."),
    RESTORE_ALREADY(
            "admin.restore.already",
            "<etag:'ERROR'> <body>Somebody gave that item back <value><caps><age></caps><body> ago. It goes back once."),
    RESTORE_NOT_AN_ITEM("admin.restore.not-an-item", "<etag:'ERROR'> <body>That line is about money, not an item."),
    RESTORE_STILL_HERE(
            "admin.restore.still-here",
            "<etag:'ERROR'> <body>That item is still in the house. Only a line that says a player took the"
                    + " item gives one back."),
    RESTORE_UNKNOWN("admin.restore.unknown", "<etag:'ERROR'> <body>The log has no line under that id."),

    HOUSE_LOCKED("house.locked", "<etag:'ERROR'> <body>The house is closed for maintenance. Try again soon."),
    HOUSE_CURRENCY_NOT_READY(
            "house.currency-not-ready",
            "<etag:'ERROR'> <body>The <value><caps><currency></caps><body> currency is not ready. Tell an operator."),
    HOUSE_PRICE_NOT_WHOLE(
            "house.price-not-whole",
            "<etag:'ERROR'> <body><value><caps><currency></caps><body> counts whole numbers only."),
    HOUSE_USAGE(
            "house.usage", "<tag:'AUCTION'> <body>Add <value>help<body> after this command to see everything it does."),
    HOUSE_BAD_NUMBER("house.bad-number", "<etag:'ERROR'> <body>Write a price, such as <value>250<body>."),
    HOUSE_BAD_AMOUNT("house.bad-amount", "<etag:'ERROR'> <body>Write how many, <value>1<body> or more."),
    HOUSE_UNKNOWN_CURRENCY(
            "house.unknown-currency", "<etag:'ERROR'> <body>The house takes no currency called <value><name><body>."),
    HOUSE_BAD_TIME("house.bad-time", "<etag:'ERROR'> <body>Write a length of time, such as <value>2d<body>."),
    HOUSE_BAD_ID("house.bad-id", "<etag:'ERROR'> <body>That is not an id the house wrote."),
    HOUSE_WHICH_LISTING("house.which-listing", "<etag:'ERROR'> <body>Name the listing you mean."),
    HOUSE_EMPTY_HAND("house.empty-hand", "<etag:'ERROR'> <body>Hold the item you want to ask about."),
    HOUSE_UNKNOWN_PLAYER(
            "house.unknown-player",
            "<etag:'ERROR'> <body>The server has never seen a player called <value><name><body>."),
    HOUSE_BID_STANDS(
            "house.bid-stands", "<etag:'ERROR'> <body>A bid stands until the auction ends. It cannot be taken back."),

    SELL_LISTED(
            "sell.listed",
            "<tag:'AUCTION'> <body>You listed <value><caps><amount></caps><body> at <money><caps><price></caps><body> each."
                    + " A buyer may take any part of it."),
    SELL_LISTED_FEE(
            "sell.listed-fee",
            "<tag:'AUCTION'> <body>You listed <value><caps><amount></caps><body> at <money><caps><price></caps><body> each."
                    + " A buyer may take any part of it. The fee was <money><caps><fee></caps><body>."),
    SELL_LISTED_LOT(
            "sell.listed-lot",
            "<tag:'AUCTION'> <body>You listed <value><caps><amount></caps><body> for <money><caps><total></caps><body>, all in one lot."),
    SELL_LISTED_BIDS(
            "sell.listed-bids",
            "<tag:'AUCTION'> <body>You put <value><caps><amount></caps><body> up for bids, starting at"
                    + " <money><caps><total></caps><body>."),
    SELL_LISTED_BIDS_FEE(
            "sell.listed-bids-fee",
            "<tag:'AUCTION'> <body>You put <value><caps><amount></caps><body> up for bids, starting at"
                    + " <money><caps><total></caps><body>. The fee was <money><caps><fee></caps><body>."),
    SELL_LISTED_LOT_FEE(
            "sell.listed-lot-fee",
            "<tag:'AUCTION'> <body>You listed <value><caps><amount></caps><body> for <money><caps><total></caps><body>, all in one lot."
                    + " The fee was <money><caps><fee></caps><body>."),
    SELL_LISTED_AND_SOLD(
            "sell.listed-and-sold",
            "<tag:'AUCTION'> <body>You listed <value><caps><amount></caps><body> at <money><caps><price></caps><body> each."
                    + " An order took <value><sold><body> at once, and you earned <money><caps><earned></caps><body>."),
    SELL_LISTED_LOT_AND_SOLD(
            "sell.listed-lot-and-sold",
            "<tag:'AUCTION'> <body>You listed <value><caps><amount></caps><body> for <money><caps><total></caps><body>, all in one lot."
                    + " An order took <value><sold><body> at once, and you earned <money><caps><earned></caps><body>."),
    SELL_REFUSED("sell.refused", "<etag:'ERROR'> <body>Something on this server stopped this listing."),
    SELL_NOTHING_TO_SELL("sell.nothing-to-sell", "<etag:'ERROR'> <body>Hold the item you want to sell."),
    SELL_NOT_THAT_MANY("sell.not-that-many", "<etag:'ERROR'> <body>You hold only <value><held><body> of that item."),
    SELL_TOO_MANY_LISTINGS(
            "sell.too-many-listings",
            "<etag:'ERROR'> <body>You have <value><caps><limit></caps><body> listings already. Take one off the shelf first."),
    SELL_PRICE_TOO_LOW(
            "sell.price-too-low", "<etag:'ERROR'> <body>The lowest price is <money><caps><limit></caps><body>."),
    SELL_PRICE_TOO_HIGH(
            "sell.price-too-high", "<etag:'ERROR'> <body>The highest price is <money><caps><limit></caps><body>."),
    SELL_BAD_DURATION(
            "sell.bad-duration",
            "<etag:'ERROR'> <body>A listing may stand for <value><caps><limit></caps><body> at most."),
    SELL_RETAIL_NOT_ALLOWED(
            "sell.retail-not-allowed", "<etag:'ERROR'> <body>This house sells a stack whole. Offer all of it."),
    SELL_CANNOT_AFFORD_FEE(
            "sell.cannot-afford-fee",
            "<etag:'ERROR'> <body>The fee is <money><caps><fee></caps><body>, and you have <money><caps><balance></caps><body>."),
    SELL_ITEM_GONE("sell.item-gone", "<etag:'ERROR'> <body>The item left your hand. Nothing was listed."),
    SELL_NOT_LISTED(
            "sell.not-listed", "<etag:'ERROR'> <body>The house could not write the listing. Nothing was taken."),

    LISTING_ENDED(
            "listing.ended",
            "<tag:'AUCTION'> <body>The listing is off the shelf. <value><returned><body> went to your mailbox."),
    LISTING_GONE("listing.gone", "<etag:'ERROR'> <body>That listing is gone."),
    LISTING_NOT_YOURS("listing.not-yours", "<etag:'ERROR'> <body>That listing is not yours."),
    LISTING_CANCELLING_IS_OFF(
            "listing.cancelling-is-off", "<etag:'ERROR'> <body>This house does not take a listing back."),
    LISTING_MONEY_IS_HELD(
            "listing.money-is-held",
            "<etag:'ERROR'> <body>The listing holds <value><rows><body> bids. It ends when the auction ends."),

    REPRICE_DONE(
            "reprice.done",
            "<tag:'AUCTION'> <body>The price is now <money><caps><now></caps><body>. It was <money><caps><was></caps><body>."),
    REPRICE_DONE_FEE(
            "reprice.done-fee",
            "<tag:'AUCTION'> <body>The price is now <money><caps><now></caps><body>. It was <money><caps><was></caps><body>."
                    + " The fee was <money><caps><fee></caps><body>."),
    REPRICE_NOT_FOR_SALE(
            "reprice.not-for-sale", "<etag:'ERROR'> <body>That listing takes bids, so it has no price to change."),
    REPRICE_WRONG_CURRENCY(
            "reprice.wrong-currency", "<etag:'ERROR'> <body>The listing asks for <value><caps><wanted></caps><body>."),
    REPRICE_NOT_LOWER(
            "reprice.not-lower", "<etag:'ERROR'> <body>A new price must be under <money><caps><asking></caps><body>."),
    REPRICE_PRICE_TOO_LOW(
            "reprice.price-too-low", "<etag:'ERROR'> <body>The lowest price is <money><caps><limit></caps><body>."),
    REPRICE_CANNOT_AFFORD_FEE(
            "reprice.cannot-afford-fee",
            "<etag:'ERROR'> <body>The fee is <money><caps><fee></caps><body>, and you have <money><caps><balance></caps><body>."),

    BUY_BOUGHT(
            "buy.bought",
            "<tag:'AUCTION'> <body>You bought <value><caps><amount></caps><body> for <money><caps><paid></caps><body>."),
    BUY_BOUGHT_TO_MAILBOX(
            "buy.bought-to-mailbox",
            "<tag:'AUCTION'> <body>You bought <value><caps><amount></caps><body> for <money><caps><paid></caps><body>."
                    + " Your inventory has no room, so it waits in your mailbox."),
    BUY_REFUSED("buy.refused", "<etag:'ERROR'> <body>Something on this server stopped this purchase."),
    BUY_GONE("buy.gone", "<etag:'ERROR'> <body>That listing is gone."),
    BUY_WHOLE_LOT(
            "buy.whole-lot", "<etag:'ERROR'> <body>This lot sells whole: all <value><caps><lot></caps><body> at once."),
    BUY_NOT_ENOUGH("buy.not-enough", "<etag:'ERROR'> <body>Only <value><caps><left></caps><body> are left."),
    BUY_NOT_FOR_SALE("buy.not-for-sale", "<etag:'ERROR'> <body>That listing takes bids, not a price."),
    BUY_YOUR_OWN("buy.your-own", "<etag:'ERROR'> <body>You cannot buy your own listing."),
    BUY_CANNOT_AFFORD(
            "buy.cannot-afford",
            "<etag:'ERROR'> <body>It costs <money><caps><price></caps><body>, and you have <money><caps><balance></caps><body>."),
    BUY_PAYMENT_FAILED("buy.payment-failed", "<etag:'ERROR'> <body>The payment did not go through. Nothing was taken."),

    BID_LEADING(
            "bid.leading",
            "<tag:'AUCTION'> <body>You lead with <money><caps><amount></caps><body>. The auction ends in <value><caps><time></caps><body>."),
    BID_BEATEN(
            "bid.beaten",
            "<tag:'AUCTION'> <body>Your bid was beaten. The lead is <money><caps><leading></caps><body>. Your money is back with you; anything that could not be paid waits in your mailbox."),
    BID_REFUSED("bid.refused", "<etag:'ERROR'> <body>Something on this server stopped this bid."),
    BID_OUTBID(
            "bid.outbid",
            "<etag:'ERROR'> <body>Somebody offered more. The lead is <money><caps><leading></caps><body>."),
    BID_GONE("bid.gone", "<etag:'ERROR'> <body>That listing is gone."),
    BID_NOT_AN_AUCTION("bid.not-an-auction", "<etag:'ERROR'> <body>That listing has a price. Buy it instead."),
    BID_TOO_LATE("bid.too-late", "<etag:'ERROR'> <body>The auction is over."),
    BID_YOUR_OWN("bid.your-own", "<etag:'ERROR'> <body>You cannot bid on your own listing."),
    BID_ALREADY_WINNING(
            "bid.already-winning", "<etag:'ERROR'> <body>You lead already, with <money><caps><yours></caps><body>."),
    BID_WRONG_CURRENCY(
            "bid.wrong-currency", "<etag:'ERROR'> <body>The auction takes <value><caps><wanted></caps><body>."),
    BID_TOO_LOW("bid.too-low", "<etag:'ERROR'> <body>Offer <money><caps><least></caps><body> or more."),
    BID_CANNOT_AFFORD(
            "bid.cannot-afford",
            "<etag:'ERROR'> <body>The bid is <money><caps><offer></caps><body>, and you have <money><caps><balance></caps><body>."),
    BID_PAYMENT_FAILED("bid.payment-failed", "<etag:'ERROR'> <body>The payment did not go through. Nothing was taken."),

    AUCTION_SOLD("auction.sold", "<tag:'AUCTION'> <body>Your auction sold for <money><caps><earned></caps><body>."),
    AUCTION_WON("auction.won", "<tag:'AUCTION'> <body>You won the auction. The item is in your mailbox."),
    AUCTION_NOBODY_BID(
            "auction.nobody-bid", "<tag:'AUCTION'> <body>Nobody bid. <value><returned><body> went to your mailbox."),
    AUCTION_NOT_YET("auction.not-yet", "<etag:'ERROR'> <body>The auction ends in <value><caps><time></caps><body>."),

    ORDER_ORDERED(
            "order.ordered",
            "<tag:'AUCTION'> <body>Your order stands for <value><caps><amount></caps><body> at <money><caps><price></caps><body> each. <money><caps><held></caps><body> is held."),
    ORDER_NOTHING_TO_BUY("order.nothing-to-buy", "<etag:'ERROR'> <body>Hold the item you want to buy."),
    ORDER_TOO_MANY(
            "order.too-many",
            "<etag:'ERROR'> <body>You have <value><caps><limit></caps><body> orders already. Close one first."),
    ORDER_PRICE_TOO_LOW(
            "order.price-too-low", "<etag:'ERROR'> <body>The lowest price is <money><caps><limit></caps><body>."),
    ORDER_PRICE_TOO_HIGH(
            "order.price-too-high", "<etag:'ERROR'> <body>The highest price is <money><caps><limit></caps><body>."),
    ORDER_BAD_DURATION(
            "order.bad-duration",
            "<etag:'ERROR'> <body>An order may stand for <value><caps><limit></caps><body> at most."),
    ORDER_CANNOT_AFFORD(
            "order.cannot-afford",
            "<etag:'ERROR'> <body>The order costs <money><caps><total></caps><body>, and you have <money><caps><balance></caps><body>."),
    ORDER_PAYMENT_FAILED(
            "order.payment-failed", "<etag:'ERROR'> <body>The payment did not go through. Nothing was taken."),
    ORDER_NOT_ORDERED(
            "order.not-ordered", "<etag:'ERROR'> <body>The house could not write the order. Your money came back."),
    ORDER_CANCELLED(
            "order.cancelled",
            "<tag:'AUCTION'> <body>The order is closed. <money><caps><refunded></caps><body> came back to you."),
    ORDER_GONE("order.gone", "<etag:'ERROR'> <body>That order is gone."),
    ORDER_NOT_YOURS("order.not-yours", "<etag:'ERROR'> <body>That order is not yours."),
    ORDER_FILLED(
            "order.filled",
            "<tag:'AUCTION'> <body>You filled <value><units><body> and earned <money><caps><earned></caps><body>."),
    ORDER_WRONG_ITEM("order.wrong-item", "<etag:'ERROR'> <body>That order wants a different item."),
    ORDER_YOUR_OWN("order.your-own", "<etag:'ERROR'> <body>You cannot fill your own order."),
    ORDER_NOTHING_TO_FILL("order.nothing-to-fill", "<etag:'ERROR'> <body>That order is full already."),
    ORDER_ITEM_GONE("order.item-gone", "<etag:'ERROR'> <body>The item left your hand. The order is untouched."),
    ORDER_NOT_PAID(
            "order.not-paid",
            "<tag:'AUCTION'> <body>You gave <value><units><body>. The <money><caps><owed></caps><body> is in your mailbox."),

    MAILBOX_TOOK_ITEM("mailbox.took-item", "<tag:'AUCTION'> <body>You took <value><units><body> out of the mailbox."),
    MAILBOX_TOOK_MONEY(
            "mailbox.took-money",
            "<tag:'AUCTION'> <body>You took <money><caps><amount></caps><body> out of the mailbox."),
    MAILBOX_GONE("mailbox.gone", "<etag:'ERROR'> <body>That mailbox row is gone."),
    MAILBOX_NOT_YOURS("mailbox.not-yours", "<etag:'ERROR'> <body>That mailbox row is not yours."),
    MAILBOX_NO_ROOM("mailbox.no-room", "<etag:'ERROR'> <body>Make room for <value><units><body> first."),
    MAILBOX_COULD_NOT_PAY(
            "mailbox.could-not-pay",
            "<etag:'ERROR'> <body>The <money><caps><amount></caps><body> could not be paid. It stays in your mailbox."),

    WATCH_WATCHING(
            "watch.watching",
            "<tag:'AUCTION'> <body>The house will tell you when <value><caps><item></caps><body> is listed."),
    WATCH_ALREADY("watch.already", "<etag:'ERROR'> <body>You watch <value><caps><item></caps><body> already."),
    WATCH_TOO_MANY(
            "watch.too-many", "<etag:'ERROR'> <body>You watch <value><caps><limit></caps><body> things already."),
    WATCH_FORGOTTEN("watch.forgotten", "<tag:'AUCTION'> <body>You stopped watching <value><caps><item></caps><body>."),
    WATCH_GONE("watch.gone", "<etag:'ERROR'> <body>That watch is gone."),
    WATCH_NOT_YOURS("watch.not-yours", "<etag:'ERROR'> <body>That watch is not yours."),
    WATCH_LISTED(
            "watch.listed",
            "<tag:'AUCTION'> <body><value><caps><item></caps><body> is on the shelf for <money><caps><price></caps><body>."),

    ASK_SEARCH(
            "ask.search",
            "<tag:'AUCTION'> <body>Write in the chat what you look for. Write <value><stop><body> to stop."),
    ASK_PRICE("ask.price", "<tag:'AUCTION'> <body>Write the price in the chat. Write <value><stop><body> to stop."),
    ASK_UNITS(
            "ask.units",
            "<tag:'AUCTION'> <body>Write how many you offer, in the chat. Write <value><stop><body> to stop."),
    ASK_TIME(
            "ask.time",
            "<tag:'AUCTION'> <body>Write how long it stands, in the chat, as <value>30m<body>, <value>6h<body>"
                    + " or <value>2d<body>. Write <value><stop><body> to stop."),
    ASK_NOT_A_NUMBER("ask.not-a-number", "<etag:'ERROR'> <body>That is not a number. Nothing changed."),
    ASK_NOT_A_TIME(
            "ask.not-a-time",
            "<etag:'ERROR'> <body>That is not a length of time. Write <value>30m<body>, <value>6h<body> or"
                    + " <value>2d<body>."),
    ASK_STOPPED("ask.stopped", "<tag:'AUCTION'> <body>The house stopped asking."),
    ASK_TOO_LATE("ask.too-late", "<etag:'ERROR'> <body>You waited too long. The house stopped asking."),

    COMMAND_NO_PERMISSION("command.no-permission", "<etag:'ERROR'> <body>You do not have permission to do that."),

    COMMAND_PLAYER_ONLY("command.player-only", "<etag:'ERROR'> <body>Only a player can run this command."),
    COMMAND_INVALID_VALUE(
            "command.invalid-value",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>."),
    COMMAND_INVALID_VALUE_WHY(
            "command.invalid-value-why",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>: <subtext><reason>"),
    COMMAND_NOT_ONE_OF(
            "command.not-one-of",
            "<etag:'ERROR'> <body><value><input><body> is not a valid <value><argument><body>. Try one of <value><allowed><body>."),
    COMMAND_INVALID_ARGUMENT("command.invalid-argument", "<etag:'ERROR'> <body><detail>"),
    COMMAND_BAD_ARGUMENT("command.bad-argument", "<etag:'ERROR'> <body>That argument is not valid."),
    COMMAND_INTERNAL_ERROR(
            "command.internal-error",
            "<etag:'ERROR'> <body>Something went wrong while running this command. The console holds the reason."),
    COMMAND_ON_COOLDOWN(
            "command.on-cooldown", "<etag:'ERROR'> <body>Wait <value><time><body> before you use this again."),
    COMMAND_USAGE_HEADER("command.usage-header", "<h:'Usage'>"),
    COMMAND_HELP_HEADER(
            "command.help-header", "<h:'Help'> <dim>/<value><command> <dim>(<value><page><dim>/<value><pages><dim>)"),
    COMMAND_HELP_ENTRY("command.help-entry", "<value>/<command><dim><arguments> • <subtext><description>"),
    COMMAND_HELP_ENTRY_BARE("command.help-entry-bare", "<value>/<command><dim><arguments>"),
    COMMAND_HELP_FILL_HINT("command.help-fill-hint", "<subtext>Click to write this command."),
    COMMAND_HELP_PAGE_HINT("command.help-page-hint", "<subtext>Page <value><page>"),
    COMMAND_HELP_PREVIOUS("command.help-previous", "<value>« previous"),
    COMMAND_HELP_NEXT("command.help-next", "<value>next »"),

    HOUSE_MENU_MISSING(
            "house.menu-missing",
            "<etag:'ERROR'> <body>The <value><menu><body> window could not be read. The console holds the reason."),
    MENU_LORE_DESCRIPTION("menu.lore.description", "Description"),
    MENU_LORE_DETAILS("menu.lore.details", "Details"),
    MENU_BUTTON_PREVIOUS("menu.button.previous", "<accent>← Previous page"),
    MENU_BUTTON_NEXT("menu.button.next", "<accent>→ Next page"),
    MENU_BUTTON_BACK("menu.button.back", "<accent>« Back"),
    MENU_HOUSE_TITLE("menu.house.title", "Auction House"),
    MENU_HOUSE_TILE_TITLE("menu.house.tile.title", "<caps><item></caps>"),
    MENU_HOUSE_TILE_CRUMB("menu.house.tile.crumb", "<caps><category></caps>"),
    MENU_HOUSE_TILE_DESCRIPTION(
            "menu.house.tile.description", "One player put this up for sale.\nBuy it before the time runs out."),
    MENU_HOUSE_TILE_SELLER_LABEL("menu.house.tile.seller.label", "Sold by"),
    MENU_HOUSE_TILE_SELLER_VALUE("menu.house.tile.seller.value", "<seller>"),
    MENU_HOUSE_TILE_EACH_LABEL("menu.house.tile.each.label", "Each"),
    MENU_HOUSE_TILE_EACH_VALUE("menu.house.tile.each.value", "<money><caps><each></caps>"),
    MENU_HOUSE_TILE_LEFT_LABEL("menu.house.tile.left.label", "Left"),
    MENU_HOUSE_TILE_LEFT_VALUE("menu.house.tile.left.value", "<caps><left></caps>"),
    MENU_HOUSE_TILE_PRICE_LABEL("menu.house.tile.price.label", "All of it"),
    MENU_HOUSE_TILE_PRICE_VALUE("menu.house.tile.price.value", "<money><caps><price></caps>"),
    MENU_HOUSE_TILE_TIME_LABEL("menu.house.tile.time.label", "Ends in"),
    MENU_HOUSE_TILE_TIME_VALUE("menu.house.tile.time.value", "<caps><time></caps>"),
    MENU_HOUSE_TILE_ACTION("menu.house.tile.action", "<cta>Click<subtext> to see it"),
    MENU_HOUSE_EMPTY_TITLE("menu.house.empty.title", "Nothing is on the shelf"),
    MENU_HOUSE_EMPTY_CRUMB("menu.house.empty.crumb", "The house"),
    MENU_HOUSE_EMPTY_DESCRIPTION(
            "menu.house.empty.description", "No player sells anything now.\nBe the first to put an item here."),
    MENU_HOUSE_CATEGORIES_TITLE("menu.house.categories.title", "The tabs"),
    MENU_HOUSE_CATEGORIES_CRUMB("menu.house.categories.crumb", "The house"),
    MENU_HOUSE_CATEGORIES_DESCRIPTION(
            "menu.house.categories.description", "The shelf, cut into kinds.\nPick one to see only that kind."),
    MENU_HOUSE_CATEGORIES_ACTION("menu.house.categories.action", "<cta>Click<subtext> to see the tabs"),
    MENU_HOUSE_MINE_TITLE("menu.house.mine.title", "What you have here"),
    MENU_HOUSE_MINE_CRUMB("menu.house.mine.crumb", "The house"),
    MENU_HOUSE_MINE_DESCRIPTION(
            "menu.house.mine.description", "What you sell, what you bid on,\nand what you asked the house for."),
    MENU_HOUSE_MINE_ACTION("menu.house.mine.action", "<cta>Click<subtext> to see it"),
    MENU_HOUSE_SORT_TITLE("menu.house.sort.title", "The order"),
    MENU_HOUSE_SORT_CRUMB("menu.house.sort.crumb", "The house"),
    MENU_HOUSE_SORT_DESCRIPTION(
            "menu.house.sort.description", "The order the shelf is read in.\nThe newest first, or the oldest."),
    MENU_HOUSE_SORT_NOW_LABEL("menu.house.sort.now.label", "Now"),
    MENU_HOUSE_SORT_NOW_VALUE("menu.house.sort.now.value", "<caps><sort></caps>"),
    MENU_HOUSE_SORT_ACTION(
            "menu.house.sort.action",
            "<cta>Left click<subtext> for the oldest first\n<cta>Right click<subtext> for the newest first"),
    MENU_HOUSE_SEARCH_TITLE("menu.house.search.title", "Look for something"),
    MENU_HOUSE_SEARCH_CRUMB("menu.house.search.crumb", "The house"),
    MENU_HOUSE_SEARCH_DESCRIPTION(
            "menu.house.search.description", "Ask the shelf for one thing.\nThe window closes while you write."),
    MENU_HOUSE_SEARCH_ACTION("menu.house.search.action", "<cta>Click<subtext>, then write it in the chat"),
    MENU_HOUSE_MAILBOX_TITLE("menu.house.mailbox.title", "Your mailbox"),
    MENU_HOUSE_MAILBOX_CRUMB("menu.house.mailbox.crumb", "The house"),
    MENU_HOUSE_MAILBOX_DESCRIPTION(
            "menu.house.mailbox.description", "The house keeps what it owes you.\nAn item, or the money of a sale."),
    MENU_HOUSE_MAILBOX_ACTION("menu.house.mailbox.action", "<cta>Click<subtext> to open it"),
    MENU_LISTING_TITLE("menu.listing.title", "Listing"),
    MENU_LISTING_ITEM_TITLE("menu.listing.item.title", "<caps><item></caps>"),
    MENU_LISTING_ITEM_CRUMB("menu.listing.item.crumb", "On the shelf"),
    MENU_LISTING_ITEM_DESCRIPTION(
            "menu.listing.item.description", "What you are looking at.\nRead it, then buy or bid."),
    MENU_LISTING_ITEM_SELLER_LABEL("menu.listing.item.seller.label", "Sold by"),
    MENU_LISTING_ITEM_SELLER_VALUE("menu.listing.item.seller.value", "<seller>"),
    MENU_LISTING_ITEM_EACH_LABEL("menu.listing.item.each.label", "Each"),
    MENU_LISTING_ITEM_EACH_VALUE("menu.listing.item.each.value", "<money><caps><each></caps>"),
    MENU_LISTING_ITEM_LEFT_LABEL("menu.listing.item.left.label", "Left"),
    MENU_LISTING_ITEM_LEFT_VALUE("menu.listing.item.left.value", "<caps><left></caps>"),
    MENU_LISTING_ITEM_PRICE_LABEL("menu.listing.item.price.label", "All of it"),
    MENU_LISTING_ITEM_PRICE_VALUE("menu.listing.item.price.value", "<money><caps><price></caps>"),
    MENU_LISTING_ITEM_TIME_LABEL("menu.listing.item.time.label", "Ends in"),
    MENU_LISTING_ITEM_TIME_VALUE("menu.listing.item.time.value", "<caps><time></caps>"),
    MENU_LISTING_BUY_ALL_TITLE("menu.listing.buy-all.title", "Buy all of it"),
    MENU_LISTING_BUY_ALL_CRUMB("menu.listing.buy-all.crumb", "The price"),
    MENU_LISTING_BUY_ALL_DESCRIPTION(
            "menu.listing.buy-all.description", "Every one that is left, in one go.\nThe house pays the seller."),
    MENU_LISTING_BUY_ALL_PRICE_LABEL("menu.listing.buy-all.price.label", "All of it"),
    MENU_LISTING_BUY_ALL_PRICE_VALUE("menu.listing.buy-all.price.value", "<money><caps><price></caps>"),
    MENU_LISTING_BUY_ALL_LEFT_LABEL("menu.listing.buy-all.left.label", "Left"),
    MENU_LISTING_BUY_ALL_LEFT_VALUE("menu.listing.buy-all.left.value", "<caps><left></caps>"),
    MENU_LISTING_BUY_ALL_ACTION("menu.listing.buy-all.action", "<cta>Click<subtext> to buy all of it"),
    MENU_LISTING_BUY_ONE_TITLE("menu.listing.buy-one.title", "Buy one"),
    MENU_LISTING_BUY_ONE_CRUMB("menu.listing.buy-one.crumb", "The price"),
    MENU_LISTING_BUY_ONE_DESCRIPTION(
            "menu.listing.buy-one.description", "One of them, and the rest stays.\nOnly a lot the seller split."),
    MENU_LISTING_BUY_ONE_EACH_LABEL("menu.listing.buy-one.each.label", "Each"),
    MENU_LISTING_BUY_ONE_EACH_VALUE("menu.listing.buy-one.each.value", "<money><caps><each></caps>"),
    MENU_LISTING_BUY_ONE_ACTION("menu.listing.buy-one.action", "<cta>Click<subtext> to buy one"),
    MENU_LISTING_BID_LEADING_TITLE("menu.listing.bid-leading.title", "<money>You Lead"),
    MENU_LISTING_BID_LEADING_CRUMB("menu.listing.bid-leading.crumb", "The auction"),
    MENU_LISTING_BID_LEADING_DESCRIPTION(
            "menu.listing.bid-leading.description",
            "Your bid is the one to beat.\nYou hear of it if someone passes it."),
    MENU_LISTING_BID_LEADING_LEADING_LABEL("menu.listing.bid-leading.leading.label", "Your bid"),
    MENU_LISTING_BID_LEADING_LEADING_VALUE("menu.listing.bid-leading.leading.value", "<money><caps><leading></caps>"),
    MENU_LISTING_BID_LEADING_TIME_LABEL("menu.listing.bid-leading.time.label", "Ends in"),
    MENU_LISTING_BID_LEADING_TIME_VALUE("menu.listing.bid-leading.time.value", "<caps><time></caps>"),
    MENU_LISTING_BID_TITLE("menu.listing.bid.title", "Bid"),
    MENU_LISTING_BID_CRUMB("menu.listing.bid.crumb", "The auction"),
    MENU_LISTING_BID_DESCRIPTION(
            "menu.listing.bid.description", "The house works out the next step.\nYour money is held until it ends."),
    MENU_LISTING_BID_OFFER_LABEL("menu.listing.bid.offer.label", "Your bid"),
    MENU_LISTING_BID_OFFER_VALUE("menu.listing.bid.offer.value", "<money><caps><next></caps>"),
    MENU_LISTING_BID_LEADING_LABEL("menu.listing.bid.leading.label", "To beat"),
    MENU_LISTING_BID_LEADING_VALUE("menu.listing.bid.leading.value", "<money><caps><leading></caps>"),
    MENU_LISTING_BID_LEADER_LABEL("menu.listing.bid.leader.label", "Leading"),
    MENU_LISTING_BID_LEADER_VALUE("menu.listing.bid.leader.value", "<leader>"),
    MENU_LISTING_BID_TIME_LABEL("menu.listing.bid.time.label", "Ends in"),
    MENU_LISTING_BID_TIME_VALUE("menu.listing.bid.time.value", "<caps><time></caps>"),
    MENU_LISTING_BID_ACTION("menu.listing.bid.action", "<cta>Click<subtext> to bid"),
    MENU_LISTING_MINE_TITLE("menu.listing.mine.title", "This one is yours"),
    MENU_LISTING_MINE_CRUMB("menu.listing.mine.crumb", "Your listing"),
    MENU_LISTING_MINE_DESCRIPTION(
            "menu.listing.mine.description", "You cannot buy your own listing.\nThe cancel command takes it off."),
    MENU_MAILBOX_TITLE("menu.mailbox.title", "Mailbox"),
    MENU_MAILBOX_ROW_TITLE("menu.mailbox.row.title", "<caps><reason></caps>"),
    MENU_MAILBOX_ROW_CRUMB("menu.mailbox.row.crumb", "Waiting for you"),
    MENU_MAILBOX_ROW_DESCRIPTION(
            "menu.mailbox.row.description", "The house holds this until you\ntake it. Nothing here expires."),
    MENU_MAILBOX_ROW_HOLDING_LABEL("menu.mailbox.row.holding.label", "Waiting"),
    MENU_MAILBOX_ROW_HOLDING_VALUE("menu.mailbox.row.holding.value", "<caps><holding></caps>"),
    MENU_MAILBOX_ROW_ACTION("menu.mailbox.row.action", "<cta>Click<subtext> to take it"),
    MENU_MAILBOX_EMPTY_TITLE("menu.mailbox.empty.title", "Nothing is waiting"),
    MENU_MAILBOX_EMPTY_CRUMB("menu.mailbox.empty.crumb", "Mailbox"),
    MENU_MAILBOX_EMPTY_DESCRIPTION(
            "menu.mailbox.empty.description", "Everything the house owed you\nis already yours."),
    MENU_MINE_TITLE("menu.mine.title", "What You Sell"),
    MENU_MINE_ROW_TITLE("menu.mine.row.title", "<caps><item></caps>"),
    MENU_MINE_ROW_CRUMB("menu.mine.row.crumb", "On the shelf"),
    MENU_MINE_ROW_DESCRIPTION("menu.mine.row.description", "One of your listings.\nOpen it, or take it off the shelf."),
    MENU_MINE_ROW_EACH_LABEL("menu.mine.row.each.label", "Each"),
    MENU_MINE_ROW_EACH_VALUE("menu.mine.row.each.value", "<money><caps><each></caps>"),
    MENU_MINE_ROW_LEFT_LABEL("menu.mine.row.left.label", "Left"),
    MENU_MINE_ROW_LEFT_VALUE("menu.mine.row.left.value", "<caps><left></caps>"),
    MENU_MINE_ROW_PRICE_LABEL("menu.mine.row.price.label", "All of it"),
    MENU_MINE_ROW_PRICE_VALUE("menu.mine.row.price.value", "<money><caps><price></caps>"),
    MENU_MINE_ROW_TIME_LABEL("menu.mine.row.time.label", "Ends in"),
    MENU_MINE_ROW_TIME_VALUE("menu.mine.row.time.value", "<caps><time></caps>"),
    MENU_MINE_ROW_ACTION(
            "menu.mine.row.action", "<cta>Left click<subtext> to open it\n<cta>Right click<subtext> to take it off"),
    MENU_MINE_EMPTY_TITLE("menu.mine.empty.title", "You sell nothing"),
    MENU_MINE_EMPTY_CRUMB("menu.mine.empty.crumb", "Your things"),
    MENU_MINE_EMPTY_DESCRIPTION(
            "menu.mine.empty.description", "Hold an item and use the sell\ncommand to put one here."),
    MENU_MINE_TAB_LISTINGS_TITLE("menu.mine.tab.listings.title", "What you sell"),
    MENU_MINE_TAB_LISTINGS_CRUMB("menu.mine.tab.listings.crumb", "Your things"),
    MENU_MINE_TAB_LISTINGS_DESCRIPTION("menu.mine.tab.listings.description", "Everything you have on the shelf."),
    MENU_MINE_TAB_LISTINGS_HERE_LABEL("menu.mine.tab.listings.here.label", "State"),
    MENU_MINE_TAB_LISTINGS_HERE_VALUE("menu.mine.tab.listings.here.value", "<good>You are here"),
    MENU_MINE_TAB_LISTINGS_ACTION("menu.mine.tab.listings.action", "<cta>Click<subtext> to open it"),
    MENU_MINE_TAB_BIDS_TITLE("menu.mine.tab.bids.title", "What you bid on"),
    MENU_MINE_TAB_BIDS_CRUMB("menu.mine.tab.bids.crumb", "Your things"),
    MENU_MINE_TAB_BIDS_DESCRIPTION("menu.mine.tab.bids.description", "Every auction you are leading."),
    MENU_MINE_TAB_BIDS_HERE_LABEL("menu.mine.tab.bids.here.label", "State"),
    MENU_MINE_TAB_BIDS_HERE_VALUE("menu.mine.tab.bids.here.value", "<good>You are here"),
    MENU_MINE_TAB_BIDS_ACTION("menu.mine.tab.bids.action", "<cta>Click<subtext> to open it"),
    MENU_MINE_TAB_ORDERS_TITLE("menu.mine.tab.orders.title", "What you asked for"),
    MENU_MINE_TAB_ORDERS_CRUMB("menu.mine.tab.orders.crumb", "Your things"),
    MENU_MINE_TAB_ORDERS_DESCRIPTION("menu.mine.tab.orders.description", "Every order you have open."),
    MENU_MINE_TAB_ORDERS_HERE_LABEL("menu.mine.tab.orders.here.label", "State"),
    MENU_MINE_TAB_ORDERS_HERE_VALUE("menu.mine.tab.orders.here.value", "<good>You are here"),
    MENU_MINE_TAB_ORDERS_ACTION("menu.mine.tab.orders.action", "<cta>Click<subtext> to open it"),
    MENU_BIDS_TITLE("menu.bids.title", "What You Bid On"),
    MENU_BIDS_ROW_TITLE("menu.bids.row.title", "<caps><item></caps>"),
    MENU_BIDS_ROW_CRUMB("menu.bids.row.crumb", "You lead"),
    MENU_BIDS_ROW_DESCRIPTION(
            "menu.bids.row.description", "An auction you are leading.\nYour money is held until it ends."),
    MENU_BIDS_ROW_SELLER_LABEL("menu.bids.row.seller.label", "Sold by"),
    MENU_BIDS_ROW_SELLER_VALUE("menu.bids.row.seller.value", "<seller>"),
    MENU_BIDS_ROW_YOURS_LABEL("menu.bids.row.yours.label", "Your bid"),
    MENU_BIDS_ROW_YOURS_VALUE("menu.bids.row.yours.value", "<money><caps><bid></caps>"),
    MENU_BIDS_ROW_TIME_LABEL("menu.bids.row.time.label", "Ends in"),
    MENU_BIDS_ROW_TIME_VALUE("menu.bids.row.time.value", "<caps><time></caps>"),
    MENU_BIDS_ROW_ACTION("menu.bids.row.action", "<cta>Click<subtext> to see it"),
    MENU_BIDS_EMPTY_TITLE("menu.bids.empty.title", "You lead no auction"),
    MENU_BIDS_EMPTY_CRUMB("menu.bids.empty.crumb", "Your things"),
    MENU_BIDS_EMPTY_DESCRIPTION(
            "menu.bids.empty.description", "A bid that was beaten is money\nthe house already gave back."),
    MENU_ORDERS_TITLE("menu.orders.title", "What You Asked For"),
    MENU_ORDERS_ROW_TITLE("menu.orders.row.title", "<caps><item></caps>"),
    MENU_ORDERS_ROW_CRUMB("menu.orders.row.crumb", "Your order"),
    MENU_ORDERS_ROW_DESCRIPTION(
            "menu.orders.row.description", "The house holds your money until\na seller answers this."),
    MENU_ORDERS_ROW_MATCH_LABEL("menu.orders.row.match.label", "How close"),
    MENU_ORDERS_ROW_MATCH_VALUE("menu.orders.row.match.value", "<caps><match></caps>"),
    MENU_ORDERS_ROW_LEFT_LABEL("menu.orders.row.left.label", "Left"),
    MENU_ORDERS_ROW_LEFT_VALUE("menu.orders.row.left.value", "<caps><left></caps>"),
    MENU_ORDERS_ROW_EACH_LABEL("menu.orders.row.each.label", "Each"),
    MENU_ORDERS_ROW_EACH_VALUE("menu.orders.row.each.value", "<money><caps><each></caps>"),
    MENU_ORDERS_ROW_PRICE_LABEL("menu.orders.row.price.label", "Held"),
    MENU_ORDERS_ROW_PRICE_VALUE("menu.orders.row.price.value", "<money><caps><price></caps>"),
    MENU_ORDERS_ROW_TIME_LABEL("menu.orders.row.time.label", "Ends in"),
    MENU_ORDERS_ROW_TIME_VALUE("menu.orders.row.time.value", "<caps><time></caps>"),
    MENU_ORDERS_ROW_ACTION("menu.orders.row.action", "<cta>Right click<subtext> to take it back"),
    MENU_ORDERS_EMPTY_TITLE("menu.orders.empty.title", "You asked for nothing"),
    MENU_ORDERS_EMPTY_CRUMB("menu.orders.empty.crumb", "Your things"),
    MENU_ORDERS_EMPTY_DESCRIPTION(
            "menu.orders.empty.description", "An order waits for a seller,\nand pays the moment one comes."),
    MENU_CATEGORY_TITLE("menu.category.title", "The Tabs"),
    MENU_CATEGORY_ROW_TITLE("menu.category.row.title", "<name>"),
    MENU_CATEGORY_ROW_CRUMB("menu.category.row.crumb", "The tabs"),
    MENU_CATEGORY_ROW_DESCRIPTION("menu.category.row.description", "One kind of thing on the shelf."),
    MENU_CATEGORY_ROW_ACTION("menu.category.row.action", "<cta>Click<subtext> to see this kind"),
    MENU_CATEGORY_ALL_TITLE("menu.category.all.title", "Everything"),
    MENU_CATEGORY_ALL_CRUMB("menu.category.all.crumb", "The tabs"),
    MENU_CATEGORY_ALL_DESCRIPTION("menu.category.all.description", "The whole shelf, every kind\nof thing at once."),
    MENU_CATEGORY_ALL_ACTION("menu.category.all.action", "<cta>Click<subtext> to see the whole shelf"),
    MENU_SEARCH_TITLE("menu.search.title", "Looking for <text>"),
    MENU_SEARCH_ASKED_TITLE("menu.search.asked.title", "<text>"),
    MENU_SEARCH_ASKED_CRUMB("menu.search.asked.crumb", "You looked for"),
    MENU_SEARCH_ASKED_DESCRIPTION("menu.search.asked.description", "What you asked the shelf for."),
    MENU_SEARCH_ASKED_FOUND_LABEL("menu.search.asked.found.label", "Found"),
    MENU_SEARCH_ASKED_FOUND_VALUE("menu.search.asked.found.value", "<found>"),
    MENU_SEARCH_EMPTY_TITLE("menu.search.empty.title", "Nothing answers that"),
    MENU_SEARCH_EMPTY_CRUMB("menu.search.empty.crumb", "The search"),
    MENU_SEARCH_EMPTY_DESCRIPTION(
            "menu.search.empty.description", "The house has nothing like it\non the shelf right now."),
    MENU_PROFILE_TITLE("menu.profile.title", "Seller <who>"),
    MENU_PROFILE_WHO_TITLE("menu.profile.who.title", "<who>"),
    MENU_PROFILE_WHO_CRUMB("menu.profile.who.crumb", "The seller"),
    MENU_PROFILE_WHO_DESCRIPTION(
            "menu.profile.who.description", "What this player has here,\nand what they have finished."),
    MENU_PROFILE_WHO_LISTED_LABEL("menu.profile.who.listed.label", "On the shelf"),
    MENU_PROFILE_WHO_LISTED_VALUE("menu.profile.who.listed.value", "<found>"),
    MENU_PROFILE_WHO_SALES_LABEL("menu.profile.who.sales.label", "Sales"),
    MENU_PROFILE_WHO_SALES_VALUE("menu.profile.who.sales.value", "<sales>"),
    MENU_PROFILE_WHO_EARNED_LABEL("menu.profile.who.earned.label", "Earned"),
    MENU_PROFILE_WHO_EARNED_VALUE("menu.profile.who.earned.value", "<money><caps><earned></caps>"),
    MENU_PROFILE_EMPTY_TITLE("menu.profile.empty.title", "This seller has nothing here"),
    MENU_PROFILE_EMPTY_CRUMB("menu.profile.empty.crumb", "The seller"),
    MENU_PROFILE_EMPTY_DESCRIPTION("menu.profile.empty.description", "Nothing of theirs is on the\nshelf right now."),
    MENU_HISTORY_TITLE("menu.history.title", "What It Sells For"),
    MENU_HISTORY_ROW_TITLE("menu.history.row.title", "<caps><item></caps>"),
    MENU_HISTORY_ROW_CRUMB("menu.history.row.crumb", "A finished sale"),
    MENU_HISTORY_ROW_DESCRIPTION("menu.history.row.description", "What one sale of this item\nfinished at."),
    MENU_HISTORY_ROW_UNITS_LABEL("menu.history.row.units.label", "How many"),
    MENU_HISTORY_ROW_UNITS_VALUE("menu.history.row.units.value", "<units>"),
    MENU_HISTORY_ROW_EACH_LABEL("menu.history.row.each.label", "Each"),
    MENU_HISTORY_ROW_EACH_VALUE("menu.history.row.each.value", "<money><caps><each></caps>"),
    MENU_HISTORY_ROW_PRICE_LABEL("menu.history.row.price.label", "All of it"),
    MENU_HISTORY_ROW_PRICE_VALUE("menu.history.row.price.value", "<money><caps><price></caps>"),
    MENU_HISTORY_ROW_WHEN_LABEL("menu.history.row.when.label", "Sold"),
    MENU_HISTORY_ROW_WHEN_VALUE("menu.history.row.when.value", "<caps><time></caps><subtext> ago"),
    MENU_HISTORY_EMPTY_TITLE("menu.history.empty.title", "No sale is written down"),
    MENU_HISTORY_EMPTY_CRUMB("menu.history.empty.crumb", "The prices"),
    MENU_HISTORY_EMPTY_DESCRIPTION(
            "menu.history.empty.description", "The house writes a price down\nwhen a sale finishes."),
    MENU_HISTORY_ITEM_TITLE("menu.history.item.title", "<caps><item></caps>"),
    MENU_HISTORY_ITEM_CRUMB("menu.history.item.crumb", "Looking at"),
    MENU_HISTORY_ITEM_DESCRIPTION("menu.history.item.description", "The item these prices are for."),
    MENU_HISTORY_ITEM_FOUND_LABEL("menu.history.item.found.label", "Sales"),
    MENU_HISTORY_ITEM_FOUND_VALUE("menu.history.item.found.value", "<found>"),
    MENU_WATCH_TITLE("menu.watch.title", "What You Watch"),
    MENU_WATCH_ROW_TITLE("menu.watch.row.title", "<caps><item></caps>"),
    MENU_WATCH_ROW_CRUMB("menu.watch.row.crumb", "Watching"),
    MENU_WATCH_ROW_DESCRIPTION(
            "menu.watch.row.description", "The house tells you when one\nof these reaches the shelf."),
    MENU_WATCH_ROW_MATCH_LABEL("menu.watch.row.match.label", "How close"),
    MENU_WATCH_ROW_MATCH_VALUE("menu.watch.row.match.value", "<caps><match></caps>"),
    MENU_WATCH_ROW_WHEN_LABEL("menu.watch.row.when.label", "Since"),
    MENU_WATCH_ROW_WHEN_VALUE("menu.watch.row.when.value", "<caps><time></caps>"),
    MENU_WATCH_ROW_ACTION("menu.watch.row.action", "<cta>Right click<subtext> to forget it"),
    MENU_WATCH_EMPTY_TITLE("menu.watch.empty.title", "You watch nothing"),
    MENU_WATCH_EMPTY_CRUMB("menu.watch.empty.crumb", "Watching"),
    MENU_WATCH_EMPTY_DESCRIPTION(
            "menu.watch.empty.description", "Hold an item and add it here\nto hear when one arrives."),
    MENU_WATCH_ADD_TITLE("menu.watch.add.title", "Watch what you hold"),
    MENU_WATCH_ADD_CRUMB("menu.watch.add.crumb", "Watching"),
    MENU_WATCH_ADD_DESCRIPTION(
            "menu.watch.add.description", "The house reads the item in\nyour hand and waits for it."),
    MENU_WATCH_ADD_ACTION(
            "menu.watch.add.action",
            "<cta>Click<subtext> for the same material\n<cta>Right click<subtext> for the same "
                    + "enchantments\n<cta>Shift click<subtext> for exactly this item"),
    MENU_SELL_TITLE("menu.sell.title", "Sell"),
    MENU_SELL_ITEM_TITLE("menu.sell.item.title", "<caps><item></caps>"),
    MENU_SELL_ITEM_CRUMB("menu.sell.item.crumb", "You are selling"),
    MENU_SELL_ITEM_DESCRIPTION("menu.sell.item.description", "The item you are putting on\nthe shelf."),
    MENU_SELL_ITEM_UNITS_LABEL("menu.sell.item.units.label", "How many"),
    MENU_SELL_ITEM_UNITS_VALUE("menu.sell.item.units.value", "<units><subtext> of <value><held>"),
    MENU_SELL_ITEM_TIME_LABEL("menu.sell.item.time.label", "Stands for"),
    MENU_SELL_ITEM_TIME_VALUE("menu.sell.item.time.value", "<caps><time></caps>"),
    MENU_SELL_PRICE_DOWN_TITLE("menu.sell.price-down.title", "Lower the price"),
    MENU_SELL_PRICE_DOWN_CRUMB("menu.sell.price-down.crumb", "The price"),
    MENU_SELL_PRICE_DOWN_DESCRIPTION("menu.sell.price-down.description", "Take money off what one\nof them costs."),
    MENU_SELL_PRICE_DOWN_ACTION(
            "menu.sell.price-down.action",
            "<cta>Click<subtext> for 1\n<cta>Right click<subtext> for 10\n<cta>Shift click<subtext> for "
                    + "100\n<cta>Shift right click<subtext> for 1000"),
    MENU_SELL_PRICE_TITLE("menu.sell.price.title", "What it costs"),
    MENU_SELL_PRICE_CRUMB("menu.sell.price.crumb", "The price"),
    MENU_SELL_PRICE_DESCRIPTION("menu.sell.price.description", "What one of them costs, and\nwhat the money is."),
    MENU_SELL_PRICE_EACH_LABEL("menu.sell.price.each.label", "Each"),
    MENU_SELL_PRICE_EACH_VALUE("menu.sell.price.each.value", "<money><caps><price></caps>"),
    MENU_SELL_PRICE_TOTAL_LABEL("menu.sell.price.total.label", "All of it"),
    MENU_SELL_PRICE_TOTAL_VALUE("menu.sell.price.total.value", "<money><caps><total></caps>"),
    MENU_SELL_PRICE_CURRENCY_LABEL("menu.sell.price.currency.label", "Money"),
    MENU_SELL_PRICE_CURRENCY_VALUE("menu.sell.price.currency.value", "<caps><currency></caps>"),
    MENU_SELL_PRICE_ACTION(
            "menu.sell.price.action",
            "<cta>Click<subtext> for another currency\n<cta>Right click<subtext> to write the price"),
    MENU_SELL_PRICE_UP_TITLE("menu.sell.price-up.title", "Raise the price"),
    MENU_SELL_PRICE_UP_CRUMB("menu.sell.price-up.crumb", "The price"),
    MENU_SELL_PRICE_UP_DESCRIPTION("menu.sell.price-up.description", "Add money to what one\nof them costs."),
    MENU_SELL_PRICE_UP_ACTION(
            "menu.sell.price-up.action",
            "<cta>Click<subtext> for 1\n<cta>Right click<subtext> for 10\n<cta>Shift click<subtext> for "
                    + "100\n<cta>Shift right click<subtext> for 1000"),
    MENU_SELL_UNITS_DOWN_TITLE("menu.sell.units-down.title", "Offer fewer"),
    MENU_SELL_UNITS_DOWN_CRUMB("menu.sell.units-down.crumb", "How many"),
    MENU_SELL_UNITS_DOWN_DESCRIPTION("menu.sell.units-down.description", "Keep more of the stack\nin your hand."),
    MENU_SELL_UNITS_DOWN_ACTION(
            "menu.sell.units-down.action", "<cta>Click<subtext> for 1\n<cta>Shift click<subtext> for 16"),
    MENU_SELL_UNITS_TITLE("menu.sell.units.title", "What you offer"),
    MENU_SELL_UNITS_CRUMB("menu.sell.units.crumb", "How many"),
    MENU_SELL_UNITS_DESCRIPTION("menu.sell.units.description", "How much of the stack you\nput on the shelf."),
    MENU_SELL_UNITS_OFFERED_LABEL("menu.sell.units.offered.label", "Offering"),
    MENU_SELL_UNITS_OFFERED_VALUE("menu.sell.units.offered.value", "<units><subtext> of <value><held>"),
    MENU_SELL_UNITS_ACTION("menu.sell.units.action", "<cta>Click<subtext> to write how many"),
    MENU_SELL_UNITS_UP_TITLE("menu.sell.units-up.title", "Offer more"),
    MENU_SELL_UNITS_UP_CRUMB("menu.sell.units-up.crumb", "How many"),
    MENU_SELL_UNITS_UP_DESCRIPTION("menu.sell.units-up.description", "Put more of the stack\non the shelf."),
    MENU_SELL_UNITS_UP_ACTION(
            "menu.sell.units-up.action", "<cta>Click<subtext> for 1\n<cta>Shift click<subtext> for 16"),
    MENU_SELL_KIND_FIXED_TITLE("menu.sell.kind.fixed.title", "At a price"),
    MENU_SELL_KIND_FIXED_CRUMB("menu.sell.kind.fixed.crumb", "How it sells"),
    MENU_SELL_KIND_FIXED_DESCRIPTION(
            "menu.sell.kind.fixed.description", "Anybody who pays the price\ntakes it at once."),
    MENU_SELL_KIND_FIXED_ACTION("menu.sell.kind.fixed.action", "<cta>Click<subtext> to sell to the highest offer"),
    MENU_SELL_KIND_AUCTION_TITLE("menu.sell.kind.auction.title", "To the highest offer"),
    MENU_SELL_KIND_AUCTION_CRUMB("menu.sell.kind.auction.crumb", "How it sells"),
    MENU_SELL_KIND_AUCTION_DESCRIPTION(
            "menu.sell.kind.auction.description", "Players bid, and the highest\noffer takes it at the end."),
    MENU_SELL_KIND_AUCTION_ACTION("menu.sell.kind.auction.action", "<cta>Click<subtext> to sell at a price"),
    MENU_SELL_TIME_TITLE("menu.sell.time.title", "How long it stands"),
    MENU_SELL_TIME_CRUMB("menu.sell.time.crumb", "How long"),
    MENU_SELL_TIME_DESCRIPTION("menu.sell.time.description", "How long it stands on the\nshelf before it comes back."),
    MENU_SELL_TIME_STANDS_LABEL("menu.sell.time.stands.label", "Stands for"),
    MENU_SELL_TIME_STANDS_VALUE("menu.sell.time.stands.value", "<caps><time></caps>"),
    MENU_SELL_TIME_ACTION(
            "menu.sell.time.action",
            "<cta>Click<subtext> for an hour\n<cta>Right click<subtext> for twelve hours\n<cta>Shift "
                    + "click<subtext> for a day\n<cta>Shift right click<subtext> to write it"),
    MENU_SELL_RETAIL_OFF_TITLE("menu.sell.retail.off.title", "As one lot"),
    MENU_SELL_RETAIL_OFF_CRUMB("menu.sell.retail.off.crumb", "How it sells"),
    MENU_SELL_RETAIL_OFF_DESCRIPTION(
            "menu.sell.retail.off.description", "The whole stack goes to one\nbuyer, all at once."),
    MENU_SELL_RETAIL_OFF_ACTION("menu.sell.retail.off.action", "<cta>Click<subtext> to offer it in parts"),
    MENU_SELL_RETAIL_ON_TITLE("menu.sell.retail.on.title", "In parts"),
    MENU_SELL_RETAIL_ON_CRUMB("menu.sell.retail.on.crumb", "How it sells"),
    MENU_SELL_RETAIL_ON_DESCRIPTION(
            "menu.sell.retail.on.description", "A buyer may take one, and the\nrest stays on the shelf."),
    MENU_SELL_RETAIL_ON_ACTION("menu.sell.retail.on.action", "<cta>Click<subtext> to offer it as one lot"),
    MENU_SELL_CONFIRM_TITLE("menu.sell.confirm.title", "Put it on the shelf"),
    MENU_SELL_CONFIRM_CRUMB("menu.sell.confirm.crumb", "Sell"),
    MENU_SELL_CONFIRM_DESCRIPTION(
            "menu.sell.confirm.description", "The item leaves your hand and\nthe house holds it."),
    MENU_SELL_CONFIRM_TOTAL_LABEL("menu.sell.confirm.total.label", "All of it"),
    MENU_SELL_CONFIRM_TOTAL_VALUE("menu.sell.confirm.total.value", "<money><caps><total></caps>"),
    MENU_SELL_CONFIRM_ACTION("menu.sell.confirm.action", "<cta>Click<subtext> to list it"),
    MENU_ORDER_TITLE("menu.order.title", "Ask For It"),
    MENU_ORDER_ITEM_TITLE("menu.order.item.title", "<caps><item></caps>"),
    MENU_ORDER_ITEM_CRUMB("menu.order.item.crumb", "You are asking for"),
    MENU_ORDER_ITEM_DESCRIPTION("menu.order.item.description", "The item you are asking the\nhouse for."),
    MENU_ORDER_ITEM_UNITS_LABEL("menu.order.item.units.label", "How many"),
    MENU_ORDER_ITEM_UNITS_VALUE("menu.order.item.units.value", "<units>"),
    MENU_ORDER_ITEM_TIME_LABEL("menu.order.item.time.label", "Stands for"),
    MENU_ORDER_ITEM_TIME_VALUE("menu.order.item.time.value", "<caps><time></caps>"),
    MENU_ORDER_PRICE_DOWN_TITLE("menu.order.price-down.title", "Offer less"),
    MENU_ORDER_PRICE_DOWN_CRUMB("menu.order.price-down.crumb", "Your offer"),
    MENU_ORDER_PRICE_DOWN_DESCRIPTION("menu.order.price-down.description", "Take money off what you\noffer for one."),
    MENU_ORDER_PRICE_DOWN_ACTION(
            "menu.order.price-down.action",
            "<cta>Click<subtext> for 1\n<cta>Right click<subtext> for 10\n<cta>Shift click<subtext> for "
                    + "100\n<cta>Shift right click<subtext> for 1000"),
    MENU_ORDER_PRICE_TITLE("menu.order.price.title", "What you pay"),
    MENU_ORDER_PRICE_CRUMB("menu.order.price.crumb", "Your offer"),
    MENU_ORDER_PRICE_DESCRIPTION("menu.order.price.description", "What you pay for one, and\nwhat the money is."),
    MENU_ORDER_PRICE_EACH_LABEL("menu.order.price.each.label", "Each"),
    MENU_ORDER_PRICE_EACH_VALUE("menu.order.price.each.value", "<money><caps><price></caps>"),
    MENU_ORDER_PRICE_TOTAL_LABEL("menu.order.price.total.label", "The house holds"),
    MENU_ORDER_PRICE_TOTAL_VALUE("menu.order.price.total.value", "<money><caps><total></caps>"),
    MENU_ORDER_PRICE_CURRENCY_LABEL("menu.order.price.currency.label", "Money"),
    MENU_ORDER_PRICE_CURRENCY_VALUE("menu.order.price.currency.value", "<caps><currency></caps>"),
    MENU_ORDER_PRICE_ACTION(
            "menu.order.price.action",
            "<cta>Click<subtext> for another currency\n<cta>Right click<subtext> to write the price"),
    MENU_ORDER_PRICE_UP_TITLE("menu.order.price-up.title", "Offer more"),
    MENU_ORDER_PRICE_UP_CRUMB("menu.order.price-up.crumb", "Your offer"),
    MENU_ORDER_PRICE_UP_DESCRIPTION("menu.order.price-up.description", "Add money to what you\noffer for one."),
    MENU_ORDER_PRICE_UP_ACTION(
            "menu.order.price-up.action",
            "<cta>Click<subtext> for 1\n<cta>Right click<subtext> for 10\n<cta>Shift click<subtext> for "
                    + "100\n<cta>Shift right click<subtext> for 1000"),
    MENU_ORDER_UNITS_DOWN_TITLE("menu.order.units-down.title", "Ask for fewer"),
    MENU_ORDER_UNITS_DOWN_CRUMB("menu.order.units-down.crumb", "How many"),
    MENU_ORDER_UNITS_DOWN_DESCRIPTION("menu.order.units-down.description", "Ask the house for fewer\nof them."),
    MENU_ORDER_UNITS_DOWN_ACTION(
            "menu.order.units-down.action", "<cta>Click<subtext> for 1\n<cta>Shift click<subtext> for 16"),
    MENU_ORDER_UNITS_TITLE("menu.order.units.title", "What you ask for"),
    MENU_ORDER_UNITS_CRUMB("menu.order.units.crumb", "How many"),
    MENU_ORDER_UNITS_DESCRIPTION("menu.order.units.description", "How many of them you ask\nthe house for."),
    MENU_ORDER_UNITS_WANTED_LABEL("menu.order.units.wanted.label", "Wanted"),
    MENU_ORDER_UNITS_WANTED_VALUE("menu.order.units.wanted.value", "<units>"),
    MENU_ORDER_UNITS_ACTION("menu.order.units.action", "<cta>Click<subtext> to write how many"),
    MENU_ORDER_UNITS_UP_TITLE("menu.order.units-up.title", "Ask for more"),
    MENU_ORDER_UNITS_UP_CRUMB("menu.order.units-up.crumb", "How many"),
    MENU_ORDER_UNITS_UP_DESCRIPTION("menu.order.units-up.description", "Ask the house for more\nof them."),
    MENU_ORDER_UNITS_UP_ACTION(
            "menu.order.units-up.action", "<cta>Click<subtext> for 1\n<cta>Shift click<subtext> for 16"),
    MENU_ORDER_MATCH_MATERIAL_TITLE("menu.order.match.material.title", "The same material"),
    MENU_ORDER_MATCH_MATERIAL_CRUMB("menu.order.match.material.crumb", "How close"),
    MENU_ORDER_MATCH_MATERIAL_DESCRIPTION(
            "menu.order.match.material.description", "Any item of this kind answers\nyour order."),
    MENU_ORDER_MATCH_MATERIAL_ACTION(
            "menu.order.match.material.action", "<cta>Click<subtext> to want the same enchantments"),
    MENU_ORDER_MATCH_ENCHANTED_TITLE("menu.order.match.enchanted.title", "The same enchantments"),
    MENU_ORDER_MATCH_ENCHANTED_CRUMB("menu.order.match.enchanted.crumb", "How close"),
    MENU_ORDER_MATCH_ENCHANTED_DESCRIPTION(
            "menu.order.match.enchanted.description", "The kind and the enchantments\nhave to answer."),
    MENU_ORDER_MATCH_ENCHANTED_ACTION(
            "menu.order.match.enchanted.action", "<cta>Click<subtext> to want exactly this item"),
    MENU_ORDER_MATCH_EXACT_TITLE("menu.order.match.exact.title", "Exactly this item"),
    MENU_ORDER_MATCH_EXACT_CRUMB("menu.order.match.exact.crumb", "How close"),
    MENU_ORDER_MATCH_EXACT_DESCRIPTION(
            "menu.order.match.exact.description", "The name, the lore and\neverything else have to answer."),
    MENU_ORDER_MATCH_EXACT_ACTION("menu.order.match.exact.action", "<cta>Click<subtext> to want the same material"),
    MENU_ORDER_TIME_TITLE("menu.order.time.title", "How long it waits"),
    MENU_ORDER_TIME_CRUMB("menu.order.time.crumb", "How long"),
    MENU_ORDER_TIME_DESCRIPTION(
            "menu.order.time.description", "How long the order stands\nbefore your money comes back."),
    MENU_ORDER_TIME_STANDS_LABEL("menu.order.time.stands.label", "Stands for"),
    MENU_ORDER_TIME_STANDS_VALUE("menu.order.time.stands.value", "<caps><time></caps>"),
    MENU_ORDER_TIME_ACTION(
            "menu.order.time.action",
            "<cta>Click<subtext> for an hour\n<cta>Right click<subtext> for twelve hours\n<cta>Shift "
                    + "click<subtext> for a day\n<cta>Shift right click<subtext> to write it"),
    MENU_ORDER_AUTO_ON_TITLE("menu.order.auto.on.title", "A listing may fill it"),
    MENU_ORDER_AUTO_ON_CRUMB("menu.order.auto.on.crumb", "How it fills"),
    MENU_ORDER_AUTO_ON_DESCRIPTION(
            "menu.order.auto.on.description", "A listing on the shelf can\nanswer this on its own."),
    MENU_ORDER_AUTO_ON_ACTION("menu.order.auto.on.action", "<cta>Click<subtext> to wait for a seller"),
    MENU_ORDER_AUTO_OFF_TITLE("menu.order.auto.off.title", "A seller must answer"),
    MENU_ORDER_AUTO_OFF_CRUMB("menu.order.auto.off.crumb", "How it fills"),
    MENU_ORDER_AUTO_OFF_DESCRIPTION(
            "menu.order.auto.off.description", "Only a seller who answers it\ndirectly fills this."),
    MENU_ORDER_AUTO_OFF_ACTION("menu.order.auto.off.action", "<cta>Click<subtext> to let a listing fill it"),
    MENU_ORDER_CONFIRM_TITLE("menu.order.confirm.title", "Ask the house"),
    MENU_ORDER_CONFIRM_CRUMB("menu.order.confirm.crumb", "Ask for it"),
    MENU_ORDER_CONFIRM_DESCRIPTION("menu.order.confirm.description", "The house holds your money\nfrom this moment."),
    MENU_ORDER_CONFIRM_TOTAL_LABEL("menu.order.confirm.total.label", "The house holds"),
    MENU_ORDER_CONFIRM_TOTAL_VALUE("menu.order.confirm.total.value", "<money><caps><total></caps>"),
    MENU_ORDER_CONFIRM_ACTION("menu.order.confirm.action", "<cta>Click<subtext> to open the order"),
    MENU_ADMIN_LOG_TITLE("menu.admin.log.title", "What Moved"),
    MENU_ADMIN_LOG_WHOLE_HOUSE("menu.admin.log.whole-house", "The whole house"),
    MENU_ADMIN_LOG_ROW_TITLE("menu.admin.log.row.title", "<caps><kind></caps>"),
    MENU_ADMIN_LOG_ROW_CRUMB("menu.admin.log.row.crumb", "<caps><reason></caps>"),
    MENU_ADMIN_LOG_ROW_DESCRIPTION("menu.admin.log.row.description", "One line of the house ledger."),
    MENU_ADMIN_LOG_ROW_HOLDING_LABEL("menu.admin.log.row.holding.label", "Moved"),
    MENU_ADMIN_LOG_ROW_HOLDING_VALUE("menu.admin.log.row.holding.value", "<caps><holding></caps>"),
    MENU_ADMIN_LOG_ROW_WHO_LABEL("menu.admin.log.row.who.label", "Player"),
    MENU_ADMIN_LOG_ROW_WHO_VALUE("menu.admin.log.row.who.value", "<who>"),
    MENU_ADMIN_LOG_ROW_WHEN_LABEL("menu.admin.log.row.when.label", "When"),
    MENU_ADMIN_LOG_ROW_WHEN_VALUE("menu.admin.log.row.when.value", "<caps><time></caps><subtext> ago"),
    MENU_ADMIN_LOG_ROW_ACTION("menu.admin.log.row.action", "<cta>Right click<subtext> to give the item back"),
    MENU_ADMIN_LOG_ROW_ACTION_RESTORE(
            "menu.admin.log.row.action-restore", "<cta>Right click<subtext> to give the item back"),
    MENU_ADMIN_LOG_EMPTY_TITLE("menu.admin.log.empty.title", "Nothing has moved"),
    MENU_ADMIN_LOG_EMPTY_CRUMB("menu.admin.log.empty.crumb", "The ledger"),
    MENU_ADMIN_LOG_EMPTY_DESCRIPTION("menu.admin.log.empty.description", "The log holds no line for this."),
    MENU_ADMIN_LOG_ABOUT_TITLE("menu.admin.log.about.title", "<scope>"),
    MENU_ADMIN_LOG_ABOUT_CRUMB("menu.admin.log.about.crumb", "The ledger"),
    MENU_ADMIN_LOG_ABOUT_DESCRIPTION("menu.admin.log.about.description", "The lines this window is\nshowing you."),
    MENU_ADMIN_LOG_ABOUT_FOUND_LABEL("menu.admin.log.about.found.label", "Lines"),
    WORD_KIND_FIXED_PRICE("words.kind.fixed-price", "fixed price"),
    WORD_KIND_BIDDING("words.kind.bidding", "auction"),
    WORD_MATCH_MATERIAL("words.match.material", "same material"),
    WORD_MATCH_ENCHANTED("words.match.enchanted", "same enchantments"),
    WORD_MATCH_EXACT("words.match.exact", "exactly this item"),
    WORD_REASON_SALE("words.reason.sale", "a purchase"),
    WORD_REASON_EARNINGS("words.reason.earnings", "earnings"),
    WORD_REASON_LISTING_EXPIRED("words.reason.listing-expired", "listing expired"),
    WORD_REASON_LISTING_CANCELLED("words.reason.listing-cancelled", "listing cancelled"),
    WORD_REASON_LISTING_REMOVED("words.reason.listing-removed", "listing removed"),
    WORD_REASON_ORDER_FILLED("words.reason.order-filled", "order filled"),
    WORD_REASON_ORDER_REFUND("words.reason.order-refund", "order refund"),
    WORD_REASON_BID_REFUND("words.reason.bid-refund", "bid refund"),
    WORD_REASON_LISTING_FAILED("words.reason.listing-failed", "listing failed"),
    WORD_REASON_ADMIN_RETURN("words.reason.admin-return", "returned by staff"),
    WORD_SORT_NEWEST("words.sort.newest", "newest first"),
    WORD_SORT_OLDEST("words.sort.oldest", "oldest first"),
    WORD_SORT_PRICE_LOW("words.sort.price-low", "cheapest first"),
    WORD_SORT_PRICE_HIGH("words.sort.price-high", "dearest first"),
    WORD_SORT_ENDING_SOON("words.sort.ending-soon", "ending soonest"),
    WORD_STATE_ACTIVE("words.state.active", "on sale"),
    WORD_STATE_SOLD("words.state.sold", "sold"),
    WORD_STATE_EXPIRED("words.state.expired", "expired"),
    WORD_STATE_CANCELLED("words.state.cancelled", "cancelled"),
    WORD_STATE_REMOVED("words.state.removed", "removed"),
    WORD_BID_LEADING("words.bid.leading", "leading"),
    WORD_BID_REFUNDED("words.bid.refunded", "refunded"),
    WORD_BID_WON("words.bid.won", "won"),
    WORD_TRANSACTION_ITEM_WAITING("words.transaction.item-waiting", "item waiting"),
    WORD_TRANSACTION_MONEY_WAITING("words.transaction.money-waiting", "money waiting"),
    WORD_TRANSACTION_MONEY_PAID("words.transaction.money-paid", "money paid"),
    WORD_TRANSACTION_TAKEN("words.transaction.taken", "taken"),
    WORD_TRANSACTION_PUT_BACK("words.transaction.put-back", "put back"),
    WORD_TRANSACTION_RESTORED("words.transaction.restored", "restored"),
    WORD_PURPOSE_BID("words.purpose.bid", "a bid"),
    WORD_PURPOSE_BUY_ORDER("words.purpose.buy-order", "a buy order"),
    MENU_ADMIN_LOG_ABOUT_FOUND_VALUE("menu.admin.log.about.found.value", "<found>"),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'AUCTION'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_STORAGE("admin.doctor.check.storage", "storage"),
    DOCTOR_CHECK_WINDOWS("admin.doctor.check.windows", "menus"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_STORAGE_ANSWERED("admin.doctor.storage.answered", "the database answered: <where>"),
    DOCTOR_STORAGE_SILENT(
            "admin.doctor.storage.silent", "the storage did not answer, so no listing, bid or mailbox works"),
    DOCTOR_WINDOWS_NONE("admin.doctor.windows.none", "no menu file was read, so no menu can open"),
    DOCTOR_WINDOWS_READ("admin.doctor.windows.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
