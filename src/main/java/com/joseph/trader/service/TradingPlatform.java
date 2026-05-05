package com.joseph.trader.service;

import com.joseph.trader.model.DashboardMetrics;
import com.joseph.trader.model.MarketQuote;
import com.joseph.trader.model.Position;
import com.joseph.trader.model.Stock;
import com.joseph.trader.model.TradeSide;
import com.joseph.trader.model.Transaction;
import com.joseph.trader.model.UserProfile;
import com.joseph.trader.util.AppPaths;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

public final class TradingPlatform {
    private final UserProfile userProfile;
    private final MarketSimulator marketSimulator;
    private final PersistenceService persistenceService;
    private final Portfolio portfolio;

    private TradingPlatform(
            UserProfile userProfile,
            MarketSimulator marketSimulator,
            PersistenceService persistenceService,
            Portfolio portfolio) {
        this.userProfile = userProfile;
        this.marketSimulator = marketSimulator;
        this.persistenceService = persistenceService;
        this.portfolio = portfolio;
    }

    public static TradingPlatform bootstrap() throws IOException {
        UserProfile defaultUser = new UserProfile("Joseph Israel", "Lagos Growth Book", 125_000.00);
        List<Stock> stocks = List.of(
                new Stock("AAPL", "Apple", "Consumer Tech", 186.40),
                new Stock("MSFT", "Microsoft", "Enterprise Tech", 421.35),
                new Stock("NVDA", "NVIDIA", "Semiconductors", 942.85),
                new Stock("AMD", "Advanced Micro Devices", "Semiconductors", 168.10),
                new Stock("GOOGL", "Alphabet", "Internet", 171.55),
                new Stock("META", "Meta Platforms", "Internet", 486.25),
                new Stock("TSLA", "Tesla", "Automotive", 177.80),
                new Stock("JPM", "JPMorgan Chase", "Financials", 196.20),
                new Stock("SHOP", "Shopify", "Commerce Software", 77.95),
                new Stock("KO", "Coca-Cola", "Consumer Staples", 63.45));

        Path portfolioFile = AppPaths.portfolioFile();
        PersistenceService persistenceService = new PersistenceService(portfolioFile);
        Portfolio portfolio = persistenceService.load(defaultUser);

        return new TradingPlatform(
                portfolio.snapshot().userProfile(),
                new MarketSimulator(stocks),
                persistenceService,
                portfolio);
    }

    public void start() {
        marketSimulator.start();
    }

    public void shutdown() {
        marketSimulator.stop();
        persistQuietly();
    }

    public UserProfile userProfile() {
        return userProfile;
    }

    public List<MarketQuote> marketQuotes() {
        return marketSimulator.quotes();
    }

    public MarketQuote marketQuote(String ticker) {
        return marketSimulator.quoteFor(ticker);
    }

    public List<Position> positions() {
        return portfolio.positions();
    }

    public List<Transaction> transactions() {
        return portfolio.transactions();
    }

    public DashboardMetrics dashboardMetrics() {
        double cashBalance = portfolio.cashBalance();
        double realized = portfolio.realizedProfitLoss();
        double marketValue = 0.0;
        double costBasis = 0.0;
        double dayMove = 0.0;

        for (Position position : portfolio.positions()) {
            MarketQuote quote = marketSimulator.quoteFor(position.ticker());
            if (quote == null) {
                continue;
            }
            marketValue += position.quantity() * quote.price();
            costBasis += position.quantity() * position.averageCost();
            dayMove += position.quantity() * quote.change();
        }

        return new DashboardMetrics(
                cashBalance,
                marketValue,
                cashBalance + marketValue,
                realized,
                marketValue - costBasis,
                dayMove);
    }

    public Transaction placeOrder(TradeSide tradeSide, String ticker, int shares) {
        MarketQuote quote = requireKnownQuote(ticker);
        Transaction transaction = switch (tradeSide) {
            case BUY -> portfolio.buy(ticker, quote.companyName(), shares, quote.price(), LocalDateTime.now());
            case SELL -> portfolio.sell(ticker, quote.companyName(), shares, quote.price(), LocalDateTime.now());
        };

        persistQuietly();
        return transaction;
    }

    private MarketQuote requireKnownQuote(String ticker) {
        MarketQuote quote = marketSimulator.quoteFor(ticker);
        if (quote == null) {
            throw new IllegalArgumentException("Symbol not found on the market tape.");
        }
        return quote;
    }

    private void persistQuietly() {
        try {
            persistenceService.save(portfolio);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not save the trading ledger.", exception);
        }
    }
}
