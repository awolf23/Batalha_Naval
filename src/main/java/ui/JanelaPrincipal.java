package ui;

import javax.swing.*;
import jogo.Tabuleiro;
import rede.GameClient;
import java.awt.*;
import java.util.*;
import java.util.List;

/**
 * Janela principal da aplicação.
 * Gere a navegação entre Menu → Posicionamento → Jogo.
 */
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

    public void mostrarPosicionamento(GameClient cliente, String ip, int porta, String nome) {
        PainelPosicionamento pos = new PainelPosicionamento();
        pos.getBotaoPronto().addActionListener(e -> {
            Tabuleiro tab = pos.getTabuleiroBackend();
            mostrarJogo(cliente, ip, porta, nome, null);
            cliente.enviarTabuleiro(tab);
        });
        trocarPainel(pos);
    }

    public void mostrarJogo(GameClient cliente, String ip, int porta, String nome, String gameId) {
        PainelJogo jogo = new PainelJogo(cliente, ip, porta, nome, this);

        if (gameId != null) cliente.enviarCarregar(gameId);

        // Guardar: envia ao servidor
        jogo.getBotaoGravar().addActionListener(e -> cliente.enviarGuardar());

        // Render-se: confirmação simples → envia RENDER
        jogo.getBotaoRender().addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Tens a certeza que te queres render?",
                    "Render-se", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION)
                cliente.enviarRender();
        });

        // Sair ▼ — comportamento diferente consoante o estado do jogo
        jogo.getBotaoSair().addActionListener(e -> {
            if (jogo.isJogoTerminado()) {
                // Jogo terminou — sai diretamente
                cliente.fechar();
                mostrarMenu();
            } else {
                // Jogo em curso — mostra submenu com opções
                JPopupMenu popup = new JPopupMenu();

                JMenuItem guardarESair = new JMenuItem("Guardar e Sair");
                guardarESair.addActionListener(ev -> {
                    cliente.enviarGuardar();
                    // Aguarda o servidor processar o save antes de fechar
                    new Thread(() -> {
                        try { Thread.sleep(600); } catch (InterruptedException ex) {}
                        cliente.fechar();
                        SwingUtilities.invokeLater(this::mostrarMenu);
                    }).start();
                });

                JMenuItem sairSemGuardar = new JMenuItem("Sair");
                sairSemGuardar.addActionListener(ev -> {
                    cliente.enviarSair(); // avisa o servidor que é saída voluntária
                    cliente.fechar();
                    mostrarMenu();
                });

                popup.add(guardarESair);
                popup.add(sairSemGuardar);

                // Mostra o submenu acima do botão
                JButton btn = jogo.getBotaoSair();
                popup.show(btn, 0, -popup.getPreferredSize().height);
            }
        });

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