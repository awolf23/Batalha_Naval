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
 *   1. PainelMenu       — escolha de novo jogo ou carregar save
 *   2. PainelPosicionamento — posicionamento dos navios
 *   3. PainelJogo       — jogo em curso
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
     * Lê os saves locais para popular a lista de jogos guardados.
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

        // Carregar save: conecta e envia CARREGAR quando ambos os jogadores estiverem prontos
        menu.getBotaoContinuar().addActionListener(e -> {
            PainelMenu.PartidaGuardada sel = menu.getPartidaSelecionada();
            if (sel == null) {
                JOptionPane.showMessageDialog(this,
                        "Seleciona um jogo guardado primeiro.",
                        "Nenhum jogo selecionado", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // Lê os metadados do save local para saber onde ligar
            String ip = "localhost"; int porta = 12345; String nome = "Jogador";
            for (String[] en : GestorSavesCliente.lerEntradas())
                if (en[0].equals(sel.id)) {
                    ip = en[4]; porta = Integer.parseInt(en[5]); nome = en[6]; break;
                }

            GameClient cliente = new GameClient(ip, porta);
            if (!cliente.conectar()) {
                JOptionPane.showMessageDialog(this,
                        "Não foi possível conectar ao servidor.",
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
     * resposta chegar (ex: MAPA_NAVIOS logo após o segundo jogador enviar).
     */
    public void mostrarPosicionamento(GameClient cliente, String ip, int porta, String nome) {
        PainelPosicionamento pos = new PainelPosicionamento();

        pos.getBotaoPronto().addActionListener(e -> {
            Tabuleiro tab = pos.getTabuleiroBackend();

            // PainelJogo primeiro — regista o listener antes de enviar o tabuleiro
            mostrarJogo(cliente, ip, porta, nome, null);

            // Só depois envia — garante que nenhuma resposta do servidor se perde
            cliente.enviarTabuleiro(tab);
        });

        trocarPainel(pos);
    }

    // ── Jogo ──────────────────────────────────────────────────────────

    /**
     * Mostra o painel de jogo.
     *
     * @param gameId ID do save a carregar, ou null para jogo novo.
     *               Se não for null, envia CARREGAR ao servidor após
     *               criar o painel (para que o listener já esteja pronto).
     */
    public void mostrarJogo(GameClient cliente, String ip, int porta, String nome, String gameId) {
        PainelJogo jogo = new PainelJogo(cliente, ip, porta, nome, this);

        // Carregar save: envia após criar o painel
        if (gameId != null) cliente.enviarCarregar(gameId);

        // Render-se: pede confirmação, envia RENDER ao servidor
        // O servidor declara o adversário vencedor e envia FIM_JOGO a ambos
        jogo.getBotaoSair().addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Tens a certeza que te queres render?",
                    "Render-se", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                cliente.enviarRender();
                // O FIM_JOGO chegará pelo servidor e tratará o fim do jogo
            }
        });

        // Guardar: envia GUARDAR ao servidor; confirmação chega via aoJogoGuardado
        jogo.getBotaoGravar().addActionListener(e -> cliente.enviarGuardar());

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