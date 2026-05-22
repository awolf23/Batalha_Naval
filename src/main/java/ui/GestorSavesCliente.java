package ui;

import java.io.*;
import java.util.*;

/**
 * Guarda localmente a lista de jogos guardados (ID + metadados para o menu).
 * Ficheiro: saves_local.txt, uma linha por jogo: id|oponente|turno|data|ip|porta|nome
 */
public class GestorSavesCliente {

    private static final String FICHEIRO = "saves_local.txt";

    public static void guardarEntrada(String id, String oponente, String turno,
                                      String data, String ip, int porta, String nome) {
        // Lê entradas existentes (evita duplicados)
        List<String[]> entradas = lerEntradas();
        entradas.removeIf(e -> e[0].equals(id)); // remove se já existia
        entradas.add(new String[]{ id, oponente, turno, data, ip, String.valueOf(porta), nome });

        try (PrintWriter pw = new PrintWriter(new FileWriter(FICHEIRO))) {
            for (String[] e : entradas)
                pw.println(String.join("|", e));
        } catch (IOException ex) {
            System.err.println("Erro ao guardar entrada local: " + ex.getMessage());
        }
    }

    public static List<String[]> lerEntradas() {
        List<String[]> lista = new ArrayList<>();
        File f = new File(FICHEIRO);
        if (!f.exists()) return lista;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linha;
            while ((linha = br.readLine()) != null) {
                String[] p = linha.split("\\|");
                if (p.length >= 7) lista.add(p);
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler saves locais: " + e.getMessage());
        }
        return lista;
    }
}