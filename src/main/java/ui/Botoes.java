package ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Fábricas de botões com o aspecto minimalista do mockup:
 *   primário  — fundo coral, texto papel, sombra "hard"
 *   secundário — fundo papel, contorno tinta, sombra "hard"
 *   ghost     — sem fundo, sem sombra
 *
 * Sombra "hard" desenhada como Border composto (offset 2,2).
 */
public final class Botoes {

    private Botoes() {}

    public static JButton primario(String texto) {
        return construir(texto, Tema.ACENTO, Tema.PAPEL, true);
    }

    public static JButton secundario(String texto) {
        return construir(texto, Tema.PAPEL, Tema.TINTA, true);
    }

    public static JButton ghost(String texto) {
        JButton b = construir(texto, Tema.PAPEL, Tema.TINTA_2, false);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setContentAreaFilled(false);
        return b;
    }

    private static JButton construir(String texto, Color bg, Color fg, boolean sombra) {
        JButton b = new JButton(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                if (isOpaque()) {
                    g.setColor(getBackground());
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
                super.paintComponent(g);
            }
        };
        b.setFont(Tema.UI);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);

        if (sombra) {
            // Border externa simula sombra hard (2px direita/baixo)
            b.setBorder(BorderFactory.createCompoundBorder(
                    new MatteBorder(0, 0, 2, 2, Tema.TINTA),
                    BorderFactory.createCompoundBorder(
                            new LineBorder(Tema.TINTA, 1),
                            new EmptyBorder(7, 16, 7, 16)
                    )
            ));
        }

        // efeito de pressão (sombra "salta" para dentro)
        b.addMouseListener(new MouseAdapter() {
            Border original = b.getBorder();
            @Override public void mousePressed(MouseEvent e) {
                if (sombra) {
                    b.setBorder(BorderFactory.createCompoundBorder(
                            new EmptyBorder(2, 2, 0, 0),
                            BorderFactory.createCompoundBorder(
                                    new LineBorder(Tema.TINTA, 1),
                                    new EmptyBorder(7, 14, 7, 14)
                            )
                    ));
                }
            }
            @Override public void mouseReleased(MouseEvent e) { b.setBorder(original); }
        });

        return b;
    }
}
