package com.joseph.trader.app;

import com.joseph.trader.service.TradingPlatform;
import com.joseph.trader.ui.TradingDashboard;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.IOException;

public final class StockTradingApplication {
    private StockTradingApplication() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            installSystemLookAndFeel();

            try {
                TradingPlatform tradingPlatform = TradingPlatform.bootstrap();
                tradingPlatform.start();

                TradingDashboard dashboard = new TradingDashboard(tradingPlatform);
                dashboard.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                dashboard.setVisible(true);
            } catch (IOException | RuntimeException exception) {
                JOptionPane.showMessageDialog(
                        null,
                        "Application startup failed:\n" + exception.getMessage(),
                        "Northgate Trading Desk",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void installSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
    }
}
