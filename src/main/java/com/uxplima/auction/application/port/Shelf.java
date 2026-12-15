package com.uxplima.auction.application.port;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.auction.domain.CategoryId;
import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.CurrencyId;
import org.jspecify.annotations.Nullable;

public interface Shelf {

    record Page(List<Listing> rows, int number, int size, int total) {

        public Page {
            rows = List.copyOf(rows);
            if (number < 0) {
                throw new IllegalArgumentException("a page number starts at zero");
            }
            if (size < 1) {
                throw new IllegalArgumentException("a page holds at least one row");
            }
        }

        public static Page empty(int number, int size) {
            return new Page(List.of(), number, size, 0);
        }

        public int pages() {
            return Math.max(1, (total + size - 1) / size);
        }

        public boolean hasPrevious() {
            return number > 0;
        }

        public boolean hasNext() {
            return number + 1 < pages();
        }
    }

    enum Sort {
        NEWEST,
        OLDEST,
        PRICE_LOW,
        PRICE_HIGH,
        ENDING_SOON
    }

    record Query(
            @Nullable CategoryId category,
            @Nullable String text,
            @Nullable String material,
            @Nullable UUID seller,
            @Nullable CurrencyId currency,
            Sort sort) {

        public Query {
            Objects.requireNonNull(sort, "sort");
            text = text == null || text.isBlank() ? null : text.trim();
            if ((sort == Sort.PRICE_LOW || sort == Sort.PRICE_HIGH) && currency == null) {
                throw new IllegalArgumentException("a sort by price needs one currency to sort inside");
            }
        }

        public static Query everything(Sort sort) {
            return new Query(null, null, null, null, null, sort);
        }

        public Query in(CategoryId category) {
            return new Query(category, text, material, seller, currency, sort);
        }

        public Query matching(String text) {
            return new Query(category, text, material, seller, currency, sort);
        }

        public Query ofMaterial(String material) {
            return new Query(category, text, material, seller, currency, sort);
        }

        public Query soldBy(UUID seller) {
            return new Query(category, text, material, seller, currency, sort);
        }

        public Query pricedIn(CurrencyId currency) {
            return new Query(category, text, material, seller, currency, sort);
        }

        public Query sortedBy(Sort sort) {
            return new Query(category, text, material, seller, currency, sort);
        }
    }

    Page page(Query query, int number, int size);

    int count(Query query);
}
