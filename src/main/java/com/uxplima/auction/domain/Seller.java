package com.uxplima.auction.domain;

import java.util.Objects;
import java.util.UUID;

public sealed interface Seller {

    String displayName();

    record Player(UUID id, String name) implements Seller {

        public Player {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(name, "name");
        }

        @Override
        public String displayName() {
            return name;
        }
    }

    record Server(String label) implements Seller {

        public Server {
            Objects.requireNonNull(label, "label");
        }

        @Override
        public String displayName() {
            return label;
        }
    }
}
