package com.joseph.trader.service;

import com.joseph.trader.model.PortfolioState;
import com.joseph.trader.model.Position;
import com.joseph.trader.model.TradeSide;
import com.joseph.trader.model.Transaction;
import com.joseph.trader.model.UserProfile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Portfolio {
    private final UserProfile userProfile;
    private final Map<String, Position> positions;
    private final List<Transaction> transactions;
    private double cashBalance;
    private double realizedProfitLoss;
    private int nextTransactionNumber;

    public Portfolio(UserProfile userProfile) {
        this(userProfile, userProfile.startingCash(), 0.0, 1001, List.of(), List.of());
    }

    public Portfolio(
            UserProfile userProfile,
            double cashBalance,
            double realizedProfitLoss,
            int nextTransactionNumber,
            List<Position> positions,
            List<Transaction> transactions) {
        this.userProfile = userProfile;
        this.cashBalance = cashBalance;
        this.realizedProfitLoss = realizedProfitLoss;
        this.nextTransactionNumber = nextTransactionNumber;
        this.positions = new LinkedHashMap<>();
        positions.stream()
                .sorted(Comparator.comparing(Position::ticker))
                .forEach(position -> this.positions.put(position.ticker(), position.copy()));
        this.transactions = new ArrayList<>(transactions);
    }

    public synchronized Transaction buy(String ticker, String companyName, int shares, double unitPrice, LocalDateTime timestamp) {
        requirePositiveShares(shares);

        double grossAmount = shares * unitPrice;
        if (grossAmount > cashBalance) {
            throw new IllegalArgumentException("Not enough cash for that order.");
        }

        Position position = positions.computeIfAbsent(ticker, key -> new Position(ticker, companyName, 0, 0.0));
        position.buy(shares, unitPrice);
        cashBalance -= grossAmount;

        Transaction transaction = new Transaction(
                nextTransactionId(),
                timestamp,
                TradeSide.BUY,
                ticker,
                companyName,
                shares,
                unitPrice,
                grossAmount,
                cashBalance,
                "Manual ticket");
        transactions.add(0, transaction);
        return transaction;
    }

    public synchronized Transaction sell(String ticker, String companyName, int shares, double unitPrice, LocalDateTime timestamp) {
        requirePositiveShares(shares);

        Position position = positions.get(ticker);
        if (position == null) {
            throw new IllegalArgumentException("You do not own that symbol.");
        }

        double realized = position.sell(shares, unitPrice);
        if (position.quantity() == 0) {
            positions.remove(ticker);
        }

        double grossAmount = shares * unitPrice;
        cashBalance += grossAmount;
        realizedProfitLoss += realized;

        Transaction transaction = new Transaction(
                nextTransactionId(),
                timestamp,
                TradeSide.SELL,
                ticker,
                companyName,
                shares,
                unitPrice,
                grossAmount,
                cashBalance,
                "Manual ticket");
        transactions.add(0, transaction);
        return transaction;
    }

    public synchronized double cashBalance() {
        return cashBalance;
    }

    public synchronized double realizedProfitLoss() {
        return realizedProfitLoss;
    }

    public synchronized List<Position> positions() {
        return positions.values().stream()
                .map(Position::copy)
                .sorted(Comparator.comparing(Position::ticker))
                .toList();
    }

    public synchronized List<Transaction> transactions() {
        return List.copyOf(transactions);
    }

    public synchronized PortfolioState snapshot() {
        return new PortfolioState(
                userProfile,
                cashBalance,
                realizedProfitLoss,
                nextTransactionNumber,
                positions(),
                transactions());
    }

    private void requirePositiveShares(int shares) {
        if (shares <= 0) {
            throw new IllegalArgumentException("Share quantity must be above zero.");
        }
    }

    private String nextTransactionId() {
        return "TRD-" + nextTransactionNumber++;
    }
}
