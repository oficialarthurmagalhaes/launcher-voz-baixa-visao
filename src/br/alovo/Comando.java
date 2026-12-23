package br.alovo;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Entende a frase falada. Java puro. */
public class Comando {
    public enum Tipo {
        LIGAR, LIGAR_WHATSAPP, VIDEO_WHATSAPP, CONVERSA_WHATSAPP, DISCAR, EMERGENCIA,
        ABRIR_TELEFONE, ABRIR_WHATSAPP, ABRIR_YOUTUBE, BUSCAR_YOUTUBE, ABRIR_CAMERA,
        ABRIR_FOTOS, ABRIR_CONFIGURACOES, ABRIR_AJUSTES, HORAS, BATERIA, QUEM_LIGOU, LER_MENSAGENS, AJUDA, CANCELAR, DESCONHECIDO
    }

    public final Tipo tipo;
    public final String alvo;

    private Comando(Tipo tipo, String alvo) {
        this.tipo = tipo;
        this.alvo = alvo;
    }

    private static final String WHATS = "(whatsapp|whats app|what s app|what s|whatsap|whats|watsapp|watsap|zap zap|zapzap|zap|wpp)";
    private static final String YOUTUBE = "(youtube|you tube|iutube|iutubi|utube|yutube)";
    private static final String VERBO_LIGAR = "(ligar|liga|ligue|telefonar|telefona|telefone(?= (para|pra|pro) )|chamar|chama|chame|discar|disca|disque|falar com|fala com)";

    public static Comando interpretar(String frase) {
        // "orig" mantém os acentos; "f" é a mesma frase sem acentos, palavra por palavra
        String orig = limpar(frase);
        String f = semAcentos(orig);

        // tira enrolação do começo e do fim
        String antes;
        do {
            antes = f;
            Matcher m = Pattern.compile("^(ok google|oi|ei|por favor|eu quero|eu queria|quero|queria|eu preciso|preciso de|preciso|pode|voce pode|me|agora|ai|entao) ").matcher(f);
            if (m.find()) {
                orig = cortarInicio(orig, contar(m.group()));
                f = semAcentos(orig);
            }
            m = Pattern.compile(" (por favor|agora|pra mim|para mim|ai)$").matcher(f);
            if (m.find()) {
                orig = cortarFim(orig, contar(m.group()));
                f = semAcentos(orig);
            }
        } while (!antes.equals(f));

        if (f.length() == 0) return novo(Tipo.DESCONHECIDO, "");

        if (f.matches("(cancelar|cancela|cancele|parar|para|pare|chega|deixa|deixa pra la|esquece|nao|sair|voltar|volta|fechar)"))
            return novo(Tipo.CANCELAR, "");
        if (f.matches("(ajuda|ajudar|me ajuda|o que (voce )?(faz|sabe fazer)|o que (eu )?posso (falar|dizer)|como funciona)"))
            return novo(Tipo.AJUDA, "");
        // configurações = do celular; ajustes = do próprio Alô Vô
        if (f.matches("(((abrir|abre|abra|entrar|entra|ir|vai|mostrar|mostra|acessar|acessa)( (em|no|na|nos|nas|para|pra))?) )?"
                + "((o|a|os|as) )?((app|aplicativo|tela|menu) (de|das|dos) )?"
                + "(ajuste|ajustes|((configuracao|configuracoes) (do|desse|deste) (alo vo|alo|app|aplicativo|launcher)))"
                + "( (do|desse|deste) (alo vo|alo|app|aplicativo|launcher))?"))
            return novo(Tipo.ABRIR_AJUSTES, "");
        if (f.matches("(((abrir|abre|abra|entrar|entra|ir|vai|mostrar|mostra|acessar|acessa)( (em|no|na|nos|nas|para|pra))?) )?"
                + "((o|a|os|as) )?((app|aplicativo|tela|menu) (de|das|dos) )?(configuracao|configuracoes|configurar|definicoes)"
                + "( (do|deste|desse) (celular|telefone|aparelho|android|sistema))?"))
            return novo(Tipo.ABRIR_CONFIGURACOES, "");
        if (f.matches("((me )?(diz|fala|ver|saber) )?(as )?(que )?horas?( sao| e| sao agora)?")
                || f.matches("(que hora e|que horas tem)"))
            return novo(Tipo.HORAS, "");
        if (f.matches(".*\\bbateria\\b.*") && !f.matches(".*\\b" + YOUTUBE + "\\b.*")
                && !f.matches("^" + VERBO_LIGAR + "\\b.*"))
            return novo(Tipo.BATERIA, "");
        if (f.matches(".*\\bquem (foi que )?(me )?ligou\\b.*")
                || f.matches(".*\\b(ligacao|ligacoes|chamada|chamadas) perdidas?\\b.*")
                || f.matches("(perdi (uma )?(ligacao|chamada))"))
            return novo(Tipo.QUEM_LIGOU, "");
        if (f.matches("(ler|le|leia|ouvir|escutar|ver)( (a|as|minha|minhas))? (mensagem|mensagens)( (do|no) " + WHATS + ")?")
                || f.matches("(quem (me )?mandou mensagem|tem (alguma )?mensagem( nova)?|mensagens)"))
            return novo(Tipo.LER_MENSAGENS, "");

        // emergência: só quando o pedido é claramente isso
        String e = f.replaceFirst("^(ligar|liga|ligue|chamar|chama|chame|telefonar|telefona|discar|disca) ", "")
                .replaceFirst("^(para|pra|pro|ao) ", "")
                .replaceFirst("^(o|a|os|as|um|uma) ", "");
        // "ligar para a Socorro" é uma pessoa; "socorro" e "chamar socorro" são emergência
        if (f.matches("(ligar|liga|ligue|telefonar|telefona) (para|pra) (a|dona|a dona) socorro"))
            return novo(Tipo.LIGAR, "socorro");
        if (e.matches("(samu|ambulancia|emergencia|192|socorro( socorro)*)")) return novo(Tipo.EMERGENCIA, "192");
        if (e.matches("(policia|190)")) return novo(Tipo.EMERGENCIA, "190");
        if (e.matches("(bombeiro|bombeiros|corpo de bombeiros|193)")) return novo(Tipo.EMERGENCIA, "193");

        if (f.matches(".*\\b" + YOUTUBE + "\\b.*")) {
            String busca = tirar(orig, "\\b(no|na|do|pelo|em|o) " + YOUTUBE + "\\b");
            busca = tirar(busca, "\\b" + YOUTUBE + "\\b");
            busca = tirar(busca, "^(abrir|abre|abra|ver|assistir|assiste|tocar|toca|toque|procurar|procura|procure|colocar|coloca|coloque|botar|bota|bote|pesquisar|pesquisa|pesquise|buscar|busca|busque|ouvir|escutar|entrar|entra)\\b");
            busca = tirar(busca, "^(no|na|o|um|uma|por)\\b");
            return busca.length() == 0 ? novo(Tipo.ABRIR_YOUTUBE, "") : novo(Tipo.BUSCAR_YOUTUBE, busca);
        }
        if (f.matches("(tocar|toca|toque|ouvir|escutar) .+")) {
            String busca = tirar(tirar(orig, "^\\S+"), "^(o|um|uma)\\b");
            return novo(Tipo.BUSCAR_YOUTUBE, busca);
        }

        String g = f.replaceFirst("^(abrir|abre|abra|ver|ve|mostrar|mostra|entrar|entra) ", "")
                .replaceFirst("^(no|na|em) ", "")
                .replaceFirst("^(o|a|os|as|minha|minhas|meu|meus) ", "");
        if (g.matches("(camera|maquina fotografica)") || f.matches("(tirar|tira|tire|bater|bate) (uma |um )?(foto|retrato|selfie)"))
            return novo(Tipo.ABRIR_CAMERA, "");
        if (g.matches("(foto|fotos|galeria|galeria de fotos|retratos|imagens)")) return novo(Tipo.ABRIR_FOTOS, "");
        if (g.matches("(video|videos)")) return novo(Tipo.ABRIR_YOUTUBE, "");
        if (g.matches(WHATS)) return novo(Tipo.ABRIR_WHATSAPP, "");
        if (g.matches("(telefone|telefonar|ligar|liga|ligacao|discar|fazer (uma )?(ligacao|chamada))")) return novo(Tipo.ABRIR_TELEFONE, "");

        boolean whats = f.matches(".*\\b" + WHATS + "\\b.*");
        boolean video = f.matches(".*\\b(video|videochamada)\\b.*");
        boolean mensagem = f.matches(".*\\b(mensagem|recado|conversa|conversar)\\b.*")
                || f.matches("(escrever|escreve|escreva) .*");
        boolean ligar = f.matches("^" + VERBO_LIGAR + "\\b.*") || f.matches(".*\\b(ligacao|chamada|videochamada)\\b.*");

        // o que sobra é o nome
        String alvo = tirar(orig, "\\b(pelo|pela|no|na|do|por|de|em|via|com|usando)( (o|aplicativo|app))* " + WHATS + "\\b");
        alvo = tirar(alvo, "\\b" + WHATS + "\\b");
        alvo = tirar(alvo, "\\b(video chamada|videochamada|chamada de video|chamada de vídeo|chamada de voz|chamada de vidio)\\b");
        alvo = tirar(alvo, "\\b(por|de|em|com) (video|vídeo)\\b");
        if (mensagem) {
            alvo = tirar(alvo, "^(mandar|manda|mande|enviar|envia|envie|escrever|escreve|escreva|abrir|abre|fazer|faz)\\b");
            alvo = tirar(alvo, "^(um|uma|a)\\b");
            alvo = tirar(alvo, "\\b(mensagem|recado|conversa|conversar)\\b");
        }
        alvo = tirar(alvo, "^" + VERBO_LIGAR.replace("(?= (para|pra|pro) )", "") + "\\b");
        alvo = tirar(alvo, "^(fazer|faz|faça|faca)\\b");
        alvo = tirar(alvo, "^(um|uma)\\b");
        alvo = tirar(alvo, "\\b(ligação|ligacao|chamada|video|vídeo)\\b");
        do {
            antes = alvo;
            alvo = tirar(alvo, "^(para|pra|pro|com|ao|à|o|a|de|do|da|no|na|um|uma)(?= |$)");
            alvo = tirar(alvo, "(?<= |^)(no|pelo|pela|por|de|em)$");
        } while (!antes.equals(alvo));

        if (ligar && alvo.matches("[0-9 ]+")) {
            String n = alvo.replace(" ", "");
            if (n.length() >= 3) return novo(Tipo.DISCAR, n);
        }
        Tipo t;
        if (video) t = Tipo.VIDEO_WHATSAPP;
        else if (mensagem) t = Tipo.CONVERSA_WHATSAPP;
        else if (ligar) t = whats ? Tipo.LIGAR_WHATSAPP : Tipo.LIGAR;
        else if (whats) t = Tipo.CONVERSA_WHATSAPP;
        else return novo(Tipo.DESCONHECIDO, orig);

        if (alvo.length() == 0) {
            return novo(whats || video || mensagem ? Tipo.ABRIR_WHATSAPP : Tipo.ABRIR_TELEFONE, "");
        }
        return novo(t, alvo);
    }

    private static Comando novo(Tipo t, String alvo) {
        return new Comando(t, alvo);
    }

    /** minúsculas, sem pontuação, um espaço entre palavras */
    private static String limpar(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFC).toLowerCase(new Locale("pt", "BR"))
                .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    static String semAcentos(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }

    /** remove o padrão; o limite de palavra considera letras acentuadas */
    private static String tirar(String s, String regex) {
        // cada \\b vira "sem letra antes" ou "sem letra depois"
        StringBuilder r = new StringBuilder();
        String[] partes = regex.split("\\\\b", -1);
        for (int i = 0; i < partes.length; i++) {
            r.append(partes[i]);
            if (i < partes.length - 1) {
                String prox = partes[i + 1];
                boolean abre = prox.length() > 0 && !prox.startsWith(" ") && !prox.startsWith("$");
                r.append(abre ? "(?<![\\p{L}\\p{N}])" : "(?![\\p{L}\\p{N}])");
            }
        }
        return s.replaceAll(r.toString(), " ").replaceAll(" +", " ").trim();
    }

    private static int contar(String trecho) {
        return trecho.trim().split(" ").length;
    }

    private static String cortarInicio(String s, int n) {
        for (int i = 0; i < n; i++) s = s.substring(s.indexOf(' ') + 1);
        return s;
    }

    private static String cortarFim(String s, int n) {
        for (int i = 0; i < n; i++) s = s.substring(0, s.lastIndexOf(' '));
        return s;
    }
}
