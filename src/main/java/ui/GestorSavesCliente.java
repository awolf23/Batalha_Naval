package ui;

import java.io.*;
import java.util.*;

/**
 * Gere o ficheiro local de jogos guardados no lado do cliente.
 *
 * O servidor guarda o estado completo do jogo (GestorSaves).
 * Esta classe guarda apenas os metadados necessários para popular
 * a lista "Carregar jogo" no menu — o cliente não tem acesso direto
 * aos ficheiros do servidor.
 *
 * Ficheiro: saves_local.txt (na pasta de trabalho da aplicação)
 * Formato:  uma linha por save, campos separados por "|":
 *   id | oponente | turno | data | ip | porta | nome
 *
 * Exemplo:
 *   g_8a3f|Manel|T07|22 Mai 14:30|localhost|12345|Maria
 */
public class GestorSavesCliente {

    private static final String FICHEIRO = "saves_local.txt";

    /**
     * Guarda ou atualiza uma entrada no ficheiro local.
     * Se já existir um save com o mesmo ID, substitui-o (evita duplicados).
     *
     * @param id       ID do save gerado pelo servidor (ex: "g_8a3f")
     * @param oponente nome do adversário
     * @param turno    label da ronda (ex: "T07")
     * @param data     data formatada (ex: "22 Mai 14:30")
     * @param ip       endereço do servidor para reconectar
     * @param porta    porta do servidor
     * @param nome     nome do próprio jogador
     */
    public static void guardarEntrada(String id, String oponente, String turno,
                                      String data, String ip, int porta, String nome) {
        // Lê as entradas existentes para evitar duplicados
        List<String[]> entradas = lerEntradas();
        entradas.removeIf(e -> e[0].equals(id));
        entradas.add(new String[]{ id, oponente, turno, data, ip, String.valueOf(porta), nome });

        try (PrintWriter pw = new PrintWriter(new FileWriter(FICHEIRO))) {
            for (String[] e : entradas)
                pw.println(String.join("|", e));
        } catch (IOException ex) {
            System.err.println("Erro ao guardar entrada local: " + ex.getMessage());
        }
    }

    /**
     * Lê todas as entradas do ficheiro local.
     * Usado pelo PainelMenu para popular a lista de jogos guardados.
     *
     * @return lista de arrays com os campos de cada save,
     *         ou lista vazia se o ficheiro não existir.
     */
    public static List<String[]> lerEntradas() {
        List<String[]> lista = new ArrayList<>();
        File f = new File(FICHEIRO);
        if (!f.exists()) return lista;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String linha;
            while ((linha = br.readLine()) != null) {
                String[] p = linha.split("\\|");
                if (p.length >= 7) lista.add(p); // ignora linhas mal formadas
            }
        } catch (IOException e) {
            System.err.println("Erro ao ler saves locais: " + e.getMessage());
        }
        return lista;
    }
}