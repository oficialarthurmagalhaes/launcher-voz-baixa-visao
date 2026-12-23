package br.alovo;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Acha o contato pelo nome falado. Na dúvida, não devolve ninguém. Java puro. */
public class Buscador {

    public static List<Contato> achar(List<Contato> todos, String nome) {
        List<Contato> melhores = new ArrayList<Contato>();
        String[] q = palavras(nome);
        if (q.length == 0 || todos == null) return melhores;
        int melhor = 1;
        for (Contato c : todos) {
            int p = pontos(q, palavras(c.nome));
            if (p > melhor) {
                melhor = p;
                melhores.clear();
            }
            if (p == melhor) melhores.add(c);
        }
        return melhores;
    }

    private static int pontos(String[] q, String[] n) {
        if (n.length == 0) return 0;
        String qj = juntar(q), nj = juntar(n);
        if (qj.equals(nj)) return 100;
        if (contem(q, n, 0)) return 90;
        if (som(qj).equals(som(nj))) return 85;
        if (contem(q, n, 1)) return 80;
        if (contem(q, n, 2)) return 60;
        return 0;
    }

    /** toda palavra falada precisa estar no nome. nivel: 0 igual, 1 mesmo som, 2 parecida */
    private static boolean contem(String[] q, String[] n, int nivel) {
        boolean[] usada = new boolean[n.length];
        for (String a : q) {
            boolean achou = false;
            for (int i = 0; i < n.length && !achou; i++) {
                if (usada[i]) continue;
                String b = n[i];
                boolean igual = a.equals(b)
                        || (nivel >= 1 && som(a).equals(som(b)))
                        || (nivel >= 2 && parecida(som(a), som(b)));
                if (igual) {
                    usada[i] = true;
                    achou = true;
                }
            }
            if (!achou) return false;
        }
        return true;
    }

    /** nomes curtos (Saulo, Paulo) nunca são "parecidos" */
    private static boolean parecida(String a, String b) {
        int menor = Math.min(a.length(), b.length());
        if (menor < 6) return false;
        // Fernando x Fernanda, Daniel x Daniela: são pessoas diferentes
        if (genero(a, b) || genero(b, a)) return false;
        return distancia(a, b) <= (menor >= 9 ? 2 : 1);
    }

    private static boolean genero(String a, String b) {
        if (!a.endsWith("a")) return false;
        String raiz = a.substring(0, a.length() - 1);
        return b.equals(raiz) || b.equals(raiz + "o") || b.equals(raiz + "e");
    }

    /** grafias que soam igual: Arthur/Artur, Luiz/Luis, Thiago/Tiago */
    private static String som(String s) {
        return s.replace("th", "t").replace("ph", "f").replace('y', 'i').replace('w', 'v')
                .replace('z', 's').replaceAll("^h", "").replaceAll("(.)\\1+", "$1");
    }

    private static int distancia(String a, String b) {
        int[] ant = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) ant[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] at = new int[b.length() + 1];
            at[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int troca = ant[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                at[j] = Math.min(troca, Math.min(ant[j] + 1, at[j - 1] + 1));
            }
            ant = at;
        }
        return ant[b.length()];
    }

    private static String[] palavras(String s) {
        if (s == null) return new String[0];
        String t = Comando.semAcentos(s.toLowerCase(new Locale("pt", "BR")))
                .replaceAll("[^a-z0-9]+", " ").trim();
        List<String> r = new ArrayList<String>();
        for (String p : t.split(" ")) {
            if (p.length() > 0 && !p.matches("(o|a|os|as|de|da|do|das|dos|meu|minha)")) r.add(p);
        }
        return r.toArray(new String[0]);
    }

    private static String juntar(String[] p) {
        StringBuilder b = new StringBuilder();
        for (String s : p) b.append(s);
        return b.toString();
    }
}
