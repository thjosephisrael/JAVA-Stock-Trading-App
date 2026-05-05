package com.joseph.trader.model;

public enum TradeSide {
    BUY("Buy"),
    SELL("Sell");

    private final String label;

    TradeSide(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
