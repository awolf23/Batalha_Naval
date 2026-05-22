package ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/**
 * Paleta minimalista — papel/tinta + 1 acento coral.
 * Tipografia única (Inter / fallback SansSerif).
 */
public final class Tema {

    private Tema() {}

    // ── Cores ───────────────────────────────────────────────────────────
    public static final Color PAPEL    = new Color(0xF4, 0xF1, 0xEA);
    public static final Color PAPEL_2  = new Color(0xEB, 0xE6, 0xD8);
    public static final Color TINTA    = new Color(0x1F, 0x1C, 0x19);
    public static final Color TINTA_2  = new Color(0x4A, 0x44, 0x3E);
    public static final Color MUTE     = new Color(0xC8, 0xC2, 0xB6);
    public static final Color ACENTO   = new Color(0xC7, 0x56, 0x44);

    // ── Tipos ───────────────────────────────────────────────────────────
    public static final Font UI       = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font UI_BOLD  = new Font("SansSerif", Font.BOLD,  13);
    public static final Font H1       = new Font("SansSerif", Font.BOLD,  22);
    public static final Font H2       = new Font("SansSerif", Font.BOLD,  16);
    public static final Font MONO     = new Font("Monospaced", Font.PLAIN, 12);
    public static final Font MONO_SM  = new Font("Monospaced", Font.PLAIN, 10);

    // ── Bordas ──────────────────────────────────────────────────────────
    public static Border bordaCampo() {
        return BorderFactory.createCompoundBorder(
                new LineBorder(TINTA, 1),
                new EmptyBorder(6, 10, 6, 10)
        );
    }

    public static Border bordaCaixa() {
        return new LineBorder(TINTA, 1);
    }
}
