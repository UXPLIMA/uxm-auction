package com.uxplima.auction.adapter.outbound.store;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.uxplima.auction.application.port.Shelf;
import com.uxplima.auction.domain.Listing;
import com.uxplima.auction.domain.ListingState;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.Sql;

public final class SqlShelf implements Shelf {

    private static final char ESCAPE = '!';

    private final Sql sql;
    private final Tables tables;

    public SqlShelf(Database database, Tables tables) {
        this.sql = new Sql(Objects.requireNonNull(database, "database"));
        this.tables = Objects.requireNonNull(tables, "tables");
    }

    @Override
    public Page page(Query query, int number, int size) {
        Objects.requireNonNull(query, "query");
        int total = count(query);
        if (number * size >= total) {
            return new Page(List.of(), number, size, total);
        }
        List<Object> values = new ArrayList<>();
        String statement = pageStatement(query, values);
        values.add(size);
        values.add(number * size);
        List<Listing> rows = sql.query(statement, bind -> bindAll(bind, values), ListingRows::read);
        return new Page(rows, number, size, total);
    }

    @Override
    public int count(Query query) {
        Objects.requireNonNull(query, "query");
        List<Object> values = new ArrayList<>();
        String statement = "SELECT COUNT(*) AS found FROM " + tables.listing() + where(query, values);
        return sql.queryFirst(statement, bind -> bindAll(bind, values), row -> row.getInt("found"))
                .orElse(0);
    }

    String pageStatement(Query query, List<Object> values) {
        return "SELECT " + ListingRows.COLUMNS + " FROM " + tables.listing() + where(query, values) + " ORDER BY "
                + order(query.sort()) + " LIMIT ? OFFSET ?";
    }

    private String where(Query query, List<Object> values) {
        StringBuilder where = new StringBuilder(" WHERE state = ?");
        values.add(ListingState.ACTIVE.name());
        if (query.category() != null) {
            where.append(" AND category = ?");
            values.add(query.category().value());
        }
        if (query.material() != null) {
            where.append(" AND material = ?");
            values.add(query.material().toUpperCase(Locale.ROOT));
        }
        if (query.seller() != null) {
            where.append(" AND seller_uuid = ?");
            values.add(query.seller().toString());
        }
        if (query.currency() != null) {
            where.append(" AND currency = ?");
            values.add(query.currency().value());
        }
        if (query.text() != null) {
            where.append(" AND (LOWER(plain_name) LIKE ? ESCAPE '")
                    .append(ESCAPE)
                    .append("' OR LOWER(material) LIKE ? ESCAPE '")
                    .append(ESCAPE)
                    .append("')");
            String like = "%" + escaped(query.text().toLowerCase(Locale.ROOT)) + "%";
            values.add(like);
            values.add(like);
        }
        return where.toString();
    }

    private static String order(Sort sort) {
        return switch (sort) {
            case NEWEST -> "created_at DESC, id DESC";
            case OLDEST -> "created_at ASC, id ASC";
            case PRICE_LOW -> "unit_price_sort ASC, id ASC";
            case PRICE_HIGH -> "unit_price_sort DESC, id DESC";
            case ENDING_SOON -> "expires_at ASC, id ASC";
        };
    }

    private static String escaped(String text) {
        StringBuilder escaped = new StringBuilder(text.length());
        for (int at = 0; at < text.length(); at++) {
            char letter = text.charAt(at);
            if (letter == '%' || letter == '_' || letter == ESCAPE) {
                escaped.append(ESCAPE);
            }
            escaped.append(letter);
        }
        return escaped.toString();
    }

    private static void bindAll(PreparedStatement bind, List<Object> values) throws SQLException {
        for (int at = 0; at < values.size(); at++) {
            Object value = values.get(at);
            if (value instanceof Integer number) {
                bind.setInt(at + 1, number);
            } else {
                bind.setString(at + 1, String.valueOf(value));
            }
        }
    }
}
