package com.uxplima.auction.application.port;

import java.util.List;

import com.uxplima.auction.domain.Listing;
import com.uxplima.uxmlib.condition.currency.Money;

public interface Notices {

    void listed(Listing listing);

    void sold(Listing listing, int units, Money total, String buyer);

    void operator(String who, String move, String about);

    static Notices all(Notices... several) {
        List<Notices> told = List.of(several);
        return new Notices() {

            @Override
            public void listed(Listing listing) {
                told.forEach(one -> one.listed(listing));
            }

            @Override
            public void sold(Listing listing, int units, Money total, String buyer) {
                told.forEach(one -> one.sold(listing, units, total, buyer));
            }

            @Override
            public void operator(String who, String move, String about) {
                told.forEach(one -> one.operator(who, move, about));
            }
        };
    }

    static Notices silent() {
        return new Notices() {

            @Override
            public void listed(Listing listing) {}

            @Override
            public void sold(Listing listing, int units, Money total, String buyer) {}

            @Override
            public void operator(String who, String move, String about) {}
        };
    }
}
