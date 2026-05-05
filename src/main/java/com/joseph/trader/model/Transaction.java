package com.joseph.trader.model;

import java.time.LocalDateTime;

public record Transaction(
        String id,
        LocalDateTime timestamp,
        TradeSide side,
        String ticker,
        String companyName,
        int quantity,
        double unitPrice,
        double grossAmount,
        double cashAfterTrade,
        String note) {
}
