package br.alovo;

import java.util.List;

/** Decide em que botão do WhatsApp tocar. Java puro, para dar para testar. */
public final class BotaoLigar {
    public static final int ESPERAR = -1;

    /** Um pedaço da tela do WhatsApp. */
    public static final class No {
        public String id = "";
        public String texto = "";
        public String descricao = "";
        public int meioY;
        public boolean clicavel;       // ele ou alguém acima dele
        public boolean naLista;        // dentro da lista de mensagens
        public boolean janelaPrincipal = true;
    }

    private static final String VOZ_ID = "(menuitem_conversations_voice_call|voice_call_btn|audio_call|action_voice_call"
            + "|call_voice_btn|conversation_voice_call_btn|voice_call|audio_call_btn)";
    private static final String VIDEO_ID = "(menuitem_conversations_video_call|video_call_btn|video_call|action_video_call"
            + "|call_video_btn|conversation_video_call_btn)";
    private static final String MENU_ID = "(call_btn|menuitem_conversations_call|menuitem_call|conversation_call_btn"
            + "|call_menu_btn|action_call)";
    private static final String VOZ = "((fazer |iniciar )?(ligacao|chamada) de (voz|audio)|(start )?(voice|audio) call|voz|voice"
            + "|(ligar|ligacao|chamada) (pelo|no|do|via) whatsapp|whatsapp call)";
    private static final String VIDEO = "((fazer |iniciar )?(ligacao|chamada) de video|(start )?video call|video)";
    private static final String MENU = "(ligar|ligacao|ligacoes|chamada|chamadas|call|calls)";
    private static final String CONFIRMA = "(ligar|iniciar|iniciar ligacao|ligar agora|call|start call|start)";

    private BotaoLigar() {
    }

    /** A conversa aberta é mesmo da pessoa? Compara o título com o nome ou o número. */
    public static boolean conversaCerta(List<No> nos, String nome, String numero) {
        String n = limpar(nome);
        String fim = fim(numero);
        for (No no : nos) {
            if (!no.janelaPrincipal || no.naLista || !sufixo(no.id).equals("conversation_contact_name")) continue;
            String t = limpar(no.texto);
            if (t.length() > 0 && t.equals(n)) return true;
            if (fim.length() == 8 && fim.equals(fim(no.texto))) return true;
        }
        return false;
    }

    /** Primeiro toque: botão no alto da conversa. Devolve o índice ou ESPERAR. */
    public static int noTopo(List<No> nos, boolean video, int altura) {
        int menu = ESPERAR;
        for (int i = 0; i < nos.size(); i++) {
            No no = nos.get(i);
            if (!no.janelaPrincipal || no.naLista || !no.clicavel || no.meioY > altura / 5) continue;
            String id = sufixo(no.id);
            String r = rotulo(no);
            if (id.matches(video ? VIDEO_ID : VOZ_ID) || r.matches(video ? VIDEO : VOZ)) return i;
            if (menu == ESPERAR && (id.matches(MENU_ID) || r.matches(MENU) || abreMenu(no))) menu = i;
        }
        return menu;
    }

    /**
     * Janela "Ligar para Fulano?" do WhatsApp, que pode vir antes de qualquer toque.
     * Só responde se o nome ou o número da pergunta for o da pessoa pedida.
     */
    public static int pergunta(List<No> nos, String nome, String numero, boolean video, int altura) {
        String n = limpar(nome);
        String fim = fim(numero);
        for (No no : nos) {
            String t = limpar(no.texto);
            if (no.naLista || !t.matches("(ligar para|call) .+")) continue;
            boolean certa = (n.length() > 0 && (t.equals("ligar para " + n) || t.equals("call " + n)))
                    || (fim.length() == 8 && fim.equals(fim(no.texto)));
            if (certa) return confirmar(nos, video, altura);
        }
        return ESPERAR;
    }

    /** Depois do primeiro toque: opção do menu ou confirmação. */
    public static int confirmar(List<No> nos, boolean video, int altura) {
        int confirma = ESPERAR;
        int barra = fimDaBarra(nos, altura);
        for (int i = 0; i < nos.size(); i++) {
            No no = nos.get(i);
            if (no.naLista) continue;
            // na barra do alto está o botão que já foi tocado; o menu abre logo abaixo dela
            if (no.janelaPrincipal && no.meioY <= barra) continue;
            String r = rotulo(no);
            if (r.matches(video ? VIDEO : VOZ)) return i;
            if (confirma == ESPERAR && no.clicavel && r.matches(CONFIRMA)
                    && (!no.janelaPrincipal || sufixo(no.id).equals("button1"))) confirma = i;
        }
        return confirma;
    }

    /** Descrições como "Opções de ligação" ou "Ligar para a empresa". */
    private static boolean abreMenu(No no) {
        if (sufixo(no.id).startsWith("conversation_contact")) return false;
        String d = " " + limpar(no.descricao) + " ";
        return d.matches(".* (ligar|ligacao|ligacoes|chamada|chamadas|call|calls) .*")
                && !d.matches(".* (video|link|grupo|group) .*");
    }

    /** Até onde vai a barra do alto: pelo nome da pessoa ou, sem ele, uma medida segura. */
    private static int fimDaBarra(List<No> nos, int altura) {
        for (No no : nos) {
            if (no.janelaPrincipal && sufixo(no.id).equals("conversation_contact_name")) {
                return no.meioY + altura / 22;
            }
        }
        return altura / 11;
    }

    /** É uma opção de ligação? Usado só para anotar o que havia na tela se falhar. */
    public static boolean falaDeLigacao(No no) {
        return (" " + rotulo(no) + " ").matches(".* (ligar|ligacao|chamada|call|voz|voice) .*");
    }

    private static String rotulo(No no) {
        String t = limpar(no.texto);
        return t.length() > 0 ? t : limpar(no.descricao);
    }

    private static String sufixo(String id) {
        return id == null ? "" : id.substring(id.lastIndexOf('/') + 1);
    }

    private static String limpar(String s) {
        if (s == null) return "";
        return Comando.semAcentos(s.toLowerCase()).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    private static String fim(String s) {
        String n = s == null ? "" : s.replaceAll("[^0-9]", "");
        return n.length() > 8 ? n.substring(n.length() - 8) : n;
    }
}
