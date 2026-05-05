package com.joseph.trader.model;

import java.util.List;

public record PortfolioState(
        UserProfile userProfile,
        double cashBalance,
        double realizedProfitLoss,
        int nextTransactionNumber,
        List<Position> positions,
        List<Transaction> transactions) {

    public PortfolioState {
        positions = positions.stream().map(Position::copy).toList();
        transactions = List.copyOf(transactions);
    }
}
