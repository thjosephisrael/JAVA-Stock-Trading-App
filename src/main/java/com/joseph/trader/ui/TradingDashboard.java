package com.joseph.trader.ui;

import com.joseph.trader.model.DashboardMetrics;
import com.joseph.trader.model.MarketQuote;
import com.joseph.trader.model.Position;
import com.joseph.trader.model.TradeSide;
import com.joseph.trader.model.Transaction;
import com.joseph.trader.model.UserProfile;
import com.joseph.trader.service.TradingPlatform;
import com.joseph.trader.util.Formatters;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TradingDashboard extends JFrame {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final TradingPlatform tradingPlatform;
    private final QuotesTableModel quotesTableModel = new QuotesTableModel();
    private final PositionsTableModel positionsTableModel = new PositionsTableModel();
    private final TransactionTableModel transactionTableModel = new TransactionTableModel();
    private final JTable quotesTable = new JTable(quotesTableModel);
    private final JTable positionsTable = new JTable(positionsTableModel);
    private final JTable transactionTable = new JTable(transactionTableModel);
    private final JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(25, 1, 100_000, 1));
    private final JComboBox<TradeSide> sidePicker = new JComboBox<>(TradeSide.values());
    private final SparklinePanel sparklinePanel = new SparklinePanel();
    private final MetricCard cashCard = new MetricCard("Cash on Hand");
    private final MetricCard valueCard = new MetricCard("Book Value");
    private final MetricCard liquidityCard = new MetricCard("Net Liquidity");
    private final MetricCard realizedCard = new MetricCard("Realized P/L");
    private final MetricCard unrealizedCard = new MetricCard("Open P/L");
    private final MetricCard dayMoveCard = new MetricCard("Day Move");
    private final JLabel tapeClockLabel = createSubtleLabel("");
    private final JLabel statusLabel = createSubtleLabel("Desk ready.");
    private final JLabel selectedTickerLabel = createHeroLabel("--");
    private final JLabel selectedCompanyLabel = createSubtleLabel("Select a name from the tape.");
    private final JLabel selectedSectorLabel = createSubtleLabel("");
    private final JLabel lastPriceLabel = createMetricValueLabel();
    private final JLabel priceChangeLabel = createSubtleLabel("");
    private final JLabel previousCloseLabel = createSubtleLabel("");
    private final JLabel dayRangeLabel = createSubtleLabel("");
    private final JLabel volumeLabel = createSubtleLabel("");
    private final JLabel orderContextLabel = createSubtleLabel("No symbol selected.");
    private final JTextArea orderSummaryArea = createOrderSummaryArea();

    private Timer refreshTimer;
    private String selectedTicker;

    public TradingDashboard(TradingPlatform tradingPlatform) {
        this.tradingPlatform = tradingPlatform;
        setTitle("Northgate Trading Desk");
        setSize(1460, 900);
        setMinimumSize(new Dimension(1240, 780));
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        wireTables();
        wireInteractions();
        refreshAll(true);
        startRefreshLoop();
        registerLifecycleHooks();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(18, 18));
        root.setBackground(Theme.CANVAS);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildCenterLayout(), BorderLayout.CENTER);
        root.add(buildFooter(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel buildHeader() {
        UserProfile userProfile = tradingPlatform.userProfile();

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel titleLabel = new JLabel("Northgate Trading Desk");
        titleLabel.setFont(Theme.DISPLAY);
        titleLabel.setForeground(Theme.INK);

        JLabel subtitleLabel = createSubtleLabel(
                userProfile.displayName() + "  |  " + userProfile.accountName() + "  |  Synthetic market session");
        subtitleLabel.setFont(Theme.BODY);

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(titleLabel);
        left.add(Box.createVerticalStrut(4));
        left.add(subtitleLabel);

        JPanel right = createPanel(new BorderLayout());
        right.setPreferredSize(new Dimension(300, 86));
        JLabel label = new JLabel("Session Clock", SwingConstants.RIGHT);
        label.setForeground(Theme.MUTED);
        label.setFont(Theme.SMALL);
        tapeClockLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        tapeClockLabel.setFont(new Font("Consolas", Font.PLAIN, 24));
        tapeClockLabel.setForeground(Theme.ACCENT);
        right.add(label, BorderLayout.NORTH);
        right.add(tapeClockLabel, BorderLayout.CENTER);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private Component buildCenterLayout() {
        JSplitPane rootSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildMarketTapePanel(), buildWorkspacePanel());
        rootSplit.setResizeWeight(0.43);
        rootSplit.setDividerSize(12);
        rootSplit.setBorder(null);
        return rootSplit;
    }

    private Component buildMarketTapePanel() {
        JPanel marketPanel = createSectionPanel("Market Tape");
        marketPanel.add(buildTapeToolbar(), BorderLayout.NORTH);
        marketPanel.add(new JScrollPane(quotesTable), BorderLayout.CENTER);
        return marketPanel;
    }

    private Component buildTapeToolbar() {
        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 12, 0));

        JLabel summary = createSubtleLabel("Click a symbol to load it into the spotlight and the deal ticket.");
        summary.setFont(Theme.BODY);
        toolbar.add(summary, BorderLayout.WEST);

        JLabel legend = createSubtleLabel("Green = up on the day, red = down.");
        legend.setHorizontalAlignment(SwingConstants.RIGHT);
        toolbar.add(legend, BorderLayout.EAST);
        return toolbar;
    }

    private Component buildWorkspacePanel() {
        JPanel workspace = new JPanel(new BorderLayout(18, 18));
        workspace.setOpaque(false);
        workspace.add(buildMetricsRow(), BorderLayout.NORTH);

        JSplitPane verticalSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildDecisionDeck(), buildBookAndBlotter());
        verticalSplit.setResizeWeight(0.46);
        verticalSplit.setDividerSize(12);
        verticalSplit.setBorder(null);

        workspace.add(verticalSplit, BorderLayout.CENTER);
        return workspace;
    }

    private Component buildMetricsRow() {
        JPanel cards = new JPanel(new GridLayout(1, 6, 12, 0));
        cards.setOpaque(false);
        cards.add(cashCard);
        cards.add(valueCard);
        cards.add(liquidityCard);
        cards.add(realizedCard);
        cards.add(unrealizedCard);
        cards.add(dayMoveCard);
        return cards;
    }

    private Component buildDecisionDeck() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildSpotlightPanel(), buildOrderTicketPanel());
        split.setResizeWeight(0.56);
        split.setDividerSize(12);
        split.setBorder(null);
        return split;
    }

    private Component buildSpotlightPanel() {
        JPanel panel = createSectionPanel("Nameplate");

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(selectedTickerLabel);
        top.add(Box.createVerticalStrut(4));
        top.add(selectedCompanyLabel);
        top.add(Box.createVerticalStrut(2));
        top.add(selectedSectorLabel);
        top.add(Box.createVerticalStrut(12));
        top.add(lastPriceLabel);
        top.add(Box.createVerticalStrut(4));
        top.add(priceChangeLabel);
        top.add(Box.createVerticalStrut(10));
        top.add(previousCloseLabel);
        top.add(Box.createVerticalStrut(3));
        top.add(dayRangeLabel);
        top.add(Box.createVerticalStrut(3));
        top.add(volumeLabel);

        panel.add(top, BorderLayout.NORTH);
        panel.add(sparklinePanel, BorderLayout.CENTER);
        return panel;
    }

    private Component buildOrderTicketPanel() {
        JPanel panel = createSectionPanel("Deal Ticket");

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(new EmptyBorder(4, 0, 0, 0));

        form.add(createFormRow("Selected", orderContextLabel));
        form.add(Box.createVerticalStrut(10));
        form.add(createFormRow("Side", sidePicker));
        form.add(Box.createVerticalStrut(10));
        form.add(createFormRow("Shares", quantitySpinner));
        form.add(Box.createVerticalStrut(14));
        form.add(orderSummaryArea);
        form.add(Box.createVerticalStrut(14));

        JPanel actions = new JPanel(new GridLayout(1, 2, 12, 0));
        actions.setOpaque(false);

        JButton buyButton = createActionButton("Buy Shares", Theme.POSITIVE);
        buyButton.addActionListener(event -> submitOrder(TradeSide.BUY));
        JButton sellButton = createActionButton("Sell Shares", Theme.NEGATIVE);
        sellButton.addActionListener(event -> submitOrder(TradeSide.SELL));
        actions.add(buyButton);
        actions.add(sellButton);

        form.add(actions);
        panel.add(form, BorderLayout.CENTER);
        return panel;
    }

    private Component buildBookAndBlotter() {
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, buildPositionsPanel(), buildBlotterPanel());
        split.setResizeWeight(0.56);
        split.setDividerSize(12);
        split.setBorder(null);
        return split;
    }

    private Component buildPositionsPanel() {
        JPanel panel = createSectionPanel("Open Positions");
        panel.add(new JScrollPane(positionsTable), BorderLayout.CENTER);
        return panel;
    }

    private Component buildBlotterPanel() {
        JPanel panel = createSectionPanel("Trade Blotter");
        panel.add(new JScrollPane(transactionTable), BorderLayout.CENTER);
        return panel;
    }

    private Component buildFooter() {
        JPanel footer = createPanel(new BorderLayout());
        footer.add(statusLabel, BorderLayout.WEST);
        return footer;
    }

    private void wireTables() {
        styleTable(quotesTable);
        styleTable(positionsTable);
        styleTable(transactionTable);

        quotesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        quotesTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                int selectedRow = quotesTable.getSelectedRow();
                if (selectedRow >= 0) {
                    selectedTicker = (String) quotesTableModel.getValueAt(selectedRow, 0);
                    refreshSpotlight();
                }
            }
        });

        quotesTable.getColumnModel().getColumn(0).setCellRenderer(new TickerRenderer());
        quotesTable.getColumnModel().getColumn(2).setCellRenderer(new CurrencyRenderer(false));
        quotesTable.getColumnModel().getColumn(3).setCellRenderer(new CurrencyRenderer(true));
        quotesTable.getColumnModel().getColumn(4).setCellRenderer(new PercentRenderer());
        quotesTable.getColumnModel().getColumn(5).setCellRenderer(new IntegerRenderer());

        positionsTable.getColumnModel().getColumn(0).setCellRenderer(new TickerRenderer());
        positionsTable.getColumnModel().getColumn(2).setCellRenderer(new IntegerRenderer());
        positionsTable.getColumnModel().getColumn(3).setCellRenderer(new CurrencyRenderer(false));
        positionsTable.getColumnModel().getColumn(4).setCellRenderer(new CurrencyRenderer(false));
        positionsTable.getColumnModel().getColumn(5).setCellRenderer(new CurrencyRenderer(false));
        positionsTable.getColumnModel().getColumn(6).setCellRenderer(new CurrencyRenderer(true));

        transactionTable.getColumnModel().getColumn(0).setCellRenderer(new TimestampRenderer());
        transactionTable.getColumnModel().getColumn(1).setCellRenderer(new SideRenderer());
        transactionTable.getColumnModel().getColumn(3).setCellRenderer(new IntegerRenderer());
        transactionTable.getColumnModel().getColumn(4).setCellRenderer(new CurrencyRenderer(false));
        transactionTable.getColumnModel().getColumn(5).setCellRenderer(new CurrencyRenderer(false));
        transactionTable.getColumnModel().getColumn(6).setCellRenderer(new CurrencyRenderer(false));

        configureColumnWidths(quotesTable.getColumnModel(), new int[]{82, 206, 88, 96, 84, 88});
        configureColumnWidths(positionsTable.getColumnModel(), new int[]{78, 170, 76, 92, 84, 110, 100});
        configureColumnWidths(transactionTable.getColumnModel(), new int[]{132, 72, 72, 72, 84, 92, 108});
    }

    private void wireInteractions() {
        quantitySpinner.addChangeListener(event -> updateOrderSummary());
        sidePicker.addActionListener(event -> updateOrderSummary());
    }

    private void refreshAll(boolean firstLoad) {
        List<MarketQuote> quotes = tradingPlatform.marketQuotes();
        quotesTableModel.setQuotes(quotes);
        ensureSelection(quotes, firstLoad);
        refreshMetrics();
        refreshPositions(quotes);
        refreshTransactions();
        refreshSpotlight();
        tapeClockLabel.setText(LocalTime.now().format(CLOCK));
        statusLabel.setText("Market tape refreshed at " + tapeClockLabel.getText() + ".");
    }

    private void refreshMetrics() {
        DashboardMetrics metrics = tradingPlatform.dashboardMetrics();
        cashCard.update(metrics.cashBalance(), false);
        valueCard.update(metrics.marketValue(), false);
        liquidityCard.update(metrics.netLiquidity(), false);
        realizedCard.update(metrics.realizedProfitLoss(), true);
        unrealizedCard.update(metrics.unrealizedProfitLoss(), true);
        dayMoveCard.update(metrics.dayMove(), true);
    }

    private void refreshPositions(List<MarketQuote> quotes) {
        Map<String, MarketQuote> byTicker = new HashMap<>();
        quotes.forEach(quote -> byTicker.put(quote.ticker(), quote));
        positionsTableModel.setRows(tradingPlatform.positions().stream()
                .map(position -> new PositionRow(position, byTicker.get(position.ticker())))
                .toList());
    }

    private void refreshTransactions() {
        transactionTableModel.setTransactions(tradingPlatform.transactions());
    }

    private void refreshSpotlight() {
        if (selectedTicker == null) {
            selectedTickerLabel.setText("--");
            selectedCompanyLabel.setText("Select a name from the tape.");
            selectedSectorLabel.setText("");
            lastPriceLabel.setText("--");
            priceChangeLabel.setText("");
            previousCloseLabel.setText("");
            dayRangeLabel.setText("");
            volumeLabel.setText("");
            orderContextLabel.setText("No symbol selected.");
            orderSummaryArea.setText("Pick a symbol from the tape to build an order.");
            sparklinePanel.setSeries(List.of(), Theme.ACCENT);
            return;
        }

        MarketQuote quote = tradingPlatform.marketQuote(selectedTicker);
        if (quote == null) {
            return;
        }

        selectedTickerLabel.setText(quote.ticker());
        selectedCompanyLabel.setText(quote.companyName());
        selectedSectorLabel.setText("Sector: " + quote.sector());
        lastPriceLabel.setText(Formatters.currency(quote.price()));
        lastPriceLabel.setForeground(colorForSignedNumber(quote.change()));
        priceChangeLabel.setText(Formatters.signedCurrency(quote.change()) + "  |  " + Formatters.signedPercent(quote.changePercent()));
        priceChangeLabel.setForeground(colorForSignedNumber(quote.change()));
        previousCloseLabel.setText("Prev close: " + Formatters.currency(quote.previousClose()));
        dayRangeLabel.setText("Day range: " + Formatters.currency(quote.sessionLow()) + " to " + Formatters.currency(quote.sessionHigh()));
        volumeLabel.setText("Volume: " + Formatters.integer(quote.volume()));
        orderContextLabel.setText(quote.ticker() + "  |  " + quote.companyName());
        sparklinePanel.setSeries(quote.intradayHistory(), colorForSignedNumber(quote.change()));
        updateOrderSummary();
    }

    private void updateOrderSummary() {
        if (selectedTicker == null) {
            orderSummaryArea.setText("Pick a symbol from the tape to build an order.");
            return;
        }

        MarketQuote quote = tradingPlatform.marketQuote(selectedTicker);
        if (quote == null) {
            orderSummaryArea.setText("Live price not available.");
            return;
        }

        int quantity = (Integer) quantitySpinner.getValue();
        double estimatedNotional = quote.price() * quantity;
        TradeSide side = (TradeSide) sidePicker.getSelectedItem();

        String message = side == TradeSide.BUY
                ? "Estimated debit: " + Formatters.currency(estimatedNotional)
                : "Estimated credit: " + Formatters.currency(estimatedNotional);

        orderSummaryArea.setText(message
                + "\nLast price: " + Formatters.currency(quote.price())
                + "\nReference move: " + Formatters.signedPercent(quote.changePercent()));
    }

    private void ensureSelection(List<MarketQuote> quotes, boolean firstLoad) {
        if (quotes.isEmpty()) {
            selectedTicker = null;
            return;
        }

        boolean selectionMissing = selectedTicker == null || quotes.stream().noneMatch(quote -> quote.ticker().equals(selectedTicker));
        if (selectionMissing || firstLoad) {
            selectedTicker = quotes.get(0).ticker();
        }

        for (int row = 0; row < quotes.size(); row++) {
            if (quotes.get(row).ticker().equals(selectedTicker)) {
                final int rowIndex = row;
                SwingUtilities.invokeLater(() -> {
                    quotesTable.getSelectionModel().setSelectionInterval(rowIndex, rowIndex);
                    quotesTable.scrollRectToVisible(quotesTable.getCellRect(rowIndex, 0, true));
                });
                break;
            }
        }
    }

    private void submitOrder(TradeSide tradeSide) {
        if (selectedTicker == null) {
            JOptionPane.showMessageDialog(this, "Pick a symbol before you send an order.", "Order blocked", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            int shares = (Integer) quantitySpinner.getValue();
            Transaction transaction = tradingPlatform.placeOrder(tradeSide, selectedTicker, shares);
            sidePicker.setSelectedItem(tradeSide);
            refreshAll(false);
            statusLabel.setText(transaction.id() + " filled: "
                    + tradeSide.label() + " " + transaction.quantity() + " "
                    + transaction.ticker() + " at " + Formatters.currency(transaction.unitPrice()) + ".");
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(), "Order rejected", JOptionPane.ERROR_MESSAGE);
            statusLabel.setText("Order rejected: " + exception.getMessage());
        }
    }

    private void startRefreshLoop() {
        refreshTimer = new Timer(1_250, event -> refreshAll(false));
        refreshTimer.start();
    }

    private void registerLifecycleHooks() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (refreshTimer != null) {
                    refreshTimer.stop();
                }
                tradingPlatform.shutdown();
            }
        });
    }

    private JPanel createSectionPanel(String title) {
        JPanel panel = createPanel(new BorderLayout(12, 12));
        panel.add(createSectionTitle(title), BorderLayout.NORTH);
        return panel;
    }

    private JPanel createPanel(BorderLayout layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(Theme.PANEL);
        panel.setBorder(new CompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                new EmptyBorder(16, 16, 16, 16)));
        return panel;
    }

    private JLabel createSectionTitle(String title) {
        JLabel label = new JLabel(title);
        label.setFont(Theme.SECTION);
        label.setForeground(Theme.INK);
        return label;
    }

    private JLabel createSubtleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.SMALL);
        label.setForeground(Theme.MUTED);
        return label;
    }

    private JLabel createHeroLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 34));
        label.setForeground(Theme.INK);
        return label;
    }

    private JLabel createMetricValueLabel() {
        JLabel label = new JLabel("--");
        label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 30));
        label.setForeground(Theme.INK);
        return label;
    }

    private JTextArea createOrderSummaryArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.BODY);
        area.setForeground(Theme.INK);
        area.setBackground(Theme.PANEL_ACCENT);
        area.setBorder(new CompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                new EmptyBorder(12, 12, 12, 12)));
        area.setRows(4);
        return area;
    }

    private JPanel createFormRow(String labelText, Component component) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setFont(Theme.BODY);
        label.setForeground(Theme.INK);
        label.setPreferredSize(new Dimension(70, 32));

        if (component instanceof JComboBox<?> comboBox) {
            comboBox.setFont(Theme.BODY);
            comboBox.setBackground(Color.WHITE);
        }
        if (component instanceof JSpinner spinner) {
            spinner.setFont(Theme.BODY);
        }

        row.add(label, BorderLayout.WEST);
        row.add(component, BorderLayout.CENTER);
        return row;
    }

    private JButton createActionButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 13));
        return button;
    }

    private void styleTable(JTable table) {
        table.setFont(Theme.BODY);
        table.setRowHeight(28);
        table.setGridColor(Theme.BORDER);
        table.setShowGrid(false);
        table.setSelectionBackground(new Color(226, 218, 203));
        table.setSelectionForeground(Theme.INK);
        table.setBackground(Color.WHITE);
        table.setForeground(Theme.INK);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setAutoCreateRowSorter(false);
        table.setDefaultRenderer(Object.class, new BaseRenderer());

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
        header.setBackground(Theme.PANEL_ACCENT);
        header.setForeground(Theme.INK);
        header.setBorder(UIManager.getBorder("TableHeader.cellBorder"));
    }

    private void configureColumnWidths(TableColumnModel model, int[] widths) {
        for (int index = 0; index < widths.length; index++) {
            model.getColumn(index).setPreferredWidth(widths[index]);
        }
    }

    private Color colorForSignedNumber(double value) {
        if (value > 0.0001) {
            return Theme.POSITIVE;
        }
        if (value < -0.0001) {
            return Theme.NEGATIVE;
        }
        return Theme.NEUTRAL;
    }

    private record PositionRow(Position position, MarketQuote quote) {
    }

    private final class QuotesTableModel extends AbstractTableModel {
        private final String[] columns = {"Symbol", "Company", "Price", "Change", "Change %", "Volume"};
        private List<MarketQuote> quotes = List.of();

        public void setQuotes(List<MarketQuote> quotes) {
            this.quotes = List.copyOf(quotes);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return quotes.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            MarketQuote quote = quotes.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> quote.ticker();
                case 1 -> quote.companyName();
                case 2 -> quote.price();
                case 3 -> quote.change();
                case 4 -> quote.changePercent();
                case 5 -> quote.volume();
                default -> "";
            };
        }
    }

    private final class PositionsTableModel extends AbstractTableModel {
        private final String[] columns = {"Symbol", "Name", "Shares", "Avg Cost", "Last", "Market Value", "Open P/L"};
        private List<PositionRow> rows = List.of();

        public void setRows(List<PositionRow> rows) {
            this.rows = List.copyOf(rows);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            PositionRow row = rows.get(rowIndex);
            Position position = row.position();
            MarketQuote quote = row.quote();
            double lastPrice = quote == null ? 0.0 : quote.price();
            double marketValue = position.quantity() * lastPrice;
            double openProfitLoss = (lastPrice - position.averageCost()) * position.quantity();

            return switch (columnIndex) {
                case 0 -> position.ticker();
                case 1 -> position.companyName();
                case 2 -> position.quantity();
                case 3 -> position.averageCost();
                case 4 -> lastPrice;
                case 5 -> marketValue;
                case 6 -> openProfitLoss;
                default -> "";
            };
        }
    }

    private final class TransactionTableModel extends AbstractTableModel {
        private final String[] columns = {"Time", "Side", "Symbol", "Shares", "Price", "Gross", "Cash After"};
        private List<Transaction> transactions = List.of();

        public void setTransactions(List<Transaction> transactions) {
            this.transactions = List.copyOf(transactions);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return transactions.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Transaction transaction = transactions.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> transaction.timestamp();
                case 1 -> transaction.side();
                case 2 -> transaction.ticker();
                case 3 -> transaction.quantity();
                case 4 -> transaction.unitPrice();
                case 5 -> transaction.grossAmount();
                case 6 -> transaction.cashAfterTrade();
                default -> "";
            };
        }
    }

    private static class MetricCard extends JPanel {
        private final JLabel valueLabel = new JLabel("--");

        private MetricCard(String title) {
            super(new BorderLayout(0, 6));
            setBackground(Theme.PANEL);
            setBorder(new CompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                    new EmptyBorder(12, 14, 12, 14)));

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(Theme.SMALL);
            titleLabel.setForeground(Theme.MUTED);

            valueLabel.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 20));
            valueLabel.setForeground(Theme.INK);

            add(titleLabel, BorderLayout.NORTH);
            add(valueLabel, BorderLayout.CENTER);
        }

        private void update(double value, boolean signed) {
            valueLabel.setText(signed ? Formatters.signedCurrency(value) : Formatters.currency(value));
            if (signed) {
                valueLabel.setForeground(value > 0 ? Theme.POSITIVE : value < 0 ? Theme.NEGATIVE : Theme.INK);
            } else {
                valueLabel.setForeground(Theme.INK);
            }
        }
    }

    private static class BaseRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            Component component = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                component.setBackground(row % 2 == 0 ? Color.WHITE : Theme.TABLE_ALT);
                component.setForeground(Theme.INK);
            }
            setBorder(new EmptyBorder(0, 8, 0, 8));
            return component;
        }
    }

    private static class TickerRenderer extends BaseRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            label.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 12));
            return label;
        }
    }

    private static class CurrencyRenderer extends BaseRenderer {
        private final boolean signed;

        private CurrencyRenderer(boolean signed) {
            this.signed = signed;
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            double amount = value instanceof Number number ? number.doubleValue() : 0.0;
            label.setText(signed ? Formatters.signedCurrency(amount) : Formatters.currency(amount));
            if (!isSelected && signed) {
                label.setForeground(amount > 0 ? Theme.POSITIVE : amount < 0 ? Theme.NEGATIVE : Theme.INK);
            }
            return label;
        }
    }

    private static class PercentRenderer extends BaseRenderer {
        private PercentRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            double amount = value instanceof Number number ? number.doubleValue() : 0.0;
            label.setText(Formatters.signedPercent(amount));
            if (!isSelected) {
                label.setForeground(amount > 0 ? Theme.POSITIVE : amount < 0 ? Theme.NEGATIVE : Theme.INK);
            }
            return label;
        }
    }

    private static class IntegerRenderer extends BaseRenderer {
        private IntegerRenderer() {
            setHorizontalAlignment(SwingConstants.RIGHT);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            long amount = value instanceof Number number ? number.longValue() : 0L;
            label.setText(Formatters.integer(amount));
            return label;
        }
    }

    private static class TimestampRenderer extends BaseRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (value instanceof java.time.LocalDateTime timestamp) {
                label.setText(Formatters.timestamp(timestamp));
            }
            return label;
        }
    }

    private static class SideRenderer extends BaseRenderer {
        private SideRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            JLabel label = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (value instanceof TradeSide tradeSide) {
                label.setText(tradeSide.label().toUpperCase());
                if (!isSelected) {
                    label.setForeground(tradeSide == TradeSide.BUY ? Theme.POSITIVE : Theme.NEGATIVE);
                }
            }
            return label;
        }
    }
}
