package com.joseph.trader.service;

import com.joseph.trader.model.PortfolioState;
import com.joseph.trader.model.Position;
import com.joseph.trader.model.TradeSide;
import com.joseph.trader.model.Transaction;
import com.joseph.trader.model.UserProfile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public final class PersistenceService {
    private final Path filePath;

    public PersistenceService(Path filePath) {
        this.filePath = filePath;
    }

    public Portfolio load(UserProfile defaultProfile) throws IOException {
        if (Files.notExists(filePath)) {
            return new Portfolio(defaultProfile);
        }

        List<String> lines = Files.readAllLines(filePath, StandardCharsets.UTF_8);
        UserProfile userProfile = defaultProfile;
        double cashBalance = defaultProfile.startingCash();
        double realizedProfitLoss = 0.0;
        int nextTransactionNumber = 1001;
        List<Position> positions = new ArrayList<>();
        List<Transaction> transactions = new ArrayList<>();

        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }

            String[] columns = split(line);
            switch (columns[0]) {
                case "USER" -> userProfile = new UserProfile(decode(columns[1]), decode(columns[2]), Double.parseDouble(columns[3]));
                case "CASH" -> cashBalance = Double.parseDouble(columns[1]);
                case "REALIZED" -> realizedProfitLoss = Double.parseDouble(columns[1]);
                case "NEXT_TX" -> nextTransactionNumber = Integer.parseInt(columns[1]);
                case "POSITION" -> positions.add(new Position(
                        decode(columns[1]),
                        decode(columns[2]),
                        Integer.parseInt(columns[3]),
                        Double.parseDouble(columns[4])));
                case "TRANSACTION" -> transactions.add(new Transaction(
                        decode(columns[1]),
                        LocalDateTime.parse(columns[2]),
                        TradeSide.valueOf(columns[3]),
                        decode(columns[4]),
                        decode(columns[5]),
                        Integer.parseInt(columns[6]),
                        Double.parseDouble(columns[7]),
                        Double.parseDouble(columns[8]),
                        Double.parseDouble(columns[9]),
                        decode(columns[10])));
                default -> {
                }
            }
        }

        return new Portfolio(userProfile, cashBalance, realizedProfitLoss, nextTransactionNumber, positions, transactions);
    }

    public void save(Portfolio portfolio) throws IOException {
        PortfolioState state = portfolio.snapshot();
        List<String> lines = new ArrayList<>();
        lines.add("# Northgate Trading Desk portfolio ledger");
        lines.add(join("USER",
                encode(state.userProfile().displayName()),
                encode(state.userProfile().accountName()),
                Double.toString(state.userProfile().startingCash())));
        lines.add(join("CASH", Double.toString(state.cashBalance())));
        lines.add(join("REALIZED", Double.toString(state.realizedProfitLoss())));
        lines.add(join("NEXT_TX", Integer.toString(state.nextTransactionNumber())));

        for (Position position : state.positions()) {
            lines.add(join("POSITION",
                    encode(position.ticker()),
                    encode(position.companyName()),
                    Integer.toString(position.quantity()),
                    Double.toString(position.averageCost())));
        }

        for (Transaction transaction : state.transactions()) {
            lines.add(join("TRANSACTION",
                    encode(transaction.id()),
                    transaction.timestamp().toString(),
                    transaction.side().name(),
                    encode(transaction.ticker()),
                    encode(transaction.companyName()),
                    Integer.toString(transaction.quantity()),
                    Double.toString(transaction.unitPrice()),
                    Double.toString(transaction.grossAmount()),
                    Double.toString(transaction.cashAfterTrade()),
                    encode(transaction.note())));
        }

        Files.createDirectories(filePath.getParent());
        Files.write(filePath, lines, StandardCharsets.UTF_8);
    }

    private String join(String... columns) {
        return String.join("\t", columns);
    }

    private String[] split(String line) {
        return line.split("\t", -1);
    }

    private String encode(String input) {
        return input.replace("\\", "\\\\").replace("\t", "\\t");
    }

    private String decode(String input) {
        StringBuilder builder = new StringBuilder();
        boolean escaping = false;
        for (int index = 0; index < input.length(); index++) {
            char current = input.charAt(index);
            if (escaping) {
                builder.append(current == 't' ? '\t' : current);
                escaping = false;
            } else if (current == '\\') {
                escaping = true;
            } else {
                builder.append(current);
            }
        }
        if (escaping) {
            builder.append('\\');
        }
        return builder.toString();
    }
}
