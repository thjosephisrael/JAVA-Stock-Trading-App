package com.joseph.trader.model;

public record UserProfile(
        String displayName,
        String accountName,
        double startingCash) {
}
