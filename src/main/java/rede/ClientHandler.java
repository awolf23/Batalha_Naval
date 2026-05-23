package rede;

import java.io.*;
import java.net.*;

/**
 * Gere a comunicação com um cliente individual.
 *
 * Cada instância corre numa thread própria e trata as mensagens
 * recebidas do cliente, delegando a lógica ao GameServer.
 *
 * Protocolo de mensagens recebidas:
 *   NOME:nome           — regista o nome do jogador
 *   TABULEIRO:dados     — envia o tabuleiro posicionado (jogo novo)
 *   TIRO:coord          — efetua um tiro (ex: TIRO:A5)
 *   GUARDAR             — pede para guardar o estado do jogo
 *   CARREGAR:id         — pede para retomar um jogo guardado
 *   RENDER              — desiste; adversário vence
 *   SAIR                — avisa saída voluntária (sem auto-save ao desconectar)
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final int numeroJogador;
    private final GameServer servidor;
    private PrintWriter out;
    private BufferedReader in;

    public ClientHandler(Socket socket, int numeroJogador, GameServer servidor) throws IOException {
        this.socket        = socket;
        this.numeroJogador = numeroJogador;
        this.servidor      = servidor;
        this.out           = new PrintWriter(socket.getOutputStream(), true);
        this.in            = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    @Override
    public void run() {
        try {
            // Informa o cliente do seu número de jogador (1 ou 2)
            enviarMensagem("BEM_VINDO:" + numeroJogador);

            String mensagem;
            while ((mensagem = in.readLine()) != null) {
                System.out.println("Jogador " + numeroJogador + ": " + mensagem);

                if (mensagem.startsWith("NOME:")) {
                    // Regista o nome para usar nos saves e nas mensagens NOME_ADVERSARIO
                    servidor.registarNome(numeroJogador, mensagem.substring(5));

                } else if (mensagem.startsWith("TABULEIRO:")) {
                    // Tabuleiro posicionado — servidor valida e inicia o jogo quando ambos chegam
                    servidor.receberTabuleiro(numeroJogador, mensagem.substring(10));

                } else if (mensagem.startsWith("TIRO:")) {
                    // Coordenada do tiro (ex: A5, J10)
                    servidor.processarTiro(numeroJogador, mensagem.substring(5));

                } else if (mensagem.equals("GUARDAR")) {
                    // Pedido explícito de save — só o jogador que pediu recebe confirmação
                    servidor.guardarJogo(numeroJogador);

                } else if (mensagem.startsWith("CARREGAR:")) {
                    // Pedido de retoma — jogo restaura quando ambos enviarem o mesmo ID
                    servidor.carregarJogo(numeroJogador, mensagem.substring(9));

                } else if (mensagem.equals("RENDER")) {
                    // Desistência — adversário é declarado vencedor
                    servidor.jogadorRendeu(numeroJogador);

                } else if (mensagem.equals("SAIR")) {
                    // Saída voluntária — regista antes de fechar o socket
                    // para que clienteDesconectado não acione o auto-save
                    servidor.registarSaidaVoluntaria(numeroJogador);
                }
            }
        } catch (IOException e) {
            System.err.println("Jogador " + numeroJogador + " desconectado: " + e.getMessage());
        } finally {
            // Notifica o servidor — decide se guarda automaticamente consoante o contexto
            fechar();
        }
    }

    public void enviarMensagem(String msg) { out.println(msg); }

    public int getNumeroJogador() { return numeroJogador; }

    private void fechar() {
        try { socket.close(); } catch (IOException e) {}
        servidor.clienteDesconectado(numeroJogador);
    }
}