package com.uxplima.auction.adapter.outbound.store;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmlib.storage.migration.Migration;
import com.uxplima.uxmlib.storage.sql.Dialect;

public final class AuctionSchema {

    private AuctionSchema() {}

    public static List<Migration> migrations(Dialect dialect, Tables tables) {
        Objects.requireNonNull(dialect, "dialect");
        Objects.requireNonNull(tables, "tables");
        Types types = Types.of(dialect);
        return List.of(
                new Migration(1, "the shelf, the mailbox and the sale", first(tables, types)),
                new Migration(2, "the money the house holds", second(tables, types)),
                new Migration(3, "who closed a listing, and when", third(tables, types)),
                new Migration(4, "the bids", fourth(tables, types)),
                new Migration(5, "the order book", fifth(tables, types)),
                new Migration(6, "what a half sale already did", sixth(tables, types)),
                new Migration(7, "what one server tells the others", seventh(tables, types)),
                new Migration(8, "the door of the house", eighth(tables, types)),
                new Migration(9, "the log of what moved", ninth(tables, types)),
                new Migration(10, "what a seller finished", tenth(tables, types)),
                new Migration(11, "what things have sold for", eleventh(tables, types)),
                new Migration(12, "what a player is waiting to see", twelfth(tables, types)),
                new Migration(13, "the orders a shelf is read in", thirteenth(tables)));
    }

    private static String thirteenth(Tables tables) {
        return """
                CREATE INDEX idx_%p%listing_new ON %listing% (state, created_at, id);
                CREATE INDEX idx_%p%listing_tab ON %listing% (state, category, created_at, id);
                CREATE INDEX idx_%p%listing_price ON %listing% (state, currency, unit_price_sort, id);
                CREATE INDEX idx_%p%listing_top ON %listing% (state, material, unit_price_sort, id);
                CREATE INDEX idx_%p%listing_soon ON %listing% (state, expires_at, id)
                """.replace("%listing%", tables.listing()).replace("%p%", tables.prefix());
    }

    private static String twelfth(Tables tables, Types types) {
        String id = types.id();
        String hash = types.hash();
        String word = types.word();
        String line = types.line();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %watch% (
                  id %id% NOT NULL PRIMARY KEY,
                  owner %id% NOT NULL,
                  owner_name %word% NOT NULL,
                  material %word% NOT NULL,
                  hash_enchanted %hash% NOT NULL,
                  hash_exact %hash% NOT NULL,
                  strictness %word% NOT NULL,
                  item_name %line% NOT NULL,
                  created_at %number% NOT NULL,
                  CONSTRAINT uq_%p%watch_one UNIQUE (owner, strictness, material, hash_exact)
                );
                CREATE INDEX idx_%p%watch_owner ON %watch% (owner, created_at);
                CREATE INDEX idx_%p%watch_material ON %watch% (strictness, material, created_at);
                CREATE INDEX idx_%p%watch_enchanted ON %watch% (strictness, hash_enchanted, created_at);
                CREATE INDEX idx_%p%watch_exact ON %watch% (strictness, hash_exact, created_at)
                """.replace("%watch%", tables.watch())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%hash%", hash)
                .replace("%word%", word)
                .replace("%line%", line)
                .replace("%number%", number);
    }

    private static String eleventh(Tables tables, Types types) {
        String id = types.id();
        String hash = types.hash();
        String word = types.word();
        String money = types.money();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %price% (
                  id %id% NOT NULL PRIMARY KEY,
                  item_hash %hash% NOT NULL,
                  material %word% NOT NULL,
                  currency %word% NOT NULL,
                  total %money% NOT NULL,
                  units %number% NOT NULL,
                  happened_at %number% NOT NULL
                );
                CREATE INDEX idx_%p%price_item ON %price% (item_hash, happened_at);
                CREATE INDEX idx_%p%price_when ON %price% (happened_at)
                """.replace("%price%", tables.pricePoint())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%hash%", hash)
                .replace("%word%", word)
                .replace("%money%", money)
                .replace("%number%", number);
    }

    private static String tenth(Tables tables, Types types) {
        String id = types.id();
        String word = types.word();
        String money = types.money();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %player% (
                  uuid %id% NOT NULL,
                  currency %word% NOT NULL,
                  sales %number% NOT NULL,
                  earned %money% NOT NULL,
                  changed_at %number% NOT NULL,
                  PRIMARY KEY (uuid, currency)
                )
                """.replace("%player%", tables.playerTotal())
                .replace("%id%", id)
                .replace("%word%", word)
                .replace("%money%", money)
                .replace("%number%", number);
    }

    private static String ninth(Tables tables, Types types) {
        String id = types.id();
        String word = types.word();
        String money = types.money();
        String blob = types.blob();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %transaction% (
                  id %id% NOT NULL PRIMARY KEY,
                  kind %word% NOT NULL,
                  actor %id% NOT NULL,
                  reference %id% NOT NULL,
                  reason %word% NOT NULL,
                  units %number% NOT NULL,
                  currency %word% NULL,
                  amount %money% NULL,
                  item_data %blob% NULL,
                  happened_at %number% NOT NULL,
                  restored_at %number% NULL
                );
                CREATE INDEX idx_%p%transaction_when ON %transaction% (happened_at);
                CREATE INDEX idx_%p%transaction_actor ON %transaction% (actor, happened_at)
                """.replace("%transaction%", tables.transaction())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%word%", word)
                .replace("%money%", money)
                .replace("%blob%", blob)
                .replace("%number%", number);
    }

    private static String eighth(Tables tables, Types types) {
        String word = types.word();
        String line = types.line();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %state% (
                  name %word% NOT NULL PRIMARY KEY,
                  value %line% NOT NULL,
                  changed_at %number% NOT NULL
                )
                """.replace("%state%", tables.state())
                .replace("%word%", word)
                .replace("%line%", line)
                .replace("%number%", number);
    }

    private static String seventh(Tables tables, Types types) {
        String key = types.key();
        String word = types.word();
        String line = types.line();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %message% (
                  id %key%,
                  server %word% NOT NULL,
                  kind %word% NOT NULL,
                  body %line% NOT NULL,
                  written_at %number% NOT NULL
                );
                CREATE INDEX idx_%p%message_written ON %message% (written_at)
                """.replace("%message%", tables.message())
                .replace("%p%", tables.prefix())
                .replace("%key%", key)
                .replace("%word%", word)
                .replace("%line%", line)
                .replace("%number%", number);
    }

    private static String sixth(Tables tables, Types types) {
        String number = types.number();

        return """
                ALTER TABLE %sale% ADD COLUMN paid_at %number% NULL;
                ALTER TABLE %sale% ADD COLUMN seller_paid_at %number% NULL
                """.replace("%sale%", tables.sale()).replace("%number%", number);
    }

    private static String fifth(Tables tables, Types types) {
        String id = types.id();
        String hash = types.hash();
        String word = types.word();
        String money = types.money();
        String number = types.number();
        String flag = types.flag();

        return """
                CREATE TABLE IF NOT EXISTS %order% (
                  id %id% NOT NULL PRIMARY KEY,
                  buyer %id% NOT NULL,
                  buyer_name %word% NOT NULL,
                  material %word% NOT NULL,
                  hash_enchanted %hash% NOT NULL,
                  hash_exact %hash% NOT NULL,
                  strictness %word% NOT NULL,
                  currency %word% NOT NULL,
                  unit_price %money% NOT NULL,
                  unit_price_sort DOUBLE PRECISION NOT NULL,
                  amount %number% NOT NULL,
                  remaining %number% NOT NULL,
                  auto_fill %flag% NOT NULL,
                  escrow_id %id% NOT NULL,
                  state %word% NOT NULL,
                  created_at %number% NOT NULL,
                  expires_at %number% NOT NULL,
                  closed_at %number% NULL,
                  closed_by %word% NULL
                );
                CREATE INDEX idx_%p%order_material ON %order% (state, material, unit_price_sort);
                CREATE INDEX idx_%p%order_enchanted ON %order% (state, hash_enchanted, unit_price_sort);
                CREATE INDEX idx_%p%order_exact ON %order% (state, hash_exact, unit_price_sort);
                CREATE INDEX idx_%p%order_buyer ON %order% (buyer, state);
                CREATE INDEX idx_%p%order_expiry ON %order% (state, expires_at)
                """.replace("%order%", tables.order())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%hash%", hash)
                .replace("%word%", word)
                .replace("%money%", money)
                .replace("%number%", number)
                .replace("%flag%", flag);
    }

    private static String fourth(Tables tables, Types types) {
        String id = types.id();
        String word = types.word();
        String money = types.money();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %bid% (
                  id %id% NOT NULL PRIMARY KEY,
                  listing_id %id% NOT NULL,
                  bidder %id% NOT NULL,
                  bidder_name %word% NOT NULL,
                  currency %word% NOT NULL,
                  amount %money% NOT NULL,
                  amount_sort DOUBLE PRECISION NOT NULL,
                  escrow_id %id% NOT NULL,
                  leader_slot %id% NOT NULL,
                  state %word% NOT NULL,
                  placed_at %number% NOT NULL,
                  closed_at %number% NULL,
                  CONSTRAINT uq_%p%bid_leader UNIQUE (leader_slot)
                );
                CREATE INDEX idx_%p%bid_listing ON %bid% (listing_id, state, amount_sort);
                CREATE INDEX idx_%p%bid_bidder ON %bid% (bidder, state)
                """.replace("%bid%", tables.bid())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%word%", word)
                .replace("%money%", money)
                .replace("%number%", number);
    }

    private static String third(Tables tables, Types types) {
        String word = types.word();
        String number = types.number();

        return """
                ALTER TABLE %listing% ADD COLUMN closed_at %number% NULL;
                ALTER TABLE %listing% ADD COLUMN closed_by %word% NULL
                """.replace("%listing%", tables.listing())
                .replace("%word%", word)
                .replace("%number%", number);
    }

    private static String second(Tables tables, Types types) {
        String id = types.id();
        String word = types.word();
        String money = types.money();
        String number = types.number();

        return """
                CREATE TABLE IF NOT EXISTS %escrow% (
                  id %id% NOT NULL PRIMARY KEY,
                  owner %id% NOT NULL,
                  currency %word% NOT NULL,
                  amount %money% NOT NULL,
                  purpose %word% NOT NULL,
                  reference %id% NOT NULL,
                  state %word% NOT NULL,
                  payee %id% NULL,
                  held_at %number% NOT NULL,
                  closed_at %number% NULL
                );
                CREATE INDEX idx_%p%escrow_owner ON %escrow% (owner, state);
                CREATE INDEX idx_%p%escrow_reference ON %escrow% (reference, state)
                """.replace("%escrow%", tables.escrow())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%word%", word)
                .replace("%money%", money)
                .replace("%number%", number);
    }

    private static String first(Tables tables, Types types) {
        String id = types.id();
        String hash = types.hash();
        String word = types.word();
        String line = types.line();
        String blob = types.blob();
        String money = types.money();
        String number = types.number();
        String flag = types.flag();
        String sort = "DOUBLE PRECISION";

        return """
                CREATE TABLE IF NOT EXISTS %listing% (
                  id %id% NOT NULL PRIMARY KEY,
                  kind %word% NOT NULL,
                  seller_uuid %id% NULL,
                  seller_name %word% NOT NULL,
                  material %word% NOT NULL,
                  hash_enchanted %hash% NOT NULL,
                  hash_exact %hash% NOT NULL,
                  plain_name %line% NOT NULL,
                  plain_lore %text% NOT NULL,
                  category %word% NOT NULL,
                  currency %word% NOT NULL,
                  unit_price %money% NOT NULL,
                  unit_price_sort %sort% NOT NULL,
                  amount %number% NOT NULL,
                  remaining %number% NOT NULL,
                  retail %flag% NOT NULL,
                  state %word% NOT NULL,
                  created_at %number% NOT NULL,
                  expires_at %number% NOT NULL,
                  item_data %blob% NOT NULL
                );
                CREATE INDEX idx_%p%listing_shelf ON %listing% (state, category, unit_price_sort);
                CREATE INDEX idx_%p%listing_seller ON %listing% (state, seller_uuid);
                CREATE INDEX idx_%p%listing_expiry ON %listing% (state, expires_at);
                CREATE INDEX idx_%p%listing_material ON %listing% (state, material);
                CREATE INDEX idx_%p%listing_enchanted ON %listing% (state, hash_enchanted);
                CREATE INDEX idx_%p%listing_exact ON %listing% (state, hash_exact);
                CREATE TABLE IF NOT EXISTS %mailbox% (
                  id %id% NOT NULL PRIMARY KEY,
                  owner %id% NOT NULL,
                  state %word% NOT NULL,
                  reason %word% NOT NULL,
                  units %number% NOT NULL,
                  item_data %blob% NULL,
                  currency %word% NULL,
                  amount %money% NULL,
                  created_at %number% NOT NULL,
                  claimed_at %number% NULL
                );
                CREATE INDEX idx_%p%mailbox_owner ON %mailbox% (owner, state);
                CREATE TABLE IF NOT EXISTS %sale% (
                  delivery_id %id% NOT NULL PRIMARY KEY,
                  listing_id %id% NOT NULL,
                  buyer %id% NOT NULL,
                  buyer_name %word% NOT NULL,
                  units %number% NOT NULL,
                  currency %word% NOT NULL,
                  total %money% NOT NULL,
                  state %word% NOT NULL,
                  claimed_at %number% NOT NULL,
                  closed_at %number% NULL
                );
                CREATE INDEX idx_%p%sale_open ON %sale% (state, claimed_at)
                """.replace("%listing%", tables.listing())
                .replace("%mailbox%", tables.mailbox())
                .replace("%sale%", tables.sale())
                .replace("%p%", tables.prefix())
                .replace("%id%", id)
                .replace("%hash%", hash)
                .replace("%word%", word)
                .replace("%line%", line)
                .replace("%text%", "TEXT")
                .replace("%blob%", blob)
                .replace("%money%", money)
                .replace("%number%", number)
                .replace("%flag%", flag)
                .replace("%sort%", sort);
    }

    record Types(
            String id,
            String hash,
            String word,
            String line,
            String money,
            String number,
            String blob,
            String flag,
            String key) {

        static Types of(Dialect dialect) {
            return switch (dialect) {
                case MYSQL ->
                    new Types(
                            "CHAR(36)",
                            "CHAR(64)",
                            "VARCHAR(64)",
                            "VARCHAR(255)",
                            "VARCHAR(40)",
                            "BIGINT",
                            "LONGBLOB",
                            "TINYINT",
                            "BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY");
                case POSTGRES ->
                    new Types(
                            "VARCHAR(36)",
                            "VARCHAR(64)",
                            "VARCHAR(64)",
                            "VARCHAR(255)",
                            "VARCHAR(40)",
                            "BIGINT",
                            "BYTEA",
                            "SMALLINT",
                            "BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY");
                default ->
                    new Types(
                            "TEXT",
                            "TEXT",
                            "TEXT",
                            "TEXT",
                            "TEXT",
                            "INTEGER",
                            "BLOB",
                            "INTEGER",
                            "INTEGER PRIMARY KEY AUTOINCREMENT");
            };
        }
    }
}
