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
 * Recebe eventos do servidor via GameClient.ClientListener e atualiza
 * a interface em conformidade. Toda a manipulação de estado visual é feita
 * no EDT (Event Dispatch Thread) para evitar race conditions entre a thread
 * de rede e a thread gráfica.
 */
public class PainelJogo extends JPanel {

    // ── Tabuleiros visuais ────────────────────────────────────────────
    private final PainelTabuleiro tabuleiroJogador;    // navios próprios + tiros recebidos
    private final PainelTabuleiro tabuleiroAdversario; // tiros efetuados pelo jogador

    // ── Header ────────────────────────────────────────────────────────
    private final JLabel labelNomeJogador = new JLabel();
    private final JLabel labelNomeAdversario = new JLabel();
    private final JLabel labelTurno = new JLabel(); // "É A TUA VEZ" / "oponente" / resultado final

    // ── Indicador de tiros por turno ──────────────────────────────────
    // 3 quadrados que ficam coral à medida que os tiros são usados.
    // Só resetam quando o jogador ativo muda, não a cada tiro.
    private final JPanel[] quadradosTiros = new JPanel[3];
    private final JLabel labelRonda = new JLabel("RONDA 1");
    private int jogadorDoTurnoAtual = -1; // controla quando resetar os quadrados

    // ── Rodapé ────────────────────────────────────────────────────────
    private final JLabel labelHistorico = new JLabel(); // últimos 2 tiros
    private final JButton botaoGravar = Botoes.ghost("Guardar");
    private final JButton botaoSair = Botoes.ghost("Render-se");

    // ── Estado local ──────────────────────────────────────────────────
    private GameClient cliente;
    private int tirosNoTurnoAtual = 0; // quantos tiros foram feitos no turno atual (0–3)
    private int ronda = 1; // número da ronda — ditado pelo servidor
    private java.util.List<String> historico = new ArrayList<>();

    // ── Contexto para saves ───────────────────────────────────────────
    // Guardados aqui para escrever o ficheiro local quando o jogo é guardado.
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

        // O listener tem de ser registado ANTES de construir os componentes visuais,
        // para garantir que nenhuma mensagem do servidor (ex: MAPA_NAVIOS) se perde
        // enquanto o painel ainda está a ser montado.
        cliente.setListener(new GameClient.ClientListener() {

            // Confirmação de ligação — o nome já é conhecido, não sobrepõe
            @Override
            public void aoConectar(int n) {
            }

            // Servidor enviou o nome do adversário após iniciar o jogo
            @Override
            public void aoReceberNomeAdversario(String n) {
                SwingUtilities.invokeLater(() -> labelNomeAdversario.setText(n));
            }

            // Servidor enviou o mapa de navios — pinta o tabuleiro esquerdo
            @Override
            public void aoReceberMapaNavios(int[][] mapa) {
                SwingUtilities.invokeLater(() -> {
                    // Cores indexadas por ID de navio (índice = ID - 1):
                    // ID 1     → 5 canos → coral
                    // ID 2     → 4 canos → verde
                    // IDs 3-4  → 3 canos → castanho
                    // IDs 5-7  → 2 canos → azul
                    // IDs 8-11 → 1 cano  → laranja
                    Color[] cores = new Color[11];
                    cores[0] = new Color(0xC7, 0x56, 0x44);
                    cores[1] = new Color(0x5D, 0xCA, 0xA5);
                    cores[2] = new Color(0x7A, 0x5C, 0x3E);
                    cores[3] = new Color(0x7A, 0x5C, 0x3E);
                    cores[4] = new Color(0x3D, 0x6B, 0x8A);
                    cores[5] = new Color(0x3D, 0x6B, 0x8A);
                    cores[6] = new Color(0x3D, 0x6B, 0x8A);
                    cores[7] = new Color(0xF4, 0xA4, 0x60);
                    cores[8] = new Color(0xF4, 0xA4, 0x60);
                    cores[9] = new Color(0xF4, 0xA4, 0x60);
                    cores[10] = new Color(0xF4, 0xA4, 0x60);

                    if (tabuleiroJogador != null) {
                        tabuleiroJogador.setCoresNavios(cores, mapa);
                        for (int r = 0; r < 10; r++)
                            for (int c = 0; c < 10; c++)
                                if (mapa[r][c] > 0)
                                    tabuleiroJogador.setEstado(r, c, PainelTabuleiro.Estado.NAVIO);
                    }
                });
            }

            // Servidor confirmou um tiro — atualiza o tabuleiro correto e o indicador
            @Override
            public void aoReceberTiro(String coord, String resultado, int atirador) {
                historico.add(coord + " → " + resultado);
                atualizarTabuleiros(coord, resultado, atirador);
                atualizarHistorico();
            }

            /**
             * Turno mudou (servidor envia TURNO: após cada tiro).
             *
             * Os quadrados só resetam quando o jogador ativo muda —
             * não a cada mensagem TURNO:, que chega após cada tiro individual.
             *
             * Tudo dentro de invokeLater para garantir que este reset corre
             * DEPOIS de qualquer invokeLater pendente de atualizarTabuleiros,
             * evitando a race condition entre a thread de rede e o EDT.
             */
            @Override
            public void aoMudarTurno(int n, int r) {
                SwingUtilities.invokeLater(() -> {
                    if (n != jogadorDoTurnoAtual) {
                        // Mudou de jogador → reseta os quadrados para o novo turno
                        tirosNoTurnoAtual = 0;
                        jogadorDoTurnoAtual = n;
                    }
                    if (r > 0) ronda = r; // ronda ditada pelo servidor
                    atualizarTiros();     // chamada direta — já estamos no EDT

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

            // Jogo terminou — mostra resultado final
            @Override
            public void aoTerminarJogo(int vencedor) {
                SwingUtilities.invokeLater(() -> {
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

            // Erro do servidor — mostra diálogo
            @Override
            public void aoErro(String msg) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(PainelJogo.this, msg, "Erro", JOptionPane.ERROR_MESSAGE));
            }

            // Jogo guardado (manual ou automático) — guarda entrada local para o menu
            @Override
            public void aoJogoGuardado(String gameId, String turnoLabel, String nomeOponente) {
                String data = LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("dd MMM HH:mm"));
                GestorSavesCliente.guardarEntrada(gameId, nomeOponente, turnoLabel, data, ip, porta, nome);
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(PainelJogo.this,
                                "Jogo guardado!\nID: " + gameId,
                                "Guardado", JOptionPane.INFORMATION_MESSAGE));
            }

            // Só um dos jogadores conectou ao save — aguarda o segundo
            @Override
            public void aoAguardarOponente() {
                SwingUtilities.invokeLater(() -> {
                    labelTurno.setText("À espera do oponente...");
                    labelTurno.setOpaque(false);
                    labelTurno.setForeground(Tema.TINTA_2);
                });
            }

            // Restaura ronda e tiros após carregar um jogo guardado
            @Override
            public void aoRestaurarRonda(int r, int tiros) {
                SwingUtilities.invokeLater(() -> {
                    ronda = r;
                    tirosNoTurnoAtual = tiros;
                    atualizarTiros();
                });
            }

            // Restaura visualmente os tiros já efetuados no tabuleiro adversário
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

            // Restaura visualmente os tiros recebidos no tabuleiro próprio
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

        // ── Constrói o layout ─────────────────────────────────────────
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.PAPEL);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        add(criarHeader(), BorderLayout.NORTH);

        this.tabuleiroJogador = new PainelTabuleiro(true);  // mostrarNavios = true
        this.tabuleiroAdversario = new PainelTabuleiro(false); // mostrarNavios = false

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

        // Define o nome imediatamente — não espera pelo callback aoConectar
        labelNomeJogador.setText(nome);

        // Clique no tabuleiro adversário → converte para coordenada e envia ao servidor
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

        // Esquerda: círculo coral + nome do jogador
        JPanel esq = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 12));
        esq.setBackground(Tema.PAPEL);
        JPanel dot1 = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Tema.ACENTO);
                g.fillOval(0, 0, 20, 20);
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

        // Centro: label de turno + 3 quadrados + número de ronda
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
            quadradosTiros[i].setBackground(Tema.PAPEL_2); // cinzento = tiro disponível
            quadradosTiros[i].setBorder(BorderFactory.createLineBorder(Tema.TINTA, 1));
            painelTiros.add(quadradosTiros[i]);
        }
        painelTiros.add(Box.createHorizontalStrut(8));
        labelRonda.setFont(Tema.MONO_SM);
        labelRonda.setForeground(Tema.TINTA_2);
        painelTiros.add(labelRonda);
        centro.add(labelTurno);
        centro.add(painelTiros);

        // Direita: nome do adversário + círculo cinzento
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
                g.setColor(new Color(200, 200, 200));
                g.drawOval(0, 0, 19, 19);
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

    private JPanel criarRodape() {
        JPanel rodape = new JPanel(new BorderLayout(16, 0));
        rodape.setBackground(Tema.PAPEL);
        rodape.setBorder(new TopBorder(1, Tema.MUTE));
        rodape.setPreferredSize(new Dimension(0, 60));

        JPanel esq = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 12));
        esq.setBackground(Tema.PAPEL);
        JLabel lLog = new JLabel("LOG");
        lLog.setFont(Tema.MONO_SM);
        lLog.setForeground(Tema.TINTA_2);
        labelHistorico.setFont(Tema.MONO);
        esq.add(lLog);
        esq.add(labelHistorico);

        JPanel dir = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        dir.setBackground(Tema.PAPEL);
        botaoGravar.setPreferredSize(new Dimension(100, 32));
        botaoSair.setPreferredSize(new Dimension(100, 32));
        dir.add(botaoGravar);
        dir.add(botaoSair);

        rodape.add(esq, BorderLayout.WEST);
        rodape.add(dir, BorderLayout.EAST);
        return rodape;
    }

    // ── Lógica de jogo ────────────────────────────────────────────────

    private void enviarTiro(String coord) {
        cliente.enviarTiro(coord);
    }

    /**
     * Atualiza o tabuleiro visual correto após receber um tiro do servidor.
     * - Se fomos nós a atirar: marca no tabuleiro adversário.
     * - Se foi o adversário: marca no nosso tabuleiro.
     * <p>
     * Tudo dentro de invokeLater para garantir que tirosNoTurnoAtual++
     * corre no EDT, em fila com o reset de aoMudarTurno — sem race condition.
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

            tirosNoTurnoAtual++; // conta para ambos os jogadores
            atualizarTiros();    // chamada direta — já estamos no EDT
        });
    }

    /**
     * Atualiza os 3 quadrados de tiros e o número de ronda.
     * Deve ser sempre chamado a partir do EDT (sem invokeLater interno)
     * para garantir consistência com tirosNoTurnoAtual e ronda.
     * coral = tiro usado; cinzento = tiro disponível.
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
     * Mostra os últimos 2 tiros no log do rodapé.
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

    public PainelTabuleiro getTabuleiroJogador() {
        return tabuleiroJogador;
    }

    public PainelTabuleiro getTabuleiroAdversario() {
        return tabuleiroAdversario;
    }

    public JButton getBotaoGravar() {
        return botaoGravar;
    }

    public JButton getBotaoSair() {
        return botaoSair;
    }

    // ── Bordas auxiliares para header e rodapé ────────────────────────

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