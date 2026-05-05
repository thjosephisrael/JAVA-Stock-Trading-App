package com.joseph.trader.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

public final class SparklinePanel extends JPanel {
    private List<Double> series = List.of();
    private Color lineColor = Theme.ACCENT;

    public SparklinePanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(320, 170));
    }

    public void setSeries(List<Double> series, Color lineColor) {
        this.series = new ArrayList<>(series);
        this.lineColor = lineColor;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        g2.setColor(Theme.PANEL_ACCENT);
        g2.fillRoundRect(0, 0, width, height, 24, 24);

        if (series.size() < 2) {
            g2.dispose();
            return;
        }

        double min = series.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double max = series.stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
        double spread = Math.max(max - min, 0.01);
        int left = 18;
        int right = width - 18;
        int top = 16;
        int bottom = height - 18;

        g2.setColor(new Color(0, 0, 0, 18));
        for (int row = 1; row <= 3; row++) {
            int y = top + ((bottom - top) * row / 4);
            g2.drawLine(left, y, right, y);
        }

        Path2D.Double path = new Path2D.Double();
        for (int index = 0; index < series.size(); index++) {
            double value = series.get(index);
            double x = left + ((double) (right - left) * index / (series.size() - 1));
            double y = bottom - ((value - min) / spread) * (bottom - top);
            if (index == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }

        g2.setColor(lineColor);
        g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        double last = series.get(series.size() - 1);
        double x = right;
        double y = bottom - ((last - min) / spread) * (bottom - top);
        g2.fillOval((int) x - 5, (int) y - 5, 10, 10);
        g2.dispose();
    }
}
