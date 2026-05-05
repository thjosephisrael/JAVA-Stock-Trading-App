package com.joseph.trader.model;

import java.util.List;

public record MarketQuote(
        String ticker,
        String companyName,
        String sector,
        double price,
        double previousClose,
        double change,
        double changePercent,
        double sessionHigh,
        double sessionLow,
        long volume,
        List<Double> intradayHistory) {

    public MarketQuote {
        intradayHistory = List.copyOf(intradayHistory);
    }
}
