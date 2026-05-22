package ui;

import javax.swing.*;
import javax.swing.border.*;
import jogo.Tabuleiro;
import jogo.Navio;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Painel de posicionamento de navios antes do jogo começar.
 *
 * Permite:
 *   - Selecionar um navio (clique simples na lista)
 *   - Escolher orientação H/V (botão ou clique direito no tabuleiro)
 *   - Ver preview do navio ao mover o rato
 *   - Colocar o navio (clique no tabuleiro)
 *   - Anular o último navio colocado
 *   - Colocação aleatória
 *   - Limpar tudo
 *
 * O histórico de colocações (historicoColocacoes) é a fonte de verdade
 * para o anular — evita bugs com contadores negativos que surgiam
 * quando naviosNoTabuleiro usava o mesmo valor para navios do mesmo tipo.
 */
public class PainelPosicionamento extends JPanel {

    // Tipos de navios: tamanhos e quantidades por tipo
    private static final int[] TAMANHOS    = {1, 2, 3, 4, 5};
    private static final int[] QUANTIDADES = {4, 3, 2, 1, 1};
    private static final String[] NOMES    = {
            "Navio 1 cano", "Navio 2 canos", "Navio 3 canos",
            "Navio 4 canos", "Navio 5 canos"
    };
    private static final Color[] CORES_NAVIOS = {
            new Color(0xF4, 0xA4, 0x60),  // 1 cano — laranja
            new Color(0x3D, 0x6B, 0x8A),  // 2 canos — azul
            new Color(0x7A, 0x5C, 0x3E),  // 3 canos — castanho
            new Color(0x5D, 0xCA, 0xA5),  // 4 canos — verde
            new Color(0xC7, 0x56, 0x44)   // 5 canos — coral
    };

    // Componentes visuais
    private final PainelTabuleiro tabuleiro;
    private final JLabel labelOrientacao = new JLabel("→ HORIZONTAL");
    private final JLabel etiquetaProgresso = new JLabel();
    private final JProgressBar barra       = new JProgressBar();
    private final JButton botaoPronto      = Botoes.primario("Pronto");
    private final JLabel[] labelContadores = new JLabel[5];
    private JPanel[] painelNavios          = new JPanel[5];

    // Backend
    private Tabuleiro tabuleiroBackend;
    private int[][] naviosNoTabuleiro = new int[10][10]; // tipo+1 de cada célula (visual)

    // Contadores por tipo
    private final int[] colocados = {0, 0, 0, 0, 0};

    // Navio selecionado e orientação
    private int navioSelecionado = -1;
    private boolean horizontal   = true;

    /**
     * Histórico de colocações — cada entrada: [linha, coluna, tamanho, horizontal(1/0), tipo].
     * É a fonte de verdade para o botão Anular, evitando contadores negativos.
     */
    private final List<int[]> historicoColocacoes = new ArrayList<>();

    public PainelPosicionamento() {
        setLayout(new BorderLayout(16, 0));
        setBackground(Tema.PAPEL);
        setBorder(new EmptyBorder(16, 16, 16, 16));

        this.tabuleiro       = new PainelTabuleiro(true);
        this.tabuleiroBackend = new Tabuleiro();

        add(criarPainelFrota(),   BorderLayout.WEST);
        add(criarPainelCentral(), BorderLayout.CENTER);
        add(criarPainelEstado(),  BorderLayout.EAST);

        // Clique esquerdo no tabuleiro → coloca o navio selecionado
        tabuleiro.setListener((linha, coluna) -> {
            if (navioSelecionado >= 0) colocarNavio(linha, coluna);
        });

        // Clique direito no tabuleiro → alterna orientação
        tabuleiro.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) {
                if (e.getButton() == java.awt.event.MouseEvent.BUTTON3) {
                    alternarOrientacao();
                }
            }
        });

        // Preview do navio ao mover o rato
        tabuleiro.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent e) {
                if (navioSelecionado < 0) { tabuleiro.limparPreview(); return; }
                int[] rc = tabuleiro.pixelParaCelula(e.getX(), e.getY());
                if (rc == null) { tabuleiro.limparPreview(); return; }
                int tam = TAMANHOS[navioSelecionado];
                if (horizontal && rc[1] + tam <= 10)
                    tabuleiro.setPreview(rc[0], rc[1], tam, true);
                else if (!horizontal && rc[0] + tam <= 10)
                    tabuleiro.setPreview(rc[0], rc[1], tam, false);
                else
                    tabuleiro.limparPreview();
            }
        });

        atualizarProgresso();
    }

    // ── Painel esquerdo: lista de navios ──────────────────────────────

    private JPanel criarPainelFrota() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Tema.PAPEL);
        p.setPreferredSize(new Dimension(220, 0));

        JLabel titulo = new JLabel("Frota"); titulo.setFont(Tema.H2);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(titulo);

        JLabel sub = new JLabel("clique simples para selecionar");
        sub.setFont(Tema.MONO_SM); sub.setForeground(Tema.TINTA_2);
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
        // Clique simples para selecionar — mousePressed é mais responsivo que mouseClicked
        linha.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) {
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
        JLabel nome = new JLabel(NOMES[idx]); nome.setFont(Tema.UI); nome.setHorizontalAlignment(SwingConstants.RIGHT);
        labelContadores[idx] = new JLabel(colocados[idx] + "/" + QUANTIDADES[idx]);
        labelContadores[idx].setFont(Tema.MONO_SM); labelContadores[idx].setForeground(Tema.TINTA_2);
        labelContadores[idx].setHorizontalAlignment(SwingConstants.RIGHT);
        dir.add(nome); dir.add(labelContadores[idx]);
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
        p.add(Box.createVerticalStrut(8));

        // Label de orientação — atualiza quando se alterna H/V
        labelOrientacao.setFont(Tema.MONO_SM);
        labelOrientacao.setForeground(Tema.TINTA_2);
        labelOrientacao.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(labelOrientacao);
        p.add(Box.createVerticalStrut(8));

        JPanel acoes = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 8, 0));
        acoes.setBackground(Tema.PAPEL);
        acoes.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnOrientacao = Botoes.secundario("H ↔ V");
        JButton btnAnular     = Botoes.secundario("✕ Anular");
        JButton btnAleatorio  = Botoes.secundario("Aleatório");
        JButton btnLimpar     = Botoes.secundario("Limpar");

        // Alterna orientação — mesmo efeito que clique direito no tabuleiro
        btnOrientacao.addActionListener(e -> alternarOrientacao());
        btnAnular.addActionListener(e -> anularUltimoNavio());
        btnAleatorio.addActionListener(e -> colocarAleatorio());
        btnLimpar.addActionListener(e -> limparTabuleiro());

        acoes.add(btnOrientacao);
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

        JLabel titulo = new JLabel("Estado"); titulo.setFont(Tema.H2);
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
        JLabel l = new JLabel(texto); l.setFont(Tema.MONO_SM); l.setForeground(Tema.TINTA);
        pill.add(l);
        return pill;
    }

    // ── Lógica de seleção e colocação ─────────────────────────────────

    /** Alterna entre horizontal e vertical e atualiza o label. */
    private void alternarOrientacao() {
        horizontal = !horizontal;
        labelOrientacao.setText(horizontal ? "→ HORIZONTAL" : "↓ VERTICAL");
        tabuleiro.limparPreview(); // limpa preview para forçar redraw com nova orientação
    }

    private void selecionarNavio(int indice) {
        // Ignora se já não há navios deste tipo para colocar
        if (colocados[indice] >= QUANTIDADES[indice]) return;

        desselecionarAtual();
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

        // Atualiza o visual e o naviosNoTabuleiro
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

        // Regista no histórico para o anular funcionar corretamente
        historicoColocacoes.add(new int[]{linha, coluna, tamanho, horizontal ? 1 : 0, navioSelecionado});
        colocados[navioSelecionado]++;

        if (colocados[navioSelecionado] >= QUANTIDADES[navioSelecionado])
            SwingUtilities.invokeLater(this::desselecionarAtual);

        tabuleiro.limparPreview();
        atualizarProgresso();
    }

    /**
     * Remove o último navio colocado usando o histórico.
     * Evita o bug de contadores negativos que ocorria quando naviosNoTabuleiro
     * usava o mesmo valor para todos os navios do mesmo tipo.
     */
    private void anularUltimoNavio() {
        if (historicoColocacoes.isEmpty()) return;

        // Remove do histórico
        int[] ultimo = historicoColocacoes.remove(historicoColocacoes.size() - 1);
        int lin  = ultimo[0], col = ultimo[1], tam = ultimo[2];
        boolean eh = ultimo[3] == 1;
        int tipo = ultimo[4];

        // Limpa do visual e naviosNoTabuleiro
        if (eh)
            for (int c = col; c < col + tam && c < 10; c++) {
                tabuleiro.setEstado(lin, c, PainelTabuleiro.Estado.VAZIA);
                naviosNoTabuleiro[lin][c] = 0;
            }
        else
            for (int r = lin; r < lin + tam && r < 10; r++) {
                tabuleiro.setEstado(r, col, PainelTabuleiro.Estado.VAZIA);
                naviosNoTabuleiro[r][col] = 0;
            }

        // Decrementa com proteção contra negativos
        colocados[tipo] = Math.max(0, colocados[tipo] - 1);

        // Reconstrói o backend a partir do histórico — garante consistência total
        reconstruirBackend();
        atualizarProgresso();
    }

    /**
     * Reconstrói o tabuleiroBackend do zero a partir do histórico de colocações.
     * Chamado após anular ou limpar.
     */
    private void reconstruirBackend() {
        tabuleiroBackend = new Tabuleiro();
        for (int[] p : historicoColocacoes) {
            Navio n = new Navio(p[2]); // tamanho
            tabuleiroBackend.colocarNavio(n, p[0], p[1], p[3] == 1);
        }
    }

    /**
     * Coloca todos os navios aleatoriamente.
     * Usa um loop externo de tentativas para evitar recursão infinita.
     */
    private void colocarAleatorio() {
        int maxTentativas = 100;

        for (int tentativa = 0; tentativa < maxTentativas; tentativa++) {
            limparTabuleiro();
            boolean sucesso = true;

            for (int tipo = 0; tipo < TAMANHOS.length && sucesso; tipo++) {
                int tamanho   = TAMANHOS[tipo];
                int quantidade = QUANTIDADES[tipo];

                for (int i = 0; i < quantidade && sucesso; i++) {
                    boolean colocado = false;
                    int tentativasNavio = 0;

                    while (!colocado && tentativasNavio < 200) {
                        int lin  = (int)(Math.random() * 10);
                        int col  = (int)(Math.random() * 10);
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

                            // Regista no histórico para o anular funcionar após colocação aleatória
                            historicoColocacoes.add(new int[]{lin, col, tamanho, h ? 1 : 0, tipo});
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

    private void limparTabuleiro() {
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++) {
                tabuleiro.setEstado(r, c, PainelTabuleiro.Estado.VAZIA);
                naviosNoTabuleiro[r][c] = 0;
            }
        for (int i = 0; i < colocados.length; i++) colocados[i] = 0;
        historicoColocacoes.clear(); // reset do histórico
        desselecionarAtual();
        tabuleiro.limparPreview();
        tabuleiroBackend = new Tabuleiro();
        atualizarProgresso();
    }

    private void atualizarProgresso() {
        int total = 0; for (int q : QUANTIDADES) total += q;
        int feitos = 0; for (int c : colocados) feitos += c;
        etiquetaProgresso.setText(feitos + " / " + total + " colocados");
        barra.setMaximum(total); barra.setValue(feitos);
        botaoPronto.setEnabled(feitos == total);
        for (int i = 0; i < labelContadores.length; i++)
            labelContadores[i].setText(colocados[i] + "/" + QUANTIDADES[i]);
    }

    public PainelTabuleiro getTabuleiro()      { return tabuleiro; }
    public Tabuleiro getTabuleiroBackend()     { return tabuleiroBackend; }
    public JButton getBotaoPronto()            { return botaoPronto; }
}