<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmAuction: the auction house for Paper and Folia" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-auction/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-auction%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-auction/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-auction/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmAuction** is an auction house for Paper and Folia. Players sell at a fixed price or for bids, ask the house
to buy for them with buy orders, and collect what they are owed from a mailbox. It prices in several currencies at
once and never converts between them. Every window, every line a player reads and every fee is a plain file you
can change, in seven languages.

One jar, nothing else required. Vault, PlayerPoints, EcoBits, Treasury and PlaceholderAPI are used when they are
there.

**[Download](https://github.com/UXPLIMA/uxm-auction/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmauction)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-auction/issues)**

## What it does

### Sell, bid, order

<img src="docs/images/house.jpg" alt="The auction house window with a listing hovered, showing its seller, price and time left" width="100%">

- **Fixed price or bids:** `/auction sell` lists the item in hand, `/auction auction` puts it up for bids. A late bid
  adds time, so nobody wins by sniping in the last second.
- **Buy orders:** ask the house for an item at a price. A new listing that matches sells into the best order at once.
- **Mailbox:** an unsold item, an outbid refund and the money of a sale made while away wait here.
- **Search, watch and history:** find an item by name, wait for one to come up, and see what the item in hand has
  sold for.

### Any currency

Vault coins and experience ship on. PlayerPoints, EcoBits, Treasury, an item as money, or a PlaceholderAPI value
can be added in `currencies.conf`. A listing stays in the currency it was listed in, with its own price band and bid
step.

### Fees and rules

Listing, reprice, sale and purchase fees, flat or a share of the price, with a lower rate for a permission group.
Limits per seller, the longest a listing stands and who may cancel are all in `config.conf`.

### One server or a network

On a shared MySQL, MariaDB or PostgreSQL database the house is the same on every server, kept in step through the
database or Redis. New listings and sales can be posted to a Discord webhook.

## Install

Download `uxmAuction-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-auction/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
Commands, permissions and files are in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmauction).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
