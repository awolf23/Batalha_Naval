package ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Tabuleiro 10×10 com labels A-J / 1-10.
 *
 * Cada célula pode estar em estados:
 *   VAZIA, NAVIO (visível só no tabuleiro próprio),
 *   AGUA (tiro errado), ACERTO, AFUNDADO, ALVO (mira)
 *
 * O painel notifica um Listener quando uma célula é clicada,
 * útil para o tabuleiro do adversário (efetuar tiro).
 */
public class PainelTabuleiro extends JPanel {

    public enum Estado { VAZIA, NAVIO, AGUA, ACERTO, AFUNDADO, ALVO }

    public interface Listener {
        void celulaClicada(int linha, int coluna);
    }

    private static final int N = 10;
    private static final int PAD = 22;

    private final Estado[][] grelha = new Estado[N][N];
    private boolean mostrarNavios;
    private Listener listener;

    private Color[] coresNavios;
    private int[][] naviosMap;

    private int previewLinha = -1;
    private int previewColuna = -1;
    private int previewTamanho = -1;
    private boolean previewHorizontal = true;

    public PainelTabuleiro(boolean mostrarNavios) {
        this.mostrarNavios = mostrarNavios;
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                grelha[r][c] = Estado.VAZIA;

        setBackground(Tema.PAPEL);
        setPreferredSize(new Dimension(340, 340));

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int[] rc = pixelParaCelula(e.getX(), e.getY());
                if (rc != null && listener != null)
                    listener.celulaClicada(rc[0], rc[1]);
            }
        });
    }

    public void setListener(Listener l) { this.listener = l; }

    public void setEstado(int r, int c, Estado e) {
        if (r >= 0 && r < N && c >= 0 && c < N) {
            grelha[r][c] = e;
            repaint();
        }
    }

    public Estado getEstado(int r, int c) { return grelha[r][c]; }

    public void setCoresNavios(Color[] cores, int[][] mapa) {
        this.coresNavios = cores;
        this.naviosMap = mapa;
        repaint();
    }

    public void setPreview(int linha, int coluna, int tamanho, boolean horizontal) {
        this.previewLinha = linha;
        this.previewColuna = coluna;
        this.previewTamanho = tamanho;
        this.previewHorizontal = horizontal;
        repaint();
    }

    public void limparPreview() {
        this.previewLinha = -1;
        this.previewColuna = -1;
        this.previewTamanho = -1;
        repaint();
    }

    // ── desenho ─────────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth(), h = getHeight();
        int tam = Math.min(w, h);
        int x0 = (w - tam) / 2;
        int y0 = (h - tam) / 2;
        int cs = (tam - PAD) / N;
        int gx = x0 + PAD;
        int gy = y0 + PAD;

        // Labels
        g.setFont(Tema.MONO_SM);
        g.setColor(Tema.TINTA_2);
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < N; i++) {
            String letra = String.valueOf((char) ('A' + i));
            int lx = gx + i * cs + (cs - fm.stringWidth(letra)) / 2;
            g.drawString(letra, lx, gy - 6);

            String num = String.valueOf(i + 1);
            int ly = gy + i * cs + cs / 2 + fm.getAscent() / 2 - 1;
            g.drawString(num, gx - PAD + 4, ly);
        }

        // Grelha
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                int x = gx + c * cs;
                int y = gy + r * cs;
                desenharCelula(g, grelha[r][c], x, y, cs, r, c);
            }
        }

        // Preview do navio
        if (previewLinha >= 0 && previewTamanho > 0) {
            g.setColor(new Color(200, 200, 200, 100)); // Cinzento semi-transparente
            if (previewHorizontal) {
                for (int c = previewColuna; c < previewColuna + previewTamanho && c < N; c++) {
                    int x = gx + c * cs;
                    int y = gy + previewLinha * cs;
                    g.fillRect(x + 1, y + 1, cs - 2, cs - 2);
                }
            } else {
                for (int r = previewLinha; r < previewLinha + previewTamanho && r < N; r++) {
                    int x = gx + previewColuna * cs;
                    int y = gy + r * cs;
                    g.fillRect(x + 1, y + 1, cs - 2, cs - 2);
                }
            }
        }

        // Contorno externo
        g.setColor(Tema.TINTA);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRect(gx, gy, cs * N, cs * N);

        g.dispose();
    }

    private void desenharCelula(Graphics2D g, Estado e, int x, int y, int s, int r, int c) {
        // fundo
        Color fundo = Tema.PAPEL;
        if (e == Estado.AFUNDADO) fundo = new Color(0xF6, 0xDC, 0xD2);
        g.setColor(fundo);
        g.fillRect(x, y, s, s);

        // contorno suave
        g.setColor(Tema.MUTE);
        g.setStroke(new BasicStroke(1f));
        g.drawRect(x, y, s, s);

        switch (e) {
            case NAVIO:
                if (mostrarNavios) {
                    int tipoNavio = naviosMap != null && naviosMap[r][c] > 0 ? naviosMap[r][c] - 1 : 0;
                    Color cor = (coresNavios != null && tipoNavio >= 0 && tipoNavio < coresNavios.length)
                            ? coresNavios[tipoNavio]
                            : Tema.TINTA;
                    g.setColor(cor);
                    g.fillRect(x + 3, y + 3, s - 6, s - 6);
                }
                break;
            case AGUA:
                g.setColor(Tema.TINTA_2);
                int dot = Math.max(3, s / 6);
                g.fillOval(x + s/2 - dot/2, y + s/2 - dot/2, dot, dot);
                break;
            case ACERTO:
            case AFUNDADO:
                g.setColor(Tema.ACENTO);
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int m = s / 4;
                g.drawLine(x + m, y + m, x + s - m, y + s - m);
                g.drawLine(x + s - m, y + m, x + m, y + s - m);
                break;
            case ALVO:
                g.setColor(Tema.ACENTO);
                g.setStroke(new BasicStroke(2f));
                g.drawRect(x + 2, y + 2, s - 4, s - 4);
                break;
            default: break;
        }
    }

    public int[] pixelParaCelula(int px, int py) {
        int w = getWidth(), h = getHeight();
        int tam = Math.min(w, h);
        int x0 = (w - tam) / 2;
        int y0 = (h - tam) / 2;
        int cs = (tam - PAD) / N;
        int gx = x0 + PAD;
        int gy = y0 + PAD;
        int c = (px - gx) / cs;
        int r = (py - gy) / cs;
        if (r < 0 || r >= N || c < 0 || c >= N) return null;
        return new int[]{ r, c };
    }
}