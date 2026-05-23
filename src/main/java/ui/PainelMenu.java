package ui;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.List;

/**
 * Menu inicial da aplicação — layout dividido em duas caixas lado a lado.
*/

public class PainelMenu extends JPanel {

    /**
     * Representa uma partida guardada que aparece na lista "Carregar jogo".
     * Os dados são lidos do ficheiro local saves_local.txt pelo GestorSavesCliente.
     */
    public static class PartidaGuardada {
        public final String id;       // ex.: "g_8a3f"
        public final String oponente; // ex.: "Capitão_Iglo"
        public final String turno;    // ex.: "T12"
        public final String data;     // ex.: "07 Mai 14:22"

        public PartidaGuardada(String id, String oponente, String turno, String data) {
            this.id = id;
            this.oponente = oponente;
            this.turno = turno;
            this.data = data;
        }
    }

    // Campos de entrada do novo jogo
    private JTextField campoIP;
    private JTextField campoPorta;
    private JTextField campoNome;

    // Botões principais
    private JButton botaoLigarCriar;
    private JButton botaoContinuar;
    private JButton botaoSair;

    // Lista de saves para carregar
    private JList<PartidaGuardada> listaPartidas;

    /**
     * Construtor sem saves — usado quando não há ficheiro local.
     */
    public PainelMenu() {
        this(List.of());
    }

    /**
     * Construtor com lista de saves para popular a caixa "Carregar jogo".
     */
    public PainelMenu(List<PartidaGuardada> partidas) {
        setLayout(new BorderLayout(0, 10));
        setBackground(Tema.PAPEL);
        setBorder(new EmptyBorder(20, 24, 18, 24));

        add(criarCabecalho(), BorderLayout.NORTH);
        add(criarPaineisLadoALado(partidas), BorderLayout.CENTER);
        add(criarRodape(), BorderLayout.SOUTH);
    }

    // ── Cabeçalho ─────────────────────────────────────────────────────

    private JPanel criarCabecalho() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        p.setBackground(Tema.PAPEL);

        JLabel titulo = new JLabel("Batalha Naval");
        titulo.setFont(Tema.H1);
        titulo.setForeground(Tema.TINTA);

        JLabel sub = new JLabel("// liga ao servidor para começar ou continuar");
        sub.setFont(Tema.MONO_SM);
        sub.setForeground(Tema.TINTA_2);

        p.add(titulo);
        p.add(sub);
        return p;
    }

    // ── Grelha 1×2 com as duas caixas lado a lado ─────────────────────

    private JPanel criarPaineisLadoALado(List<PartidaGuardada> partidas) {
        JPanel g = new JPanel(new GridLayout(1, 2, 14, 0));
        g.setBackground(Tema.PAPEL);
        g.add(criarCaixaNovo());
        g.add(criarCaixaCarregar(partidas));
        return g;
    }

    // ── Caixa 1: Novo jogo ────────────────────────────────────────────

    /**
     * Caixa esquerda com campos IP, Porta, Nome e botão Ligar & criar.
     */
    private JPanel criarCaixaNovo() {
        JPanel caixa = caixaContorno();
        caixa.setLayout(new BoxLayout(caixa, BoxLayout.Y_AXIS));

        caixa.add(criarTituloNumerado("1", "Novo jogo"));
        caixa.add(Box.createVerticalStrut(6));
        caixa.add(sub("liga-te ao servidor e aguarda o oponente"));
        caixa.add(Box.createVerticalStrut(14));

        caixa.add(label("IP DO SERVIDOR"));
        campoIP = criarCampo("localhost");
        caixa.add(campoIP);
        caixa.add(Box.createVerticalStrut(8));

        caixa.add(label("PORTA"));
        campoPorta = criarCampo("12345");
        caixa.add(campoPorta);
        caixa.add(Box.createVerticalStrut(8));

        caixa.add(label("NOME"));
        campoNome = criarCampo("Jogador");
        caixa.add(campoNome);

        caixa.add(Box.createVerticalGlue());

        botaoLigarCriar = Botoes.primario("Ligar & criar");
        botaoLigarCriar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botaoLigarCriar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        caixa.add(Box.createVerticalStrut(10));
        caixa.add(botaoLigarCriar);

        return caixa;
    }

    // ── Caixa 2: Carregar jogo ────────────────────────────────────────

    /**
     * Caixa direita com a lista de saves guardados e botão Continuar partida.
     * A lista é limitada a 4 entradas visíveis; se houver mais, aparece scroll.
     */
    private JPanel criarCaixaCarregar(List<PartidaGuardada> partidas) {
        JPanel caixa = caixaContorno();
        caixa.setLayout(new BoxLayout(caixa, BoxLayout.Y_AXIS));

        caixa.add(criarTituloNumerado("2", "Carregar jogo"));
        caixa.add(Box.createVerticalStrut(6));
        caixa.add(sub("retoma um jogo guardado"));
        caixa.add(Box.createVerticalStrut(14));

        DefaultListModel<PartidaGuardada> modelo = new DefaultListModel<>();
        for (PartidaGuardada p : partidas) modelo.addElement(p);

        listaPartidas = new JList<>(modelo);
        listaPartidas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaPartidas.setCellRenderer(new RendererPartida());
        listaPartidas.setBackground(Tema.PAPEL);
        listaPartidas.setFixedCellHeight(30);
        // Pré-seleciona o primeiro save se existir
        if (!partidas.isEmpty()) listaPartidas.setSelectedIndex(0);

        JScrollPane scroll = new JScrollPane(listaPartidas);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Tema.PAPEL);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30 * Math.min(4, partidas.size()) + 4));
        caixa.add(scroll);

        caixa.add(Box.createVerticalGlue());

        botaoContinuar = Botoes.secundario("Continuar partida");
        botaoContinuar.setAlignmentX(Component.LEFT_ALIGNMENT);
        botaoContinuar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        caixa.add(Box.createVerticalStrut(10));
        caixa.add(botaoContinuar);

        return caixa;
    }

    // ── Rodapé ────────────────────────────────────────────────────────

    /**
     * Rodapé com botão Sair à esquerda e indicador de servidor à direita.
     */
    private JPanel criarRodape() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Tema.PAPEL);

        botaoSair = Botoes.ghost("Sair");
        p.add(botaoSair, BorderLayout.WEST);

        // Pill "servidor on · 14ms" — indicador visual (estático, não atualiza)
        JPanel pill = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        pill.setBackground(Tema.PAPEL);
        pill.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Tema.TINTA, 1, true),
                new EmptyBorder(2, 10, 2, 10)
        ));
        JPanel dot = new JPanel();
        dot.setBackground(Tema.ACENTO);
        dot.setPreferredSize(new Dimension(8, 8));
        pill.add(dot);
        JLabel l = new JLabel("servidor on · 14ms");
        l.setFont(Tema.MONO_SM);
        l.setForeground(Tema.TINTA);
        pill.add(l);

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        wrap.setBackground(Tema.PAPEL);
        wrap.add(pill);
        p.add(wrap, BorderLayout.EAST);

        return p;
    }

    // ── Helpers de construção ─────────────────────────────────────────

    /**
     * Cria um painel com borda e padding — base das duas caixas principais.
     */
    private JPanel caixaContorno() {
        JPanel c = new JPanel();
        c.setBackground(Tema.PAPEL);
        c.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Tema.TINTA, 1),
                new EmptyBorder(16, 16, 16, 16)
        ));
        return c;
    }

    /**
     * Título com número em caixa escura à esquerda (ex: ① Novo jogo).
     */
    private JComponent criarTituloNumerado(String numero, String texto) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));

        JLabel num = new JLabel(numero, SwingConstants.CENTER);
        num.setOpaque(true);
        num.setBackground(Tema.TINTA);
        num.setForeground(Tema.PAPEL);
        num.setFont(Tema.UI_BOLD);
        num.setPreferredSize(new Dimension(20, 20));
        p.add(num);

        JLabel t = new JLabel(texto);
        t.setFont(Tema.H2);
        t.setForeground(Tema.TINTA);
        p.add(t);
        return p;
    }

    /**
     * Label de subtítulo em cinzento.
     */
    private JLabel sub(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.MONO_SM);
        l.setForeground(Tema.TINTA_2);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /**
     * Label de campo (ex: "IP DO SERVIDOR") — monospace pequeno em cinzento.
     */
    private JLabel label(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.MONO_SM);
        l.setForeground(Tema.TINTA_2);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(0, 0, 3, 0));
        return l;
    }

    /**
     * Campo de texto estilizado com fundo e fonte do tema.
     */
    private JTextField criarCampo(String valor) {
        JTextField c = new JTextField(valor);
        c.setFont(Tema.MONO);
        c.setForeground(Tema.TINTA);
        c.setBackground(Tema.PAPEL);
        c.setBorder(Tema.bordaCampo());
        c.setCaretColor(Tema.TINTA);
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        return c;
    }

    // ── Renderer da lista de saves ────────────────────────────────────

    /**
     * Renderiza cada entrada da lista de saves com 4 colunas:
     * ID | vs Oponente | Turno | Data
     * A entrada selecionada fica com borda coral.
     */
    private static class RendererPartida extends JPanel implements ListCellRenderer<PartidaGuardada> {
        private final JLabel lId = new JLabel();
        private final JLabel lVs = new JLabel();
        private final JLabel lTurno = new JLabel();
        private final JLabel lData = new JLabel();

        RendererPartida() {
            setLayout(new GridLayout(1, 4, 6, 0));
            setOpaque(true);
            for (JLabel l : new JLabel[]{lId, lVs, lTurno, lData}) {
                l.setFont(Tema.MONO_SM);
                add(l);
            }
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends PartidaGuardada> list,
                                                      PartidaGuardada v, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            lId.setText(v.id);
            lVs.setText("vs " + v.oponente);
            lTurno.setText(v.turno);
            lData.setText(v.data);

            // Borda mais grossa e coral quando selecionado
            Color cor = isSelected ? Tema.ACENTO : Tema.TINTA;
            int espessura = isSelected ? 2 : 1;
            setBackground(Tema.PAPEL);
            setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(cor, espessura),
                    new EmptyBorder(6, 10, 6, 10)
            ));

            lId.setForeground(Tema.TINTA);
            lVs.setForeground(Tema.TINTA_2);
            lTurno.setForeground(Tema.TINTA_2);
            lData.setForeground(Tema.TINTA_2);

            return this;
        }
    }

    // ── API pública ───────────────────────────────────────────────────

    public String getIP() {
        return campoIP.getText().trim();
    }

    public String getNomeJogador() {
        return campoNome.getText().trim();
    }

    public int getPorta() {
        try {
            return Integer.parseInt(campoPorta.getText().trim());
        } catch (NumberFormatException e) {
            return 5050;
        }
    }

    public PartidaGuardada getPartidaSelecionada() {
        return listaPartidas.getSelectedValue();
    }

    public JButton getBotaoLigarCriar() {
        return botaoLigarCriar;
    }

    public JButton getBotaoContinuar() {
        return botaoContinuar;
    }

    public JButton getBotaoSair() {
        return botaoSair;
    }
}