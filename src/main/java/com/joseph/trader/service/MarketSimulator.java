package com.joseph.trader.service;

import com.joseph.trader.model.MarketQuote;
import com.joseph.trader.model.Stock;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class MarketSimulator {
    private static final int HISTORY_CAPACITY = 48;

    private final Random random = new Random(72_144L);
    private final Map<String, QuoteState> quoteStates = new LinkedHashMap<>();
    private ScheduledExecutorService executor;

    public MarketSimulator(List<Stock> seedStocks) {
        seedStocks.forEach(stock -> quoteStates.put(stock.ticker(), new QuoteState(stock)));
    }

    public synchronized void start() {
        if (executor != null) {
            return;
        }

        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "market-simulator");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(this::updateQuotes, 0, 1400, TimeUnit.MILLISECONDS);
    }

    public synchronized void stop() {
        if (executor == null) {
            return;
        }

        executor.shutdownNow();
        executor = null;
    }

    public synchronized List<MarketQuote> quotes() {
        return quoteStates.values().stream()
                .map(QuoteState::snapshot)
                .sorted(Comparator.comparing(MarketQuote::ticker))
                .toList();
    }

    public synchronized MarketQuote quoteFor(String ticker) {
        QuoteState quoteState = quoteStates.get(ticker);
        return quoteState == null ? null : quoteState.snapshot();
    }

    public synchronized Stock stockFor(String ticker) {
        QuoteState quoteState = quoteStates.get(ticker);
        return quoteState == null ? null : quoteState.stock;
    }

    public synchronized List<Stock> stocks() {
        return quoteStates.values().stream()
                .map(state -> state.stock)
                .toList();
    }

    private synchronized void updateQuotes() {
        for (QuoteState quoteState : quoteStates.values()) {
            double meanReversion = ((quoteState.stock.openingPrice() - quoteState.price) / quoteState.stock.openingPrice()) * 0.06;
            double randomShock = random.nextGaussian() * 0.009;
            double nextPrice = Math.max(6.0, quoteState.price * (1.0 + meanReversion + randomShock));
            quoteState.price = nextPrice;
            quoteState.sessionHigh = Math.max(quoteState.sessionHigh, nextPrice);
            quoteState.sessionLow = Math.min(quoteState.sessionLow, nextPrice);
            quoteState.volume += 250 + random.nextInt(5_500);
            quoteState.history.addLast(nextPrice);
            while (quoteState.history.size() > HISTORY_CAPACITY) {
                quoteState.history.removeFirst();
            }
        }
    }

    private static final class QuoteState {
        private final Stock stock;
        private final Deque<Double> history = new ArrayDeque<>();
        private final double previousClose;
        private double price;
        private double sessionHigh;
        private double sessionLow;
        private long volume;

        private QuoteState(Stock stock) {
            this.stock = Objects.requireNonNull(stock);
            this.price = stock.openingPrice();
            this.previousClose = stock.openingPrice() * 0.992;
            this.sessionHigh = stock.openingPrice();
            this.sessionLow = stock.openingPrice();
            this.volume = 25_000L;

            for (int step = 0; step < HISTORY_CAPACITY / 2; step++) {
                history.addLast(stock.openingPrice() * (0.997 + (step * 0.0007)));
            }
            history.addLast(stock.openingPrice());
        }

        private MarketQuote snapshot() {
            double change = price - previousClose;
            double changePercent = previousClose == 0.0 ? 0.0 : change / previousClose;
            return new MarketQuote(
                    stock.ticker(),
                    stock.companyName(),
                    stock.sector(),
                    price,
                    previousClose,
                    change,
                    changePercent,
                    sessionHigh,
                    sessionLow,
                    volume,
                    new ArrayList<>(history));
        }
    }
}
