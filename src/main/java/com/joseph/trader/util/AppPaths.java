package com.joseph.trader.util;

import java.nio.file.Path;

public final class AppPaths {
    private AppPaths() {
    }

    public static Path portfolioFile() {
        return Path.of("data", "lagos-growth-book.ledger");
    }
}
