package rede;

import jogo.*;
import java.io.*;
import java.net.*;

/**
 * Cliente de Batalha Naval.
 *
 * Responsabilidades:
 *   - Ligar ao servidor via TCP
 *   - Enviar mensagens (tabuleiro, tiros, saves, render, sair)
 *   - Receber mensagens do servidor numa thread separada
 *   - Notificar a UI através de ClientListener
 *
 * Protocolo de mensagens enviadas ao servidor:
 *   NOME:nome           — regista o nome do jogador
 *   TABULEIRO:dados     — envia o tabuleiro posicionado (100 valores separados por vírgula)
 *   TIRO:coord          — efetua um tiro (ex: TIRO:A5)
 *   GUARDAR             — pede para guardar o estado do jogo
 *   CARREGAR:id         — pede para retomar um jogo guardado
 *   RENDER              — desiste; adversário é declarado vencedor
 *   SAIR                — avisa o servidor que a saída é voluntária (sem auto-save)
 *
 * Protocolo de mensagens recebidas do servidor:
 *   BEM_VINDO:N              — número do jogador (1 ou 2)
 *   NOME_ADVERSARIO:nome     — nome do oponente após o jogo iniciar
 *   MAPA_NAVIOS:dados        — posições dos navios do próprio jogador
 *   TURNO:N:ronda            — de quem é a vez e número da ronda
 *   TIRO:...|RESULTADO:...|ATIRADOR:N|ALVO:N — resultado de um tiro
 *   FIM_JOGO:VENCEDOR:N      — jogo terminou
 *   JOGO_GUARDADO:id:T:nome  — confirmação de save manual
 *   JOGO_GUARDADO_AUTO:id    — save automático por desconexão inesperada
 *   AGUARDAR_OPONENTE        — à espera do segundo jogador para carregar save
 *   RONDA:r:tiros            — estado da ronda ao carregar save
 *   ESTADO_ADVERSARIO:dados  — tiros já efetuados no adversário (ao carregar)
 *   ESTADO_PROPRIO:dados     — tiros já recebidos (ao carregar)
 *   ERRO:mensagem            — erro de validação ou protocolo
 */
public class GameClient {

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String ip;
    private int porta;
    private int numeroJogador = -1;
    private ClientListener listener;

    /**
     * Interface que a UI implementa para receber eventos do servidor.
     * Todos os callbacks devem ser tratados no EDT (SwingUtilities.invokeLater)
     * por quem os implementa, uma vez que chegam numa thread de rede.
     */
    public interface ClientListener {
        void aoConectar(int numeroJogador);
        void aoReceberNomeAdversario(String nome);
        void aoReceberMapaNavios(int[][] mapa);
        void aoReceberTiro(String coordenada, String resultado, int atirador);
        void aoMudarTurno(int numeroJogador, int ronda);
        void aoTerminarJogo(int vencedor);
        void aoErro(String mensagem);
        void aoJogoGuardado(String gameId, String turnoLabel, String nomeOponente);
        void aoAguardarOponente();
        void aoRestaurarRonda(int ronda, int tirosNoTurno);
        void aoEstadoAdversario(int[][] estado);
        void aoEstadoProprio(int[][] estado);
    }

    public GameClient(String ip, int porta) {
        this.ip    = ip;
        this.porta = porta;
    }

    public void setListener(ClientListener l) { this.listener = l; }

    /**
     * Liga ao servidor e arranca a thread de receção de mensagens.
     * @return true se ligou com sucesso, false caso contrário.
     */
    public boolean conectar() {
        try {
            socket = new Socket(ip, porta);
            out    = new PrintWriter(socket.getOutputStream(), true);
            in     = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            new Thread(this::receberMensagens).start();
            System.out.println("Conectado ao servidor " + ip + ":" + porta);
            return true;
        } catch (IOException e) {
            System.err.println("Erro ao conectar: " + e.getMessage());
            return false;
        }
    }

    // ── Envio de mensagens ────────────────────────────────────────────

    /** Envia o nome do jogador ao servidor (usado nos saves e nos NOME_ADVERSARIO). */
    public void enviarNome(String nome) { out.println("NOME:" + nome); }

    /** Serializa e envia o tabuleiro posicionado ao servidor. */
    public void enviarTabuleiro(Tabuleiro t) {
        StringBuilder sb = new StringBuilder();
        int[][] g = t.getGrelha();
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++)
                sb.append(g[r][c]).append(',');
        out.println("TABULEIRO:" + sb);
    }

    /** Envia a coordenada de um tiro (ex: "A5", "J10"). */
    public void enviarTiro(String coord) { out.println("TIRO:" + coord); }

    /** Pede ao servidor para guardar o estado atual do jogo. */
    public void enviarGuardar() { out.println("GUARDAR"); }

    /** Pede ao servidor para retomar um jogo guardado pelo seu ID. */
    public void enviarCarregar(String gameId) { out.println("CARREGAR:" + gameId); }

    /** Desiste do jogo — o servidor declara o adversário vencedor. */
    public void enviarRender() { out.println("RENDER"); }

    /**
     * Avisa o servidor que a saída é voluntária antes de fechar o socket.
     * Sem este aviso, o servidor interpretaria a desconexão como falha
     * e guardaria o jogo automaticamente — comportamento indesejado
     * quando o jogador escolhe explicitamente sair sem guardar.
     */
    public void enviarSair() { out.println("SAIR"); }

    // ── Receção de mensagens ──────────────────────────────────────────

    /** Loop de receção — corre numa thread separada até o socket fechar. */
    private void receberMensagens() {
        try {
            String msg;
            while ((msg = in.readLine()) != null) {
                System.out.println("Servidor: " + msg);
                processarMensagem(msg);
            }
        } catch (IOException e) {
            System.err.println("Conexão perdida: " + e.getMessage());
        }
    }

    /** Parseia cada mensagem recebida e chama o callback correspondente. */
    private void processarMensagem(String msg) {
        if (msg.startsWith("BEM_VINDO:")) {
            numeroJogador = Integer.parseInt(msg.substring(10));
            if (listener != null) listener.aoConectar(numeroJogador);

        } else if (msg.startsWith("NOME_ADVERSARIO:")) {
            if (listener != null) listener.aoReceberNomeAdversario(msg.substring(16));

        } else if (msg.startsWith("MAPA_NAVIOS:")) {
            if (listener != null) listener.aoReceberMapaNavios(deserialMapa(msg.substring(12)));

        } else if (msg.startsWith("TURNO:")) {
            // Formato: TURNO:N:ronda (ronda pode estar ausente em mensagens antigas)
            String[] p = msg.substring(6).split(":");
            int turno = Integer.parseInt(p[0]);
            int r     = p.length >= 2 ? Integer.parseInt(p[1]) : -1;
            if (listener != null) listener.aoMudarTurno(turno, r);

        } else if (msg.startsWith("TIRO:")) {
            // Formato: TIRO:coord|RESULTADO:desc|ATIRADOR:N|ALVO:N
            String[] p = msg.substring(5).split("\\|");
            if (p.length >= 3 && listener != null)
                listener.aoReceberTiro(
                        p[0],
                        p[1].substring("RESULTADO:".length()),
                        Integer.parseInt(p[2].substring("ATIRADOR:".length())));

        } else if (msg.startsWith("FIM_JOGO:")) {
            String[] p = msg.substring(9).split(":");
            if (p.length >= 2 && listener != null)
                listener.aoTerminarJogo(Integer.parseInt(p[1]));

        } else if (msg.startsWith("JOGO_GUARDADO:")) {
            // Formato: JOGO_GUARDADO:g_xxxx:T07:NomeOponente
            String[] p = msg.substring(14).split(":", 3);
            if (p.length >= 3 && listener != null)
                listener.aoJogoGuardado(p[0], p[1], p[2]);

        } else if (msg.startsWith("JOGO_GUARDADO_AUTO:")) {
            // Save automático por desconexão inesperada — reutiliza o mesmo callback
            String id = msg.substring(19);
            if (listener != null) listener.aoJogoGuardado(id, "AUTO", "Oponente");

        } else if (msg.equals("AGUARDAR_OPONENTE")) {
            if (listener != null) listener.aoAguardarOponente();

        } else if (msg.startsWith("RONDA:")) {
            // Formato: RONDA:ronda:tirosNoTurno — enviado ao restaurar um save
            String[] p = msg.substring(6).split(":");
            if (p.length >= 2 && listener != null)
                listener.aoRestaurarRonda(Integer.parseInt(p[0]), Integer.parseInt(p[1]));

        } else if (msg.startsWith("ESTADO_ADVERSARIO:")) {
            if (listener != null) listener.aoEstadoAdversario(deserialMapa(msg.substring(18)));

        } else if (msg.startsWith("ESTADO_PROPRIO:")) {
            if (listener != null) listener.aoEstadoProprio(deserialMapa(msg.substring(15)));

        } else if (msg.startsWith("ERRO:")) {
            if (listener != null) listener.aoErro(msg.substring(5));
        }
    }

    /** Deserializa 100 valores separados por vírgula numa grelha 10×10. */
    private int[][] deserialMapa(String s) {
        int[][] m = new int[10][10];
        String[] v = s.split(",");
        int i = 0;
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++)
                if (i < v.length) {
                    try { m[r][c] = Integer.parseInt(v[i++]); }
                    catch (NumberFormatException e) {}
                }
        return m;
    }

    // ── Getters / fechar ─────────────────────────────────────────────

    public int getNumeroJogador() { return numeroJogador; }

    /** Fecha o socket. Deve ser chamado sempre após enviarSair() ou enviarRender(). */
    public void fechar() {
        try { if (socket != null) socket.close(); } catch (IOException e) {}
    }
}