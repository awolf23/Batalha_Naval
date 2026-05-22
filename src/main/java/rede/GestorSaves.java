package rede;

import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

/**
 * Gere os ficheiros de jogo guardado no servidor.
 * Formato: chave=valor por linha, em saves/gameId.txt
 */
public class GestorSaves {

    private static final String DIR = "saves";

    /** Guarda o estado completo do jogo. Devolve o ID gerado, ou null se falhar. */
    public static String guardar(int[][] grelhaOriginal1, int[][] grelhaAtual1,
                                 int[][] grelhaOriginal2, int[][] grelhaAtual2,
                                 int turno, int ronda, int tirosNoTurno,
                                 String nome1, String nome2) {
        new File(DIR).mkdirs();
        String id = "g_" + String.format("%04x", (int)(Math.random() * 0xFFFF));

        try (PrintWriter pw = new PrintWriter(new FileWriter(DIR + "/" + id + ".txt"))) {
            pw.println("ID="           + id);
            pw.println("DATA="         + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd MMM HH:mm")));
            pw.println("NOME1="        + nome1);
            pw.println("NOME2="        + nome2);
            pw.println("TURNO="        + turno);
            pw.println("RONDA="        + ronda);
            pw.println("TIROS="        + tirosNoTurno);
            pw.println("ORIG1="        + serial(grelhaOriginal1));
            pw.println("ATUAL1="       + serial(grelhaAtual1));
            pw.println("ORIG2="        + serial(grelhaOriginal2));
            pw.println("ATUAL2="       + serial(grelhaAtual2));
        } catch (IOException e) {
            System.err.println("Erro ao guardar: " + e.getMessage());
            return null;
        }
        return id;
    }

    /** Carrega um save pelo ID. Devolve mapa de propriedades, ou null se não existir. */
    public static Map<String, String> carregar(String id) {
        File f = new File(DIR + "/" + id + ".txt");
        if (!f.exists()) return null;

        Map<String, String> m = new LinkedHashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linha;
            while ((linha = br.readLine()) != null) {
                int eq = linha.indexOf('=');
                if (eq > 0) m.put(linha.substring(0, eq), linha.substring(eq + 1));
            }
        } catch (IOException e) {
            System.err.println("Erro ao carregar: " + e.getMessage());
            return null;
        }
        return m;
    }

    public static String serial(int[][] g) {
        StringBuilder sb = new StringBuilder();
        for (int[] row : g) for (int v : row) sb.append(v).append(',');
        return sb.toString();
    }

    public static int[][] deserial(String s) {
        int[][] g = new int[10][10];
        String[] v = s.split(",");
        int i = 0;
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 10; c++)
                if (i < v.length) { try { g[r][c] = Integer.parseInt(v[i++]); } catch (NumberFormatException e) {} }
        return g;
    }
}