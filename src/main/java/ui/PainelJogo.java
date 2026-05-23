package ui;

import javax.swing.*;
import javax.swing.border.*;

import rede.GameClient;

import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

/**
 * Painel principal do jogo.
 * <p>
 * Mostra dois tabuleiros 10×10 lado a lado:
 * - esquerdo: os navios do jogador e os tiros recebidos
 * - direito:  o tabuleiro do adversário com os tiros efetuados
 * <p>
 * Rodapé com 3 botões: Guardar | Render-se | Sair ▼
 * - Render-se desaparece no fim do jogo
 * - Sair ▼ mostra submenu durante o jogo, sai diretamente no fim
 * <p>
 * O histórico usa BorderLayout no rodapé para nunca sobrepor os botões.
 */
public class PainelJogo extends JPanel {

    // ── Tabuleiros ────────────────────────────────────────────────────
    private final PainelTabuleiro tabuleiroJogador;
    private final PainelTabuleiro tabuleiroAdversario;

    // ── Header ────────────────────────────────────────────────────────
    private final JLabel labelNomeJogador = new JLabel();
    private final JLabel labelNomeAdversario = new JLabel();
    private final JLabel labelTurno = new JLabel();

    // ── Indicador de tiros ────────────────────────────────────────────
    private final JPanel[] quadradosTiros = new JPanel[3];
    private final JLabel labelRonda = new JLabel("RONDA 1");
    private int jogadorDoTurnoAtual = -1;

    // ── Rodapé ────────────────────────────────────────────────────────
    private final JLabel labelHistorico = new JLabel();
    private final JButton botaoGravar = Botoes.ghost("Guardar");
    private final JButton botaoRender = Botoes.ghost("Render-se");
    private final JButton botaoSair = Botoes.ghost("Sair ▼");

    // ── Estado ────────────────────────────────────────────────────────
    private GameClient cliente;
    private int tirosNoTurnoAtual = 0;
    private int ronda = 1;
    private boolean jogoTerminado = false;
    private java.util.List<String> historico = new ArrayList<>();

    // ── Contexto para saves ───────────────────────────────────────────
    private final String ip;
    private final int porta;
    private final String nome;
    private final JanelaPrincipal janela;

    public PainelJogo(GameClient cliente, String ip, int porta, String nome, JanelaPrincipal janela) {
        this.cliente = cliente;
        this.ip = ip;
        this.porta = porta;
        this.nome = nome;
        this.janela = janela;

        cliente.setListener(new GameClient.ClientListener() {

            @Override
            public void aoConectar(int n) {
            }

            @Override
            public void aoReceberNomeAdversario(String n) {
                SwingUtilities.invokeLater(() -> labelNomeAdversario.setText(n));
            }

            @Override
            public void aoReceberMapaNavios(int[][] mapa) {
                SwingUtilities.invokeLater(() -> {
                    // Cores por ID (índice = ID - 1)
                    Color[] cores = new Color[11];
                    cores[0] = new Color(0xC7, 0x56, 0x44); // ID1  5 canos coral
                    cores[1] = new Color(0x5D, 0xCA, 0xA5); // ID2  4 canos verde
                    cores[2] = new Color(0x7A, 0x5C, 0x3E); // ID3  3 canos castanho
                    cores[3] = new Color(0x7A, 0x5C, 0x3E); // ID4
                    cores[4] = new Color(0x3D, 0x6B, 0x8A); // ID5  2 canos azul
                    cores[5] = new Color(0x3D, 0x6B, 0x8A); // ID6
                    cores[6] = new Color(0x3D, 0x6B, 0x8A); // ID7
                    cores[7] = new Color(0xF4, 0xA4, 0x60); // ID8  1 cano laranja
                    cores[8] = new Color(0xF4, 0xA4, 0x60); // ID9
                    cores[9] = new Color(0xF4, 0xA4, 0x60); // ID10
                    cores[10] = new Color(0xF4, 0xA4, 0x60); // ID11
                    if (tabuleiroJogador != null) {
                        tabuleiroJogador.setCoresNavios(cores, mapa);
                        for (int r = 0; r < 10; r++)
                            for (int c = 0; c < 10; c++)
                                if (mapa[r][c] > 0)
                                    tabuleiroJogador.setEstado(r, c, PainelTabuleiro.Estado.NAVIO);
                    }
                });
            }

            @Override
            public void aoReceberTiro(String coord, String resultado, int atirador) {
                historico.add(coord + " → " + resultado);
                atualizarTabuleiros(coord, resultado, atirador);
                atualizarHistorico();
            }

            // Os quadrados só resetam quando muda o jogador ativo, não a cada TURNO:
            @Override
            public void aoMudarTurno(int n, int r) {
                SwingUtilities.invokeLater(() -> {
                    if (n != jogadorDoTurnoAtual) {
                        tirosNoTurnoAtual = 0;
                        jogadorDoTurnoAtual = n;
                    }
                    if (r > 0) ronda = r;
                    atualizarTiros();
                    if (n == cliente.getNumeroJogador()) {
                        labelTurno.setText("É A TUA VEZ");
                        labelTurno.setOpaque(true);
                        labelTurno.setBackground(Tema.ACENTO);
                        labelTurno.setForeground(Color.WHITE);
                    } else {
                        labelTurno.setText("oponente");
                        labelTurno.setOpaque(false);
                        labelTurno.setForeground(Tema.TINTA_2);
                    }
                });
            }

            // Jogo terminou — esconde Render-se, muda Sair ▼ para Sair
            @Override
            public void aoTerminarJogo(int vencedor) {
                SwingUtilities.invokeLater(() -> {
                    jogoTerminado = true;
                    botaoRender.setVisible(false);
                    botaoSair.setText("Sair");
                    if (vencedor == cliente.getNumeroJogador()) {
                        labelTurno.setText("VENCESTE!");
                        labelTurno.setBackground(new Color(0x4CAF50));
                    } else {
                        labelTurno.setText("PERDESTE!");
                        labelTurno.setBackground(new Color(0xF44336));
                    }
                    labelTurno.setOpaque(true);
                    labelTurno.setForeground(Color.WHITE);
                });
            }

            @Override
            public void aoErro(String msg) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(PainelJogo.this, msg, "Erro", JOptionPane.ERROR_MESSAGE));
            }

            @Override
            public void aoJogoGuardado(String gameId, String turnoLabel, String nomeOponente) {
                String data = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm"));
                GestorSavesCliente.guardarEntrada(gameId, nomeOponente, turnoLabel, data, ip, porta, nome);
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(PainelJogo.this,
                                "Jogo guardado!\nID: " + gameId,
                                "Guardado", JOptionPane.INFORMATION_MESSAGE));
            }

            @Override
            public void aoAguardarOponente() {
                SwingUtilities.invokeLater(() -> {
                    labelTurno.setText("À espera do oponente...");
                    labelTurno.setOpaque(false);
                    labelTurno.setForeground(Tema.TINTA_2);
                });
            }

            @Override
            public void aoRestaurarRonda(int r, int tiros) {
                SwingUtilities.invokeLater(() -> {
                    ronda = r;
                    tirosNoTurnoAtual = tiros;
                    atualizarTiros();
                });
            }

            @Override
            public void aoEstadoAdversario(int[][] estado) {
                SwingUtilities.invokeLater(() -> {
                    for (int r = 0; r < 10; r++)
                        for (int c = 0; c < 10; c++) {
                            if (estado[r][c] == -1)
                                tabuleiroAdversario.setEstado(r, c, PainelTabuleiro.Estado.AGUA);
                            else if (estado[r][c] == -2)
                                tabuleiroAdversario.setEstado(r, c, PainelTabuleiro.Estado.ACERTO);
                        }
                });
            }

            @Override
            public void aoEstadoProprio(int[][] estado) {
                SwingUtilities.invokeLater(() -> {
                    for (int r = 0; r < 10; r++)
                        for (int c = 0; c < 10; c++) {
                            if (estado[r][c] == -1)
                                tabuleiroJogador.setEstado(r, c, PainelTabuleiro.Estado.AGUA);
                            else if (estado[r][c] == -2)
                                tabuleiroJogador.setEstado(r, c, PainelTabuleiro.Estado.ACERTO);
                        }
                });
            }
        });

        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.PAPEL);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        add(criarHeader(), BorderLayout.NORTH);

        this.tabuleiroJogador = new PainelTabuleiro(true);
        this.tabuleiroAdversario = new PainelTabuleiro(false);

        JPanel painelTabs = new JPanel(new GridLayout(1, 2, 40, 0));
        painelTabs.setBackground(Tema.PAPEL);

        JPanel esq = new JPanel(new BorderLayout(0, 8));
        esq.setBackground(Tema.PAPEL);
        JLabel te = new JLabel("Os teus navios");
        te.setFont(Tema.H2);
        esq.add(te, BorderLayout.NORTH);
        esq.add(tabuleiroJogador, BorderLayout.CENTER);

        JPanel dir = new JPanel(new BorderLayout(0, 8));
        dir.setBackground(Tema.PAPEL);
        JLabel td = new JLabel("Ataca!");
        td.setFont(Tema.H2);
        td.setForeground(Tema.ACENTO);
        dir.add(td, BorderLayout.NORTH);
        dir.add(tabuleiroAdversario, BorderLayout.CENTER);

        painelTabs.add(esq);
        painelTabs.add(dir);
        add(painelTabs, BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);

        labelNomeJogador.setText(nome);

        tabuleiroAdversario.setListener((linha, coluna) -> {
            char col = (char) ('A' + coluna);
            enviarTiro(col + String.valueOf(linha + 1));
        });
    }

    // ── Header ────────────────────────────────────────────────────────

    private JPanel criarHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Tema.PAPEL);
        header.setBorder(new BottomBorder(1, Tema.MUTE));
        header.setPreferredSize(new Dimension(0, 80));

        JPanel esq = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
        esq.setBackground(Tema.PAPEL);
        JPanel dot1 = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Tema.ACENTO);
                g2.fillOval(0, 0, 20, 20);
            }
        };
        dot1.setPreferredSize(new Dimension(20, 20));
        dot1.setBackground(Tema.PAPEL);
        JPanel nj = new JPanel(new GridLayout(2, 1, 0, 2));
        nj.setBackground(Tema.PAPEL);
        labelNomeJogador.setFont(Tema.H2);
        JLabel sj = new JLabel("tu");
        sj.setFont(Tema.MONO_SM);
        sj.setForeground(Tema.TINTA_2);
        nj.add(labelNomeJogador);
        nj.add(sj);
        esq.add(dot1);
        esq.add(nj);

        JPanel centro = new JPanel(new GridLayout(2, 1, 0, 4));
        centro.setBackground(Tema.PAPEL);
        labelTurno.setFont(Tema.H2);
        labelTurno.setText("À espera...");
        labelTurno.setHorizontalAlignment(SwingConstants.CENTER);
        labelTurno.setBorder(new EmptyBorder(4, 12, 4, 12));

        JPanel painelTiros = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        painelTiros.setBackground(Tema.PAPEL);
        for (int i = 0; i < 3; i++) {
            quadradosTiros[i] = new JPanel();
            quadradosTiros[i].setPreferredSize(new Dimension(18, 18));
            quadradosTiros[i].setBackground(Tema.PAPEL_2);
            quadradosTiros[i].setBorder(BorderFactory.createLineBorder(Tema.TINTA, 1));
            painelTiros.add(quadradosTiros[i]);
        }
        painelTiros.add(Box.createHorizontalStrut(8));
        labelRonda.setFont(Tema.MONO_SM);
        labelRonda.setForeground(Tema.TINTA_2);
        painelTiros.add(labelRonda);
        centro.add(labelTurno);
        centro.add(painelTiros);

        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 16, 12));
        dir.setBackground(Tema.PAPEL);
        JPanel na = new JPanel(new GridLayout(2, 1, 0, 2));
        na.setBackground(Tema.PAPEL);
        labelNomeAdversario.setFont(Tema.H2);
        labelNomeAdversario.setText("Oponente");
        labelNomeAdversario.setHorizontalAlignment(SwingConstants.RIGHT);
        JLabel sa = new JLabel("oponente");
        sa.setFont(Tema.MONO_SM);
        sa.setForeground(Tema.TINTA_2);
        sa.setHorizontalAlignment(SwingConstants.RIGHT);
        na.add(labelNomeAdversario);
        na.add(sa);
        JPanel dot2 = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(200, 200, 200));
                g2.drawOval(0, 0, 19, 19);
            }
        };
        dot2.setPreferredSize(new Dimension(20, 20));
        dot2.setBackground(Tema.PAPEL);
        dir.add(na);
        dir.add(dot2);

        header.add(esq, BorderLayout.WEST);
        header.add(centro, BorderLayout.CENTER);
        header.add(dir, BorderLayout.EAST);
        return header;
    }

    // ── Rodapé ────────────────────────────────────────────────────────

    /**
     * Rodapé com BorderLayout para evitar sobreposição do histórico com os botões.
     * O label LOG + histórico fica à esquerda (CENTER — cresce mas não empurra).
     * Os botões ficam à direita (EAST — tamanho fixo, nunca deslocados).
     */
    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout(16, 0));
        rodape.setBackground(Tema.PAPEL);
        rodape.setBorder(new TopBorder(1, Tema.MUTE));
        rodape.setPreferredSize(new Dimension(0, 60));

        // Esquerda: LOG + histórico em BorderLayout — o histórico cresce para o centro
        // mas nunca ultrapassa o painel dos botões
        JPanel esq = new JPanel(new BorderLayout(6, 0));
        esq.setBackground(Tema.PAPEL);
        esq.setBorder(new EmptyBorder(0, 0, 0, 8));

        JLabel lLog = new JLabel("LOG");
        lLog.setFont(Tema.MONO_SM);
        lLog.setForeground(Tema.TINTA_2);

        labelHistorico.setFont(Tema.MONO);
        labelHistorico.setForeground(Tema.TINTA);

        esq.add(lLog, BorderLayout.WEST);
        esq.add(labelHistorico, BorderLayout.CENTER); // ocupa o espaço disponível

        // Direita: botões com tamanho fixo — nunca são deslocados pelo histórico
        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        dir.setBackground(Tema.PAPEL);
        botaoGravar.setPreferredSize(new Dimension(100, 32));
        botaoRender.setPreferredSize(new Dimension(110, 32));
        botaoSair.setPreferredSize(new Dimension(80, 32));
        dir.add(botaoGravar);
        dir.add(botaoRender);
        dir.add(botaoSair);

        // Envolve esq num painel com padding vertical para centrar verticalmente
        JPanel esqWrap = new JPanel(new BorderLayout());
        esqWrap.setBackground(Tema.PAPEL);
        esqWrap.setBorder(new EmptyBorder(14, 0, 14, 0));
        esqWrap.add(esq, BorderLayout.CENTER);

        JPanel dirWrap = new JPanel(new BorderLayout());
        dirWrap.setBackground(Tema.PAPEL);
        dirWrap.setBorder(new EmptyBorder(12, 0, 12, 0));
        dirWrap.add(dir, BorderLayout.CENTER);

        rodape.add(esqWrap, BorderLayout.CENTER);
        rodape.add(dirWrap, BorderLayout.EAST);
        return rodape;
    }

    // ── Lógica ────────────────────────────────────────────────────────

    private void enviarTiro(String coord) {
        cliente.enviarTiro(coord);
    }

    /**
     * Atualiza o tabuleiro correto após receber um tiro.
     * Tudo em invokeLater para evitar race condition com aoMudarTurno.
     */
    private void atualizarTabuleiros(String coord, String resultado, int atirador) {
        if (coord.length() < 2) return;
        int col = coord.charAt(0) - 'A';
        int lin;
        try {
            lin = Integer.parseInt(coord.substring(1)) - 1;
        } catch (NumberFormatException e) {
            return;
        }
        if (lin < 0 || lin >= 10 || col < 0 || col >= 10) return;

        PainelTabuleiro.Estado estado;
        if (resultado.contains("Água")) estado = PainelTabuleiro.Estado.AGUA;
        else if (resultado.contains("Afundou")) estado = PainelTabuleiro.Estado.AFUNDADO;
        else if (resultado.contains("Acertou")) estado = PainelTabuleiro.Estado.ACERTO;
        else return;

        SwingUtilities.invokeLater(() -> {
            if (atirador == cliente.getNumeroJogador())
                tabuleiroAdversario.setEstado(lin, col, estado);
            else
                tabuleiroJogador.setEstado(lin, col, estado);
            tirosNoTurnoAtual++;
            atualizarTiros();
        });
    }

    /**
     * Chamado sempre a partir do EDT — sem invokeLater interno.
     */
    private void atualizarTiros() {
        for (int i = 0; i < 3; i++) {
            if (quadradosTiros[i] == null) return;
            quadradosTiros[i].setBackground(i < tirosNoTurnoAtual ? Tema.ACENTO : Tema.PAPEL_2);
            quadradosTiros[i].repaint();
        }
        labelRonda.setText("RONDA " + ronda);
    }

    /**
     * Mostra os últimos 2 tiros no log. O BorderLayout do rodapé garante que não sobrepõe os botões.
     */
    private void atualizarHistorico() {
        String texto = "";
        for (int i = Math.max(0, historico.size() - 2); i < historico.size(); i++) {
            if (i > Math.max(0, historico.size() - 2)) texto += " · ";
            texto += historico.get(i);
        }
        final String t = texto;
        SwingUtilities.invokeLater(() -> labelHistorico.setText(t));
    }

    // ── Getters ───────────────────────────────────────────────────────

    public boolean isJogoTerminado() {
        return jogoTerminado;
    }

    public PainelTabuleiro getTabuleiroJogador() {
        return tabuleiroJogador;
    }

    public PainelTabuleiro getTabuleiroAdversario() {
        return tabuleiroAdversario;
    }

    public JButton getBotaoGravar() {
        return botaoGravar;
    }

    public JButton getBotaoRender() {
        return botaoRender;
    }

    public JButton getBotaoSair() {
        return botaoSair;
    }

    // ── Bordas auxiliares ─────────────────────────────────────────────

    static class TopBorder extends AbstractBorder {
        private final int t;
        private final Color c;

        TopBorder(int t, Color c) {
            this.t = t;
            this.c = c;
        }

        @Override
        public void paintBorder(Component comp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c);
            g.fillRect(x, y, w, t);
        }

        @Override
        public Insets getBorderInsets(Component comp) {
            return new Insets(t, 0, 0, 0);
        }
    }

    static class BottomBorder extends AbstractBorder {
        private final int t;
        private final Color c;

        BottomBorder(int t, Color c) {
            this.t = t;
            this.c = c;
        }

        @Override
        public void paintBorder(Component comp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c);
            g.fillRect(x, y + h - t, w, t);
        }

        @Override
        public Insets getBorderInsets(Component comp) {
            return new Insets(0, 0, t, 0);
        }
    }
}