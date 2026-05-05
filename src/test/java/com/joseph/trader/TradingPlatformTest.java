package com.joseph.trader;

import com.joseph.trader.model.MarketQuote;
import com.joseph.trader.model.PortfolioState;
import com.joseph.trader.model.Position;
import com.joseph.trader.model.Stock;
import com.joseph.trader.model.Transaction;
import com.joseph.trader.model.UserProfile;
import com.joseph.trader.service.MarketSimulator;
import com.joseph.trader.service.PersistenceService;
import com.joseph.trader.service.Portfolio;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

public final class TradingPlatformTest {
    public void buyOrdersAdjustCashAndAverageCost() {
        UserProfile userProfile = new UserProfile("Test User", "Test Book", 10_000.0);
        Portfolio portfolio = new Portfolio(userProfile);

        portfolio.buy("AAPL", "Apple", 20, 150.0, LocalDateTime.now());
        portfolio.buy("AAPL", "Apple", 10, 180.0, LocalDateTime.now());

        Position position = portfolio.positions().getFirst();
        assertEquals(5_200.0, portfolio.cashBalance(), 0.001, "cash balance after buys");
        assertEquals(30, position.quantity(), "share count after buys");
        assertEquals(160.0, position.averageCost(), 0.001, "weighted average cost");
    }

    public void sellOrdersUpdateRealizedProfitLoss() {
        UserProfile userProfile = new UserProfile("Test User", "Test Book", 10_000.0);
        Portfolio portfolio = new Portfolio(userProfile);
        portfolio.buy("MSFT", "Microsoft", 10, 100.0, LocalDateTime.now());

        portfolio.sell("MSFT", "Microsoft", 4, 120.0, LocalDateTime.now());
        portfolio.sell("MSFT", "Microsoft", 6, 90.0, LocalDateTime.now());

        assertEquals(10_020.0, portfolio.cashBalance(), 0.001, "cash balance after sells");
        assertEquals(20.0, portfolio.realizedProfitLoss(), 0.001, "realized profit/loss after sells");
        assertEquals(0, portfolio.positions().size(), "positions should be closed");
    }

    public void persistenceRoundTripKeepsLedgerState() throws Exception {
        UserProfile userProfile = new UserProfile("Test User", "Test Book", 25_000.0);
        Portfolio original = new Portfolio(userProfile);
        original.buy("NVDA", "NVIDIA", 5, 900.0, LocalDateTime.of(2026, 5, 5, 10, 0));
        original.sell("NVDA", "NVIDIA", 2, 915.0, LocalDateTime.of(2026, 5, 5, 10, 15));

        Path tempFile = Files.createTempFile("northgate-ledger", ".txt");
        PersistenceService persistenceService = new PersistenceService(tempFile);
        persistenceService.save(original);

        Portfolio restored = persistenceService.load(userProfile);
        PortfolioState snapshot = restored.snapshot();
        Transaction latest = snapshot.transactions().getFirst();

        assertEquals(original.cashBalance(), restored.cashBalance(), 0.001, "cash after round trip");
        assertEquals(original.realizedProfitLoss(), restored.realizedProfitLoss(), 0.001, "realized pnl after round trip");
        assertEquals(1, snapshot.positions().size(), "position count after round trip");
        assertEquals(2, snapshot.transactions().size(), "transaction count after round trip");
        assertEquals("SELL", latest.side().name(), "latest transaction should stay first");
    }

    public void marketSimulatorSeedsAndUpdatesQuotes() throws Exception {
        MarketSimulator simulator = new MarketSimulator(List.of(
                new Stock("AAPL", "Apple", "Consumer Tech", 190.0),
                new Stock("SHOP", "Shopify", "Commerce Software", 75.0)));

        simulator.start();
        Thread.sleep(1_800L);

        List<MarketQuote> quotes = simulator.quotes();
        simulator.stop();

        assertEquals(2, quotes.size(), "quote count");
        assertTrue(quotes.stream().allMatch(quote -> quote.price() > 0.0), "prices must be positive");
        assertTrue(quotes.stream().allMatch(quote -> quote.intradayHistory().size() > 10), "history should be populated");
    }

    private void assertEquals(double expected, double actual, double tolerance, String message) {
        if (Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(message + " | expected=" + expected + " actual=" + actual);
        }
    }

    private void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " | expected=" + expected + " actual=" + actual);
        }
    }

    private void assertEquals(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " | expected=" + expected + " actual=" + actual);
        }
    }

    private void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
