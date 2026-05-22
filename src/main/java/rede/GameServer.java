package rede;

import java.io.*;
import java.net.*;
import java.util.*;

public class GameServer {
    private static final int PORTA = 12345;
    private ServerSocket servidorSocket;
    private List<ClientHandler> clientes = new ArrayList<>();
    private GameLogic logica;
    final Object lock = new Object();
    boolean jogoEmProgresso = false;

    private Map<Integer, String> tabuleirosSerializados = new HashMap<>();
    private Map<String, List<Integer>> aguardandoCarregar = new HashMap<>();
    final Map<Integer, String> nomesJogadores = new HashMap<>();

    public GameServer() throws IOException {
        this.servidorSocket = new ServerSocket(PORTA);
        System.out.println("Servidor iniciado na porta " + PORTA);
    }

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

    // --- Regista o nome do jogador ---
    public void registarNome(int numeroJogador, String nome) {
        nomesJogadores.put(numeroJogador, nome);
    }

    // --- Recebe e valida tabuleiro (jogo novo) ---
    public void receberTabuleiro(int numeroJogador, String tabuleiroSerializado) {
        synchronized (lock) {
            // Valida a disposição antes de aceitar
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
        enviarParaTodos("TURNO:" + logica.getJogadorTurno());
        enviarMapas();

        // Envia o nome do adversário a cada jogador
        String nome1 = nomesJogadores.getOrDefault(1, "Jogador 1");
        String nome2 = nomesJogadores.getOrDefault(2, "Jogador 2");
        enviarParaJogador(1, "NOME_ADVERSARIO:" + nome2);
        enviarParaJogador(2, "NOME_ADVERSARIO:" + nome1);
    }

    // --- Guarda o estado do jogo ---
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
                enviarParaJogador(1, "JOGO_GUARDADO:" + id + ":" + turnoLabel + ":" + nome2);
                enviarParaJogador(2, "JOGO_GUARDADO:" + id + ":" + turnoLabel + ":" + nome1);
                System.out.println("Jogo guardado: " + id);
            } else {
                enviarParaTodos("ERRO:Falha ao guardar jogo");
            }
        }
    }

    // --- Carrega um jogo guardado ---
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
        enviarParaTodos("TURNO:" + logica.getJogadorTurno());
        enviarParaTodos("RONDA:" + ronda + ":" + tiros);
        enviarMapas();

        // Envia nomes
        String nome1 = nomesJogadores.getOrDefault(1, dados.getOrDefault("NOME1", "Jogador 1"));
        String nome2 = nomesJogadores.getOrDefault(2, dados.getOrDefault("NOME2", "Jogador 2"));
        enviarParaJogador(1, "NOME_ADVERSARIO:" + nome2);
        enviarParaJogador(2, "NOME_ADVERSARIO:" + nome1);

        // Estado dos tabuleiros para reconstruir visualmente
        enviarParaJogador(1, "ESTADO_ADVERSARIO:" + GestorSaves.serial(atual2));
        enviarParaJogador(2, "ESTADO_ADVERSARIO:" + GestorSaves.serial(atual1));
        enviarParaJogador(1, "ESTADO_PROPRIO:" + GestorSaves.serial(atual1));
        enviarParaJogador(2, "ESTADO_PROPRIO:" + GestorSaves.serial(atual2));
    }

    // --- Desconexão de um cliente ---
    public void clienteDesconectado(int numeroJogador) {
        synchronized (lock) {
            clientes.removeIf(c -> c.getNumeroJogador() == numeroJogador);
            System.out.println("Jogador " + numeroJogador + " desconectado. Clientes: " + clientes.size());

            // Guarda automaticamente se o jogo estava em progresso
            if (jogoEmProgresso && logica != null) {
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
                    System.out.println("Jogo guardado automaticamente: " + id);
                    enviarParaTodos("JOGO_GUARDADO_AUTO:" + id);
                }
            }

            // Reset quando não há mais clientes
            if (clientes.isEmpty()) {
                logica = null;
                jogoEmProgresso = false;
                tabuleirosSerializados.clear();
                aguardandoCarregar.clear();
                nomesJogadores.clear();
                System.out.println("Servidor resetado.");
            }
        }
    }

    // --- Processa tiro ---
    public void processarTiro(int numeroJogador, String coordenada) {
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
            enviarParaTodos("TIRO:" + coordenada + "|RESULTADO:" + resultado.getDescricao()
                    + "|ATIRADOR:" + numeroJogador + "|ALVO:" + adversario);
            if (logica.jogoTerminou()) {
                enviarParaTodos("FIM_JOGO:VENCEDOR:" + logica.getVencedor());
            } else {
                enviarParaTodos("TURNO:" + logica.getJogadorTurno() + ":" + logica.getRonda());
            }
        } else {
            enviarParaJogador(numeroJogador, "ERRO:Coordenada inválida ou já jogada");
        }
    }

    // --- Auxiliares ---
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

    public static void main(String[] args) {
        try {
            GameServer servidor = new GameServer();

            // Guarda automaticamente se o servidor for encerrado (Ctrl+C)
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                synchronized (servidor.lock) {
                    if (servidor.jogoEmProgresso && servidor.logica != null) {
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