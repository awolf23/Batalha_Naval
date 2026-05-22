package ui;

import javax.swing.*;
import jogo.Tabuleiro;
import rede.GameClient;
import java.awt.*;
import java.util.*;
import java.util.List;

public class JanelaPrincipal extends JFrame {
    private JPanel painelAtual;

    public JanelaPrincipal() {
        setTitle("Batalha Naval");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        mostrarMenu();
    }

    public void mostrarMenu() {
        List<PainelMenu.PartidaGuardada> partidas = new ArrayList<>();
        for (String[] e : GestorSavesCliente.lerEntradas())
            partidas.add(new PainelMenu.PartidaGuardada(e[0], e[1], e[2], e[3]));

        PainelMenu menu = new PainelMenu(partidas);

        // Novo jogo: conecta → posicionamento → jogo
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

        // Continuar jogo guardado: conecta → carregar
        menu.getBotaoContinuar().addActionListener(e -> {
            PainelMenu.PartidaGuardada sel = menu.getPartidaSelecionada();
            if (sel == null) {
                JOptionPane.showMessageDialog(this,
                        "Seleciona um jogo guardado primeiro.",
                        "Nenhum jogo selecionado", JOptionPane.WARNING_MESSAGE);
                return;
            }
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

    /** Mostra o painel de posicionamento de navios. */
    public void mostrarPosicionamento(GameClient cliente, String ip, int porta, String nome) {
        PainelPosicionamento pos = new PainelPosicionamento();

        pos.getBotaoPronto().addActionListener(e -> {
            Tabuleiro tab = pos.getTabuleiroBackend();

            // PainelJogo PRIMEIRO — regista o listener antes de qualquer mensagem chegar
            mostrarJogo(cliente, ip, porta, nome, null);

            // SÓ DEPOIS envia o tabuleiro ao servidor
            cliente.enviarTabuleiro(tab);
        });

        trocarPainel(pos);
    }

    /** Mostra o painel de jogo. gameId != null significa carregar save. */
    public void mostrarJogo(GameClient cliente, String ip, int porta, String nome, String gameId) {
        PainelJogo jogo = new PainelJogo(cliente, ip, porta, nome, this);

        if (gameId != null) cliente.enviarCarregar(gameId);

        jogo.getBotaoSair().addActionListener(e -> {
            cliente.fechar();
            mostrarMenu();
        });
        jogo.getBotaoGravar().addActionListener(e -> cliente.enviarGuardar());

        trocarPainel(jogo);
    }

    private void trocarPainel(JPanel novoPanel) {
        if (painelAtual != null) remove(painelAtual);
        painelAtual = novoPanel;
        add(painelAtual);
        pack();
        setMinimumSize(new Dimension(760, 520));
        setVisible(true);
    }
}