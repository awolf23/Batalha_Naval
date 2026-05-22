package rede;

import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {
    private Socket socket;
    private int numeroJogador;
    private GameServer servidor;
    private PrintWriter out;
    private BufferedReader in;

    public ClientHandler(Socket socket, int numeroJogador, GameServer servidor) throws IOException {
        this.socket = socket;
        this.numeroJogador = numeroJogador;
        this.servidor = servidor;
        this.out = new PrintWriter(socket.getOutputStream(), true);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
    }

    public int getNumeroJogador() {
        return numeroJogador;
    }

    @Override
    public void run() {
        try {
            enviarMensagem("BEM_VINDO:" + numeroJogador);

            String mensagem;
            while ((mensagem = in.readLine()) != null) {
                System.out.println("Jogador " + numeroJogador + ": " + mensagem);

                if (mensagem.startsWith("TABULEIRO:")) {
                    servidor.receberTabuleiro(numeroJogador, mensagem.substring(10));

                } else if (mensagem.startsWith("NOME:")) {
                    // Cliente pode enviar o seu nome: NOME:António
                    servidor.registarNome(numeroJogador, mensagem.substring(5));

                } else if (mensagem.startsWith("TIRO:")) {
                    servidor.processarTiro(numeroJogador, mensagem.substring(5));

                } else if (mensagem.equals("GUARDAR")) {
                    servidor.guardarJogo(numeroJogador);

                } else if (mensagem.startsWith("CARREGAR:")) {
                    servidor.carregarJogo(numeroJogador, mensagem.substring(9));
                }
            }
        } catch (IOException e) {
            System.err.println("Jogador " + numeroJogador + " desconectado: " + e.getMessage());
        } finally {
            fechar();
        }
    }

    public void enviarMensagem(String msg) {
        out.println(msg);
    }

    private void fechar() {
        try {
            socket.close();
        } catch (IOException e) {
        }
        servidor.clienteDesconectado(numeroJogador);
    }
}