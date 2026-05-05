package com.joseph.trader.model;

public record Stock(
        String ticker,
        String companyName,
        String sector,
        double openingPrice) {
}
