package ru.documents.register.ui;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

final class Theme {
    static final Color INK = new Color(0x182843);
    static final Color MUTED = new Color(0x4C5E7A);
    static final Color SURFACE = Color.WHITE;
    static final Color BACKGROUND = new Color(0xF1F4F9);
    static final Color LINE = new Color(0xDCE4EF);
    static final Color NAV = new Color(0x15243E);
    static final Color NAV_ACTION = new Color(0x223555);
    static final Color NAV_TEXT = new Color(0xE9F0FF);
    static final Color BLUE = new Color(0x254DC6);
    static final Color SELECTED = new Color(0xEAF0FF);
    static final Color DANGER = new Color(0xA61C38);

    private Theme() {}

    static Font font(int size, int weight) {
        return new Font("SansSerif", weight, size);
    }

    static JLabel label(String text, int size, int weight, Color color) {
        var label = new JLabel(text);
        label.setFont(font(size, weight));
        label.setForeground(color);
        return label;
    }

    static JButton action(String text, Color fill, Color ink, Color line) {
        var button = new JButton(text);
        button.setFont(font(13, Font.BOLD));
        button.setForeground(ink);
        button.setBackground(fill);
        button.setContentAreaFilled(false);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(buttonBorder(line));
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent event) {
                button.setBorder(buttonBorder(BLUE));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent event) {
                button.setBorder(buttonBorder(line));
            }
        });
        return button;
    }

    private static Border buttonBorder(Color line) {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(line),
                BorderFactory.createEmptyBorder(9, 13, 9, 13));
    }

    static Icon glyph(String kind, Color fill, Color ink, int size) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }

            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                var g = (Graphics2D) graphics.create();
                try {
                    g.translate(x, y);
                    g.scale(size / 40.0, size / 40.0);
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(fill);
                    g.fillRoundRect(0, 0, 40, 40, 10, 10);
                    g.setColor(ink);
                    g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawRoundRect(11, 9, 18, 22, 3, 3);
                    switch (kind) {
                        case "INVOICE" -> {
                            g.drawLine(15, 15, 25, 15);
                            g.drawLine(15, 20, 25, 20);
                            g.drawLine(15, 25, 21, 25);
                        }
                        case "PAYMENT" -> {
                            g.drawLine(15, 20, 25, 20);
                            g.drawLine(21, 16, 25, 20);
                            g.drawLine(21, 24, 25, 20);
                        }
                        case "PAYMENT_REQUEST" -> {
                            g.drawLine(15, 15, 25, 15);
                            g.drawLine(16, 23, 19, 26);
                            g.drawLine(19, 26, 25, 20);
                        }
                        default -> {
                            g.drawLine(15, 16, 25, 16);
                            g.drawLine(15, 22, 25, 22);
                            g.drawLine(15, 27, 21, 27);
                        }
                    }
                } finally {
                    g.dispose();
                }
            }
        };
    }
}
