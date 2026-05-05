package com.joseph.trader.model;

public record DashboardMetrics(
        double cashBalance,
        double marketValue,
        double netLiquidity,
        double realizedProfitLoss,
        double unrealizedProfitLoss,
        double dayMove) {
}
