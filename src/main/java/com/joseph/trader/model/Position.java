package com.joseph.trader.model;

public final class Position {
    private final String ticker;
    private final String companyName;
    private int quantity;
    private double averageCost;

    public Position(String ticker, String companyName, int quantity, double averageCost) {
        this.ticker = ticker;
        this.companyName = companyName;
        this.quantity = quantity;
        this.averageCost = averageCost;
    }

    public String ticker() {
        return ticker;
    }

    public String companyName() {
        return companyName;
    }

    public int quantity() {
        return quantity;
    }

    public double averageCost() {
        return averageCost;
    }

    public void buy(int shares, double unitPrice) {
        double combinedCost = (averageCost * quantity) + (unitPrice * shares);
        quantity += shares;
        averageCost = combinedCost / quantity;
    }

    public double sell(int shares, double unitPrice) {
        if (shares > quantity) {
            throw new IllegalArgumentException("Not enough shares to sell.");
        }

        double realizedProfitLoss = (unitPrice - averageCost) * shares;
        quantity -= shares;

        if (quantity == 0) {
            averageCost = 0.0;
        }

        return realizedProfitLoss;
    }

    public Position copy() {
        return new Position(ticker, companyName, quantity, averageCost);
    }
}
