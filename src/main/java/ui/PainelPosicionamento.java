package ui;

import javax.swing.*;
import javax.swing.border.*;

import jogo.Tabuleiro;
import jogo.Navio;

import java.awt.*;

public class PainelPosicionamento extends JPanel {

    private static final int[] TAMANHOS = {1, 2, 3, 4, 5};
    private static final int[] QUANTIDADES = {4, 3, 2, 1, 1};
    private static final String[] NOMES = {
            "Navio 1 cano", "Navio 2 canos", "Navio 3 canos",
            "Navio 4 canos", "Navio 5 canos"
    };
    private static final Color[] CORES_NAVIOS = {
            new Color(0xF4, 0xA4, 0x60),  // 1 cano - laranja
            new Color(0x3D, 0x6B, 0x8A),  // 2 canos - azul
            new Color(0x7A, 0x5C, 0x3E),  // 3 canos - castanho
            new Color(0x5D, 0xCA, 0xA5),  // 4 canos - verde
            new Color(0xC7, 0x56, 0x44)   // 5 canos - coral
    };

    private final PainelTabuleiro tabuleiro;
    private Tabuleiro tabuleiroBackend;
    private int[][] naviosNoTabuleiro = new int[10][10];
    private final int[] colocados = {0, 0, 0, 0, 0};

    private final JLabel etiquetaProgresso = new JLabel();
    private final JProgressBar barra = new JProgressBar();
    private final JButton botaoPronto = Botoes.primario("Pronto");
    private final JLabel[] labelContadores = new JLabel[5];
    private JPanel[] painelNavios = new JPanel[5];

    private int navioSelecionado = -1;
    private boolean horizontal = true;
    private int dragStartLinha = -1, dragStartColuna = -1;

    public PainelPosicionamento() {
        setLayout(new BorderLayout(16, 0));
        setBackground(Tema.PAPEL);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        this.tabuleiro = new PainelTabuleiro(true);
        this.tabuleiroBackend = new Tabuleiro();

        add(criarPainelFrota(), BorderLayout.WEST);
        add(criarPainelCentral(), BorderLayout.CENTER);
        add(criarPainelEstado(), BorderLayout.EAST);

        // Clique no tabuleiro → coloca navio selecionado
        tabuleiro.setListener((linha, coluna) -> {
            if (navioSelecionado >= 0) colocarNavio(linha, coluna);
        });

        // Preview ao mover o rato
        tabuleiro.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                if (navioSelecionado < 0) {
                    tabuleiro.limparPreview();
                    return;
                }
                int[] rc = tabuleiro.pixelParaCelula(e.getX(), e.getY());
                if (rc == null) {
                    tabuleiro.limparPreview();
                    return;
                }
                int tam = TAMANHOS[navioSelecionado];
                if (horizontal && rc[1] + tam <= 10)
                    tabuleiro.setPreview(rc[0], rc[1], tam, true);
                else if (!horizontal && rc[0] + tam <= 10)
                    tabuleiro.setPreview(rc[0], rc[1], tam, false);
                else
                    tabuleiro.limparPreview();
            }
        });

        // Drag para escolher orientação
        tabuleiro.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseDragged(java.awt.event.MouseEvent e) {
                if (navioSelecionado < 0) return;
                int[] rc = tabuleiro.pixelParaCelula(e.getX(), e.getY());
                if (rc == null) return;
                if (dragStartLinha == -1) {
                    dragStartLinha = rc[0];
                    dragStartColuna = rc[1];
                }
                int dL = rc[0] - dragStartLinha, dC = rc[1] - dragStartColuna;
                if (Math.abs(dC) > Math.abs(dL)) horizontal = true;
                else if (Math.abs(dL) > Math.abs(dC)) horizontal = false;
                int tam = Math.min(TAMANHOS[navioSelecionado], Math.max(1, horizontal ? Math.abs(dC) + 1 : Math.abs(dL) + 1));
                int pL = horizontal ? dragStartLinha : Math.min(dragStartLinha, 10 - tam);
                int pC = horizontal ? Math.min(dragStartColuna, 10 - tam) : dragStartColuna;
                tabuleiro.setPreview(pL, pC, tam, horizontal);
            }
        });

        tabuleiro.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseReleased(java.awt.event.MouseEvent e) {
                dragStartLinha = -1;
                dragStartColuna = -1;
            }
        });

        atualizarProgresso();
    }

    // ── Painel esquerdo: lista de navios ───────────────────────────────
    private JPanel criarPainelFrota() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Tema.PAPEL);
        p.setPreferredSize(new Dimension(220, 0));

        JLabel titulo = new JLabel("Frota");
        titulo.setFont(Tema.H2);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(titulo);

        JLabel sub = new JLabel("clica num navio depois no tabuleiro");
        sub.setFont(Tema.MONO_SM);
        sub.setForeground(Tema.TINTA_2);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(sub);
        p.add(Box.createVerticalStrut(10));

        for (int i = 0; i < TAMANHOS.length; i++) {
            p.add(criarLinhaNavio(i));
            p.add(Box.createVerticalStrut(6));
        }
        p.add(Box.createVerticalGlue());

        etiquetaProgresso.setFont(Tema.MONO_SM);
        etiquetaProgresso.setForeground(Tema.TINTA_2);
        etiquetaProgresso.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(etiquetaProgresso);

        barra.setBorderPainted(false);
        barra.setBackground(Tema.PAPEL_2);
        barra.setForeground(Tema.ACENTO);
        barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, 6));
        barra.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(barra);
        return p;
    }

    private JComponent criarLinhaNavio(int idx) {
        JPanel linha = new JPanel(new BorderLayout(8, 0));
        linha.setBackground(Tema.PAPEL);
        linha.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Tema.TINTA, 1.5f, 3, 3, false),
                new EmptyBorder(6, 8, 6, 8)));
        linha.setAlignmentX(Component.LEFT_ALIGNMENT);
        linha.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        painelNavios[idx] = linha;

        final int i = idx;
        linha.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                selecionarNavio(i);
            }
        });
        linha.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel rep = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 2, 0));
        rep.setOpaque(false);
        for (int k = 0; k < TAMANHOS[idx]; k++) {
            JPanel c = new JPanel();
            c.setBackground(CORES_NAVIOS[idx]);
            c.setPreferredSize(new Dimension(10, 10));
            rep.add(c);
        }
        linha.add(rep, BorderLayout.WEST);

        JPanel dir = new JPanel(new GridLayout(2, 1));
        dir.setOpaque(false);
        JLabel nome = new JLabel(NOMES[idx]);
        nome.setFont(Tema.UI);
        nome.setHorizontalAlignment(SwingConstants.RIGHT);
        labelContadores[idx] = new JLabel(colocados[idx] + "/" + QUANTIDADES[idx]);
        labelContadores[idx].setFont(Tema.MONO_SM);
        labelContadores[idx].setForeground(Tema.TINTA_2);
        labelContadores[idx].setHorizontalAlignment(SwingConstants.RIGHT);
        dir.add(nome);
        dir.add(labelContadores[idx]);
        linha.add(dir, BorderLayout.EAST);
        return linha;
    }

    // ── Painel central: tabuleiro + botões ────────────────────────────
    private JPanel criarPainelCentral() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Tema.PAPEL);

        tabuleiro.setAlignmentX(Component.CENTER_ALIGNMENT);
        tabuleiro.setCoresNavios(CORES_NAVIOS, naviosNoTabuleiro);
        p.add(Box.createVerticalGlue());
        p.add(tabuleiro);
        p.add(Box.createVerticalStrut(12));

        JPanel acoes = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 8, 0));
        acoes.setBackground(Tema.PAPEL);
        acoes.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnAnular = Botoes.secundario("✕ Anular");
        JButton btnAleatorio = Botoes.secundario("Aleatório");
        JButton btnLimpar = Botoes.secundario("Limpar");

        btnAnular.addActionListener(e -> anularUltimoNavio());
        btnAleatorio.addActionListener(e -> colocarAleatorio());
        btnLimpar.addActionListener(e -> limparTabuleiro());

        acoes.add(btnAnular);
        acoes.add(btnAleatorio);
        acoes.add(btnLimpar);
        p.add(acoes);
        p.add(Box.createVerticalGlue());
        return p;
    }

    // ── Painel direito: estado + botão Pronto ─────────────────────────
    private JPanel criarPainelEstado() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Tema.PAPEL);
        p.setPreferredSize(new Dimension(180, 0));

        JLabel titulo = new JLabel("Estado");
        titulo.setFont(Tema.H2);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(titulo);
        p.add(Box.createVerticalStrut(10));
        p.add(criarPill("oponente pronto", true));
        p.add(Box.createVerticalStrut(6));
        p.add(criarPill("tu — em curso", false));
        p.add(Box.createVerticalGlue());

        botaoPronto.setAlignmentX(Component.LEFT_ALIGNMENT);
        botaoPronto.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        botaoPronto.setEnabled(false);
        p.add(botaoPronto);
        return p;
    }

    private JComponent criarPill(String texto, boolean ligado) {
        JPanel pill = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        pill.setBackground(Tema.PAPEL);
        pill.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Tema.TINTA, 1, true), new EmptyBorder(2, 8, 2, 10)));
        pill.setAlignmentX(Component.LEFT_ALIGNMENT);
        pill.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JPanel dot = new JPanel();
        dot.setPreferredSize(new Dimension(8, 8));
        dot.setBackground(ligado ? Tema.ACENTO : Tema.TINTA);
        pill.add(dot);
        JLabel l = new JLabel(texto);
        l.setFont(Tema.MONO_SM);
        l.setForeground(Tema.TINTA);
        pill.add(l);
        return pill;
    }

    // ── Lógica de seleção e colocação ─────────────────────────────────

    private void selecionarNavio(int indice) {
        if (colocados[indice] >= QUANTIDADES[indice]) return;
        if (navioSelecionado >= 0) desselecionarAtual();
        navioSelecionado = indice;
        painelNavios[indice].setBackground(Tema.PAPEL_2);
        painelNavios[indice].setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Tema.ACENTO, 2), new EmptyBorder(6, 8, 6, 8)));
    }

    private void desselecionarAtual() {
        if (navioSelecionado < 0) return;
        painelNavios[navioSelecionado].setBackground(Tema.PAPEL);
        painelNavios[navioSelecionado].setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Tema.TINTA, 1.5f, 3, 3, false),
                new EmptyBorder(6, 8, 6, 8)));
        navioSelecionado = -1;
    }

    private void colocarNavio(int linha, int coluna) {
        if (navioSelecionado < 0) return;
        int tamanho = TAMANHOS[navioSelecionado];

        if (horizontal && coluna + tamanho > 10) return;
        if (!horizontal && linha + tamanho > 10) return;

        Navio navio = new Navio(tamanho);
        if (!tabuleiroBackend.colocarNavio(navio, linha, coluna, horizontal)) return;

        if (horizontal)
            for (int c = coluna; c < coluna + tamanho; c++) {
                tabuleiro.setEstado(linha, c, PainelTabuleiro.Estado.NAVIO);
                naviosNoTabuleiro[linha][c] = navioSelecionado + 1;
            }
        else
            for (int r = linha; r < linha + tamanho; r++) {
                tabuleiro.setEstado(r, coluna, PainelTabuleiro.Estado.NAVIO);
                naviosNoTabuleiro[r][coluna] = navioSelecionado + 1;
            }

        colocados[navioSelecionado]++;
        if (colocados[navioSelecionado] >= QUANTIDADES[navioSelecionado]) {
            SwingUtilities.invokeLater(this::desselecionarAtual);
        }
        tabuleiro.limparPreview();
        atualizarProgresso();
    }

    /**
     * Coloca todos os navios aleatoriamente — sem recursão.
     */
    private void colocarAleatorio() {
        int maxTentativas = 100;

        for (int tentativa = 0; tentativa < maxTentativas; tentativa++) {
            limparTabuleiro(); // reset visual + backend
            boolean sucesso = true;

            for (int tipo = 0; tipo < TAMANHOS.length && sucesso; tipo++) {
                int tamanho = TAMANHOS[tipo];
                int quantidade = QUANTIDADES[tipo];

                for (int i = 0; i < quantidade && sucesso; i++) {
                    boolean colocado = false;
                    int tentativasNavio = 0;

                    while (!colocado && tentativasNavio < 200) {
                        int lin = (int) (Math.random() * 10);
                        int col = (int) (Math.random() * 10);
                        boolean h = Math.random() < 0.5;

                        Navio navio = new Navio(tamanho);
                        if (tabuleiroBackend.colocarNavio(navio, lin, col, h)) {
                            if (h)
                                for (int c = col; c < col + tamanho; c++) {
                                    tabuleiro.setEstado(lin, c, PainelTabuleiro.Estado.NAVIO);
                                    naviosNoTabuleiro[lin][c] = tipo + 1;
                                }
                            else
                                for (int r = lin; r < lin + tamanho; r++) {
                                    tabuleiro.setEstado(r, col, PainelTabuleiro.Estado.NAVIO);
                                    naviosNoTabuleiro[r][col] = tipo + 1;
                                }
                            colocados[tipo]++;
                            colocado = true;
                        }
                        tentativasNavio++;
                    }

                    if (!colocado) sucesso = false;
                }
            }

            if (sucesso) {
                atualizarProgresso();
                System.out.println("Colocação aleatória concluída!");
                return;
            }
        }

        System.err.println("Não foi possível colocar navios após " + maxTentativas + " tentativas.");
    }

    private void anularUltimoNavio() {
        int ultimoTipo = -1, ultimaLinha = -1, ultimaColuna = -1;
        for (int r = 9; r >= 0 && ultimoTipo == -1; r--)
            for (int c = 9; c >= 0 && ultimoTipo == -1; c--)
                if (naviosNoTabuleiro[r][c] > 0) {
                    ultimoTipo = naviosNoTabuleiro[r][c] - 1;
                    ultimaLinha = r;
                    ultimaColuna = c;
                }

        if (ultimoTipo < 0) return;

        int tamanho = TAMANHOS[ultimoTipo];
        int val = ultimoTipo + 1;
        boolean h = (ultimaColuna + 1 < 10 && naviosNoTabuleiro[ultimaLinha][ultimaColuna + 1] == val)
                || (ultimaColuna > 0 && naviosNoTabuleiro[ultimaLinha][ultimaColuna - 1] == val);

        int iC = ultimaColuna, iR = ultimaLinha;
        if (h) {
            while (iC > 0 && naviosNoTabuleiro[iR][iC - 1] == val) iC--;
        } else {
            while (iR > 0 && naviosNoTabuleiro[iR - 1][iC] == val) iR--;
        }

        if (h)
            for (int c = iC; c < iC + tamanho && c < 10; c++)
                if (naviosNoTabuleiro[iR][c] == val) {
                    tabuleiro.setEstado(iR, c, PainelTabuleiro.Estado.VAZIA);
                    naviosNoTabuleiro[iR][c] = 0;
                } else
                    for (int r = iR; r < iR + tamanho && r < 10; r++)
                        if (naviosNoTabuleiro[r][iC] == val) {
                            tabuleiro.setEstado(r, iC, PainelTabuleiro.Estado.VAZIA);
                            naviosNoTabuleiro[r][iC] = 0;
                        }

        colocados[ultimoTipo]--;

        // Reconstrói o backend a partir do estado visual
        tabuleiroBackend = new Tabuleiro();
        // Recoloca todos os navios ainda visíveis
        boolean[][] processado = new boolean[10][10];
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++) {
                if (naviosNoTabuleiro[r][c] > 0 && !processado[r][c]) {
                    int t = naviosNoTabuleiro[r][c] - 1;
                    int tam = TAMANHOS[t];
                    boolean eh = (c + 1 < 10 && naviosNoTabuleiro[r][c + 1] == naviosNoTabuleiro[r][c]);
                    // Encontra início
                    int sC = c, sR = r;
                    if (eh) {
                        while (sC > 0 && naviosNoTabuleiro[r][sC - 1] == naviosNoTabuleiro[r][c]) sC--;
                    } else {
                        while (sR > 0 && naviosNoTabuleiro[sR - 1][c] == naviosNoTabuleiro[r][c]) sR--;
                    }
                    if ((eh && c == sC) || (!eh && r == sR)) {
                        Navio n = new Navio(tam);
                        tabuleiroBackend.colocarNavio(n, sR, sC, eh);
                    }
                    // Marca células do navio como processadas
                    if (eh) for (int cc = sC; cc < sC + tam && cc < 10; cc++) processado[r][cc] = true;
                    else for (int rr = sR; rr < sR + tam && rr < 10; rr++) processado[rr][c] = true;
                }
            }

        atualizarProgresso();
    }

    private void limparTabuleiro() {
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++) {
                tabuleiro.setEstado(r, c, PainelTabuleiro.Estado.VAZIA);
                naviosNoTabuleiro[r][c] = 0;
            }
        for (int i = 0; i < colocados.length; i++) colocados[i] = 0;
        desselecionarAtual();
        tabuleiro.limparPreview();
        tabuleiroBackend = new Tabuleiro();
        atualizarProgresso();
    }

    private void atualizarProgresso() {
        int total = 0;
        for (int q : QUANTIDADES) total += q;
        int feitos = 0;
        for (int c : colocados) feitos += c;
        etiquetaProgresso.setText(feitos + " / " + total + " colocados");
        barra.setMaximum(total);
        barra.setValue(feitos);
        botaoPronto.setEnabled(feitos == total);
        for (int i = 0; i < labelContadores.length; i++)
            labelContadores[i].setText(colocados[i] + "/" + QUANTIDADES[i]);
    }

    public PainelTabuleiro getTabuleiro() {
        return tabuleiro;
    }

    public Tabuleiro getTabuleiroBackend() {
        return tabuleiroBackend;
    }

    public JButton getBotaoPronto() {
        return botaoPronto;
    }
}