package rede;

import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Servidor de Batalha Naval.
 * <p>
 * Responsabilidades:
 * - Aceitar 2 jogadores via TCP na porta 12345
 * - Validar e receber os tabuleiros posicionados
 * - Arbitrar o jogo (delega na GameLogic)
 * - Guardar e carregar estados de jogo
 * - Gerir desconexões, rendições e saídas voluntárias
 * <p>
 * Lógica de auto-save em desconexão:
 * - Desconexão inesperada → guarda automaticamente
 * - Saída voluntária (SAIR) → não guarda
 * - Jogo terminado (vitória ou rendição) → não guarda
 */
public class GameServer {

    private static final int PORTA = 12345;

    private ServerSocket servidorSocket;
    private List<ClientHandler> clientes = new ArrayList<>();
    private GameLogic logica;

    final Object lock = new Object();
    boolean jogoEmProgresso = false;

    // Jogo terminou normalmente (vitória ou rendição) — não deve auto-guardar
    private boolean jogoTerminado = false;

    // Jogadores que avisaram que vão sair voluntariamente — não auto-guardar
    private Set<Integer> saidaVoluntaria = new HashSet<>();

    private Map<Integer, String> tabuleirosSerializados = new HashMap<>();
    private Map<String, List<Integer>> aguardandoCarregar = new HashMap<>();
    final Map<Integer, String> nomesJogadores = new HashMap<>();

    public GameServer() throws IOException {
        this.servidorSocket = new ServerSocket(PORTA);
        System.out.println("Servidor iniciado na porta " + PORTA);
    }

    // ── Aceitação de clientes ─────────────────────────────────────────

    public void iniciar() {
        new Thread(() -> {
            try {
                while (true) {
                    Socket socket = servidorSocket.accept();
                    System.out.println("Cliente conectado: " + socket.getInetAddress());
                    synchronized (lock) {
                        if (clientes.size() < 2) {
                            ClientHandler handler = new ClientHandler(socket, clientes.size() + 1, this);
                            clientes.add(handler);
                            new Thread(handler).start();
                            if (clientes.size() == 2)
                                System.out.println("2 jogadores conectados. Aguardando tabuleiros...");
                        } else {
                            socket.close();
                            System.out.println("Servidor cheio. Conexão rejeitada.");
                        }
                    }
                }
            } catch (IOException e) {
                System.err.println("Erro ao aceitar conexão: " + e.getMessage());
            }
        }).start();
    }

    // ── Gestão de jogadores ───────────────────────────────────────────

    public void registarNome(int numeroJogador, String nome) {
        nomesJogadores.put(numeroJogador, nome);
    }

    /**
     * Regista que o jogador vai sair voluntariamente.
     * Chamado quando o cliente envia SAIR antes de fechar o socket,
     * para que o auto-save em clienteDesconectado não seja acionado.
     */
    public void registarSaidaVoluntaria(int numeroJogador) {
        synchronized (lock) {
            saidaVoluntaria.add(numeroJogador);
            System.out.println("Jogador " + numeroJogador + " vai sair voluntariamente.");
        }
    }

    /**
     * Chamado quando um cliente se desconecta.
     * <p>
     * Só guarda automaticamente se:
     * - O jogo estava em progresso
     * - O jogo NÃO terminou normalmente (vitória/rendição)
     * - O jogador NÃO avisou que ia sair (SAIR)
     */
    public void clienteDesconectado(int numeroJogador) {
        synchronized (lock) {
            clientes.removeIf(c -> c.getNumeroJogador() == numeroJogador);
            System.out.println("Jogador " + numeroJogador + " desconectado. Clientes: " + clientes.size());

            // Reset quando não há clientes
            if (clientes.isEmpty()) {
                logica = null;
                jogoEmProgresso = false;
                jogoTerminado = false;
                saidaVoluntaria.clear();
                tabuleirosSerializados.clear();
                aguardandoCarregar.clear();
                nomesJogadores.clear();
                System.out.println("Servidor resetado.");
            }
        }
    }

    /**
     * Jogador rendeu-se — adversário vence.
     * Marca o jogo como terminado para evitar auto-save em desconexão posterior.
     */
    public void jogadorRendeu(int numeroJogador) {
        synchronized (lock) {
            if (logica == null) return;
            jogoTerminado = true; // rendição = fim normal, não deve auto-guardar
            int adversario = (numeroJogador % 2) + 1;
            System.out.println("Jogador " + numeroJogador + " rendeu-se. Vencedor: " + adversario);
            enviarParaTodos("FIM_JOGO:VENCEDOR:" + adversario);
        }
    }

    // ── Início de jogo ────────────────────────────────────────────────

    /**
     * Recebe e valida o tabuleiro posicionado.
     * Inicia o jogo quando ambos chegaram e são válidos.
     */
    public void receberTabuleiro(int numeroJogador, String tabuleiroSerializado) {
        synchronized (lock) {
            int[][] grelha = GestorSaves.deserial(tabuleiroSerializado);
            if (!ValidadorTabuleiro.validar(grelha)) {
                enviarParaJogador(numeroJogador,
                        "ERRO:Disposição inválida. Precisa de 4×1, 3×2, 2×3, 1×4, 1×5 navios.");
                System.err.println("Tabuleiro inválido do jogador " + numeroJogador);
                return;
            }
            tabuleirosSerializados.put(numeroJogador, tabuleiroSerializado);
            System.out.println("Tabuleiro válido recebido do jogador " + numeroJogador);
            if (tabuleirosSerializados.size() == 2) iniciarJogo();
        }
    }

    private void iniciarJogo() {
        if (jogoEmProgresso) return;
        jogoEmProgresso = true;

        jogo.Tabuleiro t1 = desserializarTabuleiro(tabuleirosSerializados.get(1));
        jogo.Tabuleiro t2 = desserializarTabuleiro(tabuleirosSerializados.get(2));
        logica = new GameLogic(t1, t2);

        enviarParaTodos("JOGO_INICIADO");
        enviarParaTodos("TURNO:" + logica.getJogadorTurno() + ":" + logica.getRonda());
        enviarMapas();

        String nome1 = nomesJogadores.getOrDefault(1, "Jogador 1");
        String nome2 = nomesJogadores.getOrDefault(2, "Jogador 2");
        enviarParaJogador(1, "NOME_ADVERSARIO:" + nome2);
        enviarParaJogador(2, "NOME_ADVERSARIO:" + nome1);
    }

    // ── Tiros ─────────────────────────────────────────────────────────

    /**
     * Processa um tiro. Se o jogo terminar, marca jogoTerminado = true
     * para evitar auto-save caso os clientes se desconectem a seguir.
     */
    public void processarTiro(int numeroJogador, String coordenada) {
        synchronized (lock) {
            if (logica == null) {
                enviarParaJogador(numeroJogador, "ERRO:Jogo ainda não iniciado");
                return;
            }
            if (logica.getJogadorTurno() != numeroJogador) {
                enviarParaJogador(numeroJogador, "ERRO:Não é seu turno");
                return;
            }

            var resultado = logica.processarTiro(coordenada);
            if (resultado != null) {
                int adversario = (numeroJogador % 2) + 1;
                enviarParaTodos("TIRO:" + coordenada
                        + "|RESULTADO:" + resultado.getDescricao()
                        + "|ATIRADOR:" + numeroJogador
                        + "|ALVO:" + adversario);

                if (logica.jogoTerminou()) {
                    jogoTerminado = true; // vitória = fim normal, não deve auto-guardar
                    enviarParaTodos("FIM_JOGO:VENCEDOR:" + logica.getVencedor());
                } else {
                    enviarParaTodos("TURNO:" + logica.getJogadorTurno() + ":" + logica.getRonda());
                }
            } else {
                enviarParaJogador(numeroJogador, "ERRO:Coordenada inválida ou já jogada");
            }
        }
    }

    // ── Save / Load ───────────────────────────────────────────────────

    /**
     * Guarda o estado do jogo a pedido de um jogador.
     * Só envia a confirmação ao jogador que pediu o save —
     * o adversário não precisa de saber nem de escrever no seu ficheiro local.
     */
    public void guardarJogo(int numeroJogador) {
        synchronized (lock) {
            if (logica == null) {
                enviarParaJogador(numeroJogador, "ERRO:Jogo ainda não iniciado");
                return;
            }

            jogo.Tabuleiro t1 = logica.getJogador(1).getTabuleiro();
            jogo.Tabuleiro t2 = logica.getJogador(2).getTabuleiro();
            String id = GestorSaves.guardar(
                    t1.getGrelhaOriginal(), t1.getGrelha(),
                    t2.getGrelhaOriginal(), t2.getGrelha(),
                    logica.getJogadorTurno(), logica.getRonda(), logica.getTirosNoTurno(),
                    nomesJogadores.getOrDefault(1, "Jogador 1"),
                    nomesJogadores.getOrDefault(2, "Jogador 2")
            );

            if (id != null) {
                String turnoLabel = "T" + String.format("%02d", logica.getRonda());
                String nome1 = nomesJogadores.getOrDefault(1, "Jogador 1");
                String nome2 = nomesJogadores.getOrDefault(2, "Jogador 2");

                // Só o jogador que pediu recebe a confirmação com o ID
                // — evita que o adversário também escreva o save no seu ficheiro local
                if (numeroJogador == 1) {
                    enviarParaJogador(1, "JOGO_GUARDADO:" + id + ":" + turnoLabel + ":" + nome2);
                } else {
                    enviarParaJogador(2, "JOGO_GUARDADO:" + id + ":" + turnoLabel + ":" + nome1);
                }
                System.out.println("Jogo guardado por jogador " + numeroJogador + ": " + id);
            } else {
                enviarParaJogador(numeroJogador, "ERRO:Falha ao guardar jogo");
            }
        }
    }

    /**
     * Regista o pedido de carregar save.
     * Só restaura quando ambos os jogadores enviaram CARREGAR com o mesmo ID.
     */
    public void carregarJogo(int numeroJogador, String gameId) {
        synchronized (lock) {
            List<Integer> lista = aguardandoCarregar.computeIfAbsent(gameId, k -> new ArrayList<>());
            if (!lista.contains(numeroJogador)) lista.add(numeroJogador);
            if (lista.size() == 1) {
                enviarParaJogador(numeroJogador, "AGUARDAR_OPONENTE");
            } else if (lista.size() == 2) {
                restaurarJogo(gameId);
            }
        }
    }

    /**
     * Restaura o estado completo de um jogo guardado.
     */
    private void restaurarJogo(String gameId) {
        if (jogoEmProgresso) return;

        Map<String, String> dados = GestorSaves.carregar(gameId);
        if (dados == null) {
            enviarParaTodos("ERRO:Jogo não encontrado: " + gameId);
            return;
        }

        int[][] orig1 = GestorSaves.deserial(dados.get("ORIG1"));
        int[][] atual1 = GestorSaves.deserial(dados.get("ATUAL1"));
        int[][] orig2 = GestorSaves.deserial(dados.get("ORIG2"));
        int[][] atual2 = GestorSaves.deserial(dados.get("ATUAL2"));
        int turno = Integer.parseInt(dados.get("TURNO"));
        int ronda = Integer.parseInt(dados.get("RONDA"));
        int tiros = Integer.parseInt(dados.get("TIROS"));

        jogo.Tabuleiro t1 = new jogo.Tabuleiro(orig1, atual1);
        jogo.Tabuleiro t2 = new jogo.Tabuleiro(orig2, atual2);
        logica = new GameLogic(t1, t2);
        logica.restaurarEstado(turno, tiros, ronda);
        jogoEmProgresso = true;

        System.out.println("Jogo " + gameId + " restaurado — ronda " + ronda + ", turno " + turno);

        enviarParaTodos("JOGO_INICIADO");
        enviarParaTodos("TURNO:" + logica.getJogadorTurno() + ":" + ronda);
        enviarParaTodos("RONDA:" + ronda + ":" + tiros);
        enviarMapas();

        String nome1 = nomesJogadores.getOrDefault(1, dados.getOrDefault("NOME1", "Jogador 1"));
        String nome2 = nomesJogadores.getOrDefault(2, dados.getOrDefault("NOME2", "Jogador 2"));
        enviarParaJogador(1, "NOME_ADVERSARIO:" + nome2);
        enviarParaJogador(2, "NOME_ADVERSARIO:" + nome1);

        enviarParaJogador(1, "ESTADO_ADVERSARIO:" + GestorSaves.serial(atual2));
        enviarParaJogador(2, "ESTADO_ADVERSARIO:" + GestorSaves.serial(atual1));
        enviarParaJogador(1, "ESTADO_PROPRIO:" + GestorSaves.serial(atual1));
        enviarParaJogador(2, "ESTADO_PROPRIO:" + GestorSaves.serial(atual2));
    }

    // ── Auxiliares ────────────────────────────────────────────────────

    private void enviarMapas() {
        for (int i = 1; i <= 2; i++) {
            int[][] mapa = logica.getJogador(i).getTabuleiro().getMapaNavios();
            enviarParaJogador(i, "MAPA_NAVIOS:" + serializarMapa(mapa));
        }
    }

    private jogo.Tabuleiro desserializarTabuleiro(String s) {
        return new jogo.Tabuleiro(GestorSaves.deserial(s));
    }

    private String serializarMapa(int[][] mapa) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++)
                sb.append(mapa[r][c]).append(',');
        return sb.toString();
    }

    public void enviarParaTodos(String msg) {
        synchronized (lock) {
            for (ClientHandler cl : clientes) cl.enviarMensagem(msg);
        }
    }

    public void enviarParaJogador(int jogador, String msg) {
        synchronized (lock) {
            if (jogador > 0 && jogador <= clientes.size())
                clientes.get(jogador - 1).enviarMensagem(msg);
        }
    }

    // ── Main ──────────────────────────────────────────────────────────

    public static void main(String[] args) {
        try {
            GameServer servidor = new GameServer();

            // Guarda automaticamente se o servidor for encerrado (Ctrl+C)
            // Não funciona com SIGKILL (-9)
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                synchronized (servidor.lock) {
                    if (servidor.jogoEmProgresso && servidor.logica != null && !servidor.jogoTerminado) {
                        jogo.Tabuleiro t1 = servidor.logica.getJogador(1).getTabuleiro();
                        jogo.Tabuleiro t2 = servidor.logica.getJogador(2).getTabuleiro();
                        String id = GestorSaves.guardar(
                                t1.getGrelhaOriginal(), t1.getGrelha(),
                                t2.getGrelhaOriginal(), t2.getGrelha(),
                                servidor.logica.getJogadorTurno(),
                                servidor.logica.getRonda(),
                                servidor.logica.getTirosNoTurno(),
                                servidor.nomesJogadores.getOrDefault(1, "Jogador 1"),
                                servidor.nomesJogadores.getOrDefault(2, "Jogador 2")
                        );
                        if (id != null)
                            System.out.println("Servidor encerrado. Jogo guardado: " + id);
                    }
                }
            }));

            servidor.iniciar();
            Thread.currentThread().join();
        } catch (IOException | InterruptedException e) {
            System.err.println("Erro: " + e.getMessage());
        }
    }
}