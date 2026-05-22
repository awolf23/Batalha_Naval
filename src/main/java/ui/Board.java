package ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class Board extends JPanel {

    // Constantes do tabuleiro
    private static final int TAMANHO_CELULA = 30;      // Tamanho de cada célula em pixels
    private static final int NUM_COLUNAS = 10;         // 10 colunas (A-J)
    private static final int NUM_LINHAS = 10;          // 10 linhas (1-10)
    private int padding;                               // Espaço entre as bordas e o grid

    public Board() {
        this.padding = 20;                             // Define o espaço das margens
        setPreferredSize(new Dimension(
                NUM_COLUNAS * TAMANHO_CELULA + padding * 2,  // Largura: grid + margens
                NUM_LINHAS * TAMANHO_CELULA + padding * 2    // Altura: grid + margens
        ));
        setBackground(Color.WHITE);                    // Fundo branco

        // Adiciona listener para cliques do rato
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleCellClick(e.getX(), e.getY());
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        // Ativa anti-aliasing para melhor qualidade de desenho
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Desenha os elementos do tabuleiro
        drawColumnLabels(g2d);    // Desenha A-J no topo
        drawRowLabels(g2d);       // Desenha 1-10 à esquerda
        drawGrid(g2d);            // Desenha as linhas do grid
    }

    /**
     * Desenha os rótulos das colunas (A-J) no topo do tabuleiro
     */
    private void drawColumnLabels(Graphics2D g) {
        g.setColor(Color.GRAY);                        // Cor cinzenta para os rótulos
        g.setFont(new Font("Monospaced", Font.PLAIN, 12));

        char[] letras = "ABCDEFGHIJ".toCharArray();    // Array com as letras A-J
        for (int col = 0; col < NUM_COLUNAS; col++) {
            // Calcula a posição X do rótulo (centrado na coluna)
            int x = padding + col * TAMANHO_CELULA + TAMANHO_CELULA / 2;
            int y = padding / 2 + 5;                   // Posição Y acima do grid

            String label = String.valueOf(letras[col]);
            FontMetrics fm = g.getFontMetrics();
            int labelX = x - fm.stringWidth(label) / 2;  // Centra o texto horizontalmente
            g.drawString(label, labelX, y);
        }
    }

    /**
     * Desenha os rótulos das linhas (1-10) à esquerda do tabuleiro
     */
    private void drawRowLabels(Graphics2D g) {
        g.setColor(Color.GRAY);
        g.setFont(new Font("Monospaced", Font.PLAIN, 12));

        for (int linha = 0; linha < NUM_LINHAS; linha++) {
            int x = padding / 2 - 15;                   // Posição X à esquerda do grid
            // Calcula a posição Y do rótulo (centrado na linha)
            int y = padding + linha * TAMANHO_CELULA + TAMANHO_CELULA / 2;

            String label = String.valueOf(linha + 1);  // Números de 1 a 10
            FontMetrics fm = g.getFontMetrics();
            int labelX = x - fm.stringWidth(label) / 2 + 15;  // Centra o texto horizontalmente
            g.drawString(label, labelX, y + fm.getAscent() / 2);
        }
    }

    /**
     * Desenha o grid (linhas horizontais e verticais) do tabuleiro
     */
    private void drawGrid(Graphics2D g) {
        g.setColor(Color.BLACK); // Cor preta para o grid
        g.setStroke(new BasicStroke(1.5f)); // Espessura das linhas

        // Desenha linhas horizontais
        for (int linha = 0; linha <= NUM_LINHAS; linha++) {
            int y = padding + linha * TAMANHO_CELULA;
            g.drawLine(padding, y, padding + NUM_COLUNAS * TAMANHO_CELULA, y);
        }

        // Desenha linhas verticais
        for (int col = 0; col <= NUM_COLUNAS; col++) {
            int x = padding + col * TAMANHO_CELULA;
            g.drawLine(x, padding, x, padding + NUM_LINHAS * TAMANHO_CELULA);
        }
    }

    /**
     * Trata o clique numa célula
     */
    private void handleCellClick(int mouseX, int mouseY) {
        // Verifica se o clique está dentro do grid
        if (mouseX < padding || mouseY < padding) {
            return;
        }

        // Calcula a coluna (0-9) e a linha (0-9)
        int col = (mouseX - padding) / TAMANHO_CELULA;
        int linha = (mouseY - padding) / TAMANHO_CELULA;

        // Verifica se está dentro dos limites
        if (col >= 0 && col < NUM_COLUNAS && linha >= 0 && linha < NUM_LINHAS) {
            // Converte para coordenada (A-J, 1-10)
            char colLetra = (char) ('A' + col);
            int linhaNum = linha + 1;

            String coordenada = String.valueOf(colLetra) + linhaNum;
            System.out.println("Clicou em: " + coordenada);
        }
    }
}