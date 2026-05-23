package ui;

import javax.swing.*;
import jogo.Tabuleiro;
import rede.GameClient;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Janela principal da aplicação.
 *
 * Gere a navegação entre os três painéis:
 *   1. PainelMenu           — escolha de novo jogo ou carregar save
 *   2. PainelPosicionamento — posicionamento dos navios antes de jogar
 *   3. PainelJogo           — jogo em curso
 *
 * O GameClient é criado quando o jogador liga ao servidor e mantido
 * através dos painéis para que a ligação não se perca na transição.
 */
public class JanelaPrincipal extends JFrame {

    private JPanel painelAtual;

    public JanelaPrincipal() {
        setTitle("Batalha Naval");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        mostrarMenu();
    }

    // ── Menu ──────────────────────────────────────────────────────────

    /**
     * Mostra o menu inicial.
     * Lê o ficheiro local de saves para popular a lista "Carregar jogo".
     */
    public void mostrarMenu() {
        List<PainelMenu.PartidaGuardada> partidas = new ArrayList<>();
        for (String[] e : GestorSavesCliente.lerEntradas())
            partidas.add(new PainelMenu.PartidaGuardada(e[0], e[1], e[2], e[3]));

        PainelMenu menu = new PainelMenu(partidas);

        // Novo jogo: conecta ao servidor → posicionamento → jogo
        menu.getBotaoLigarCriar().addActionListener(e -> {
            String ip   = menu.getIP();
            int porta   = menu.getPorta();
            String nome = menu.getNomeJogador();
            GameClient cliente = new GameClient(ip, porta);
            if (!cliente.conectar()) {
                JOptionPane.showMessageDialog(this,
                        "Não foi possível conectar a " + ip + ":" + porta,
                        "Erro de ligação", JOptionPane.ERROR_MESSAGE);
                return;
            }
            cliente.enviarNome(nome);
            mostrarPosicionamento(cliente, ip, porta, nome);
        });

        // Carregar save: lê os metadados locais para saber onde ligar,
        // conecta e envia CARREGAR — o jogo restaura quando ambos os jogadores ligarem
        menu.getBotaoContinuar().addActionListener(e -> {
            PainelMenu.PartidaGuardada sel = menu.getPartidaSelecionada();
            if (sel == null) {
                JOptionPane.showMessageDialog(this,
                        "Seleciona um jogo guardado primeiro.",
                        "Nenhum jogo selecionado", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // Lê IP, porta e nome do ficheiro local de saves
            String ip = "localhost"; int porta = 12345; String nome = "Jogador";
            for (String[] en : GestorSavesCliente.lerEntradas())
                if (en[0].equals(sel.id)) { ip = en[4]; porta = Integer.parseInt(en[5]); nome = en[6]; break; }

            GameClient cliente = new GameClient(ip, porta);
            if (!cliente.conectar()) {
                JOptionPane.showMessageDialog(this, "Não foi possível conectar ao servidor.",
                        "Erro de ligação", JOptionPane.ERROR_MESSAGE);
                return;
            }
            cliente.enviarNome(nome);
            mostrarJogo(cliente, ip, porta, nome, sel.id);
        });

        menu.getBotaoSair().addActionListener(e -> System.exit(0));
        trocarPainel(menu);
    }

    // ── Posicionamento ────────────────────────────────────────────────

    /**
     * Mostra o painel de posicionamento de navios.
     *
     * O PainelJogo é criado ANTES de enviar o tabuleiro ao servidor,
     * para garantir que o listener está registado antes de qualquer
     * resposta chegar (ex: MAPA_NAVIOS quando o segundo jogador liga).
     */
    public void mostrarPosicionamento(GameClient cliente, String ip, int porta, String nome) {
        PainelPosicionamento pos = new PainelPosicionamento();
        pos.getBotaoPronto().addActionListener(e -> {
            Tabuleiro tab = pos.getTabuleiroBackend();
            mostrarJogo(cliente, ip, porta, nome, null); // PainelJogo primeiro
            cliente.enviarTabuleiro(tab);                // só depois envia
        });
        trocarPainel(pos);
    }

    // ── Jogo ──────────────────────────────────────────────────────────

    /**
     * Mostra o painel de jogo e liga os três botões do rodapé.
     *
     * @param gameId ID do save a carregar, ou null para jogo novo.
     *
     * Botão Guardar   → envia GUARDAR ao servidor
     * Botão Render-se → pede confirmação e envia RENDER
     * Botão Sair ▼    → submenu durante o jogo; sai diretamente após o fim
     */
    public void mostrarJogo(GameClient cliente, String ip, int porta, String nome, String gameId) {
        PainelJogo jogo = new PainelJogo(cliente, ip, porta, nome, this);

        // Se é um load, envia CARREGAR após criar o painel (listener já pronto)
        if (gameId != null) cliente.enviarCarregar(gameId);

        // Guardar: envia ao servidor; confirmação chega via aoJogoGuardado
        jogo.getBotaoGravar().addActionListener(e -> cliente.enviarGuardar());

        // Render-se: pede confirmação antes de desistir
        jogo.getBotaoRender().addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Tens a certeza que te queres render?",
                    "Render-se", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION)
                cliente.enviarRender();
        });

        // Sair ▼: comportamento duplo consoante o estado do jogo
        jogo.getBotaoSair().addActionListener(e -> {
            if (jogo.isJogoTerminado()) {
                // Jogo terminou — sai diretamente sem perguntar
                cliente.fechar();
                mostrarMenu();
            } else {
                // Jogo em curso — mostra submenu com duas opções
                JPopupMenu popup = new JPopupMenu();

                // Opção 1: guarda o estado e sai após o servidor confirmar o save
                JMenuItem guardarESair = new JMenuItem("Guardar e Sair");
                guardarESair.addActionListener(ev -> {
                    cliente.enviarGuardar();
                    new Thread(() -> {
                        try { Thread.sleep(600); } catch (InterruptedException ex) {}
                        cliente.fechar();
                        SwingUtilities.invokeLater(this::mostrarMenu);
                    }).start();
                });

                // Opção 2: avisa o servidor que é saída voluntária (sem auto-save)
                JMenuItem sairSemGuardar = new JMenuItem("Sair");
                sairSemGuardar.addActionListener(ev -> {
                    cliente.enviarSair(); // evita auto-save no servidor
                    cliente.fechar();
                    mostrarMenu();
                });

                popup.add(guardarESair);
                popup.add(sairSemGuardar);

                // Mostra o popup acima do botão
                JButton btn = jogo.getBotaoSair();
                popup.show(btn, 0, -popup.getPreferredSize().height);
            }
        });

        trocarPainel(jogo);
    }

    // ── Auxiliar ──────────────────────────────────────────────────────

    /** Substitui o painel atual pelo novo e redimensiona a janela. */
    private void trocarPainel(JPanel novoPanel) {
        if (painelAtual != null) remove(painelAtual);
        painelAtual = novoPanel;
        add(painelAtual);
        pack();
        setMinimumSize(new Dimension(760, 520));
        setVisible(true);
    }
}