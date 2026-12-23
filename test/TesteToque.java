import br.alovo.BotaoLigar;
import br.alovo.BotaoLigar.No;
import java.util.*;

public class TesteToque {
    static int ok, total;
    static No no(String id, String t, String d, int y, boolean clica, boolean principal) {
        No n = new No(); n.id = id.isEmpty() ? "" : "com.whatsapp:id/" + id; n.texto = t; n.descricao = d;
        n.meioY = y; n.clicavel = clica; n.janelaPrincipal = principal; return n;
    }
    static void ver(String nome, Object a, Object b) {
        total++; if (a.equals(b)) ok++; else System.out.println("FALHOU " + nome + ": " + a + " != " + b);
    }
    public static void main(String[] a) {
        int H = 2712;
        No voltar = no("back", "", "Voltar", 200, true, true), titulo = no("conversation_contact_name", "Alcione Barros", "", 200, true, true);
        No voz = no("", "", "Ligação de voz", 200, true, true), vid = no("", "", "Ligação de vídeo", 200, true, true);
        No menu = no("", "", "Ligar", 200, true, true), mais = no("", "", "Mais opções", 200, true, true);
        List<No> antiga = Arrays.asList(voltar, titulo, vid, voz, mais);
        ver("pessoa certa", BotaoLigar.conversaCerta(antiga, "alcione barros ", "x"), true);
        ver("outra pessoa", BotaoLigar.conversaCerta(antiga, "Alcione", "63 90000-5438"), false);
        ver("pelo número", BotaoLigar.conversaCerta(Arrays.asList(no("conversation_contact_name", "+55 63 0000-5438", "", 200, true, true)), "Zé", "63900005438"), true);
        ver("nome fora do título", BotaoLigar.conversaCerta(Arrays.asList(no("outro", "Alcione Barros", "", 900, true, true)), "Alcione Barros", ""), false);
        ver("voz", BotaoLigar.noTopo(antiga, false, H), 3);
        ver("video", BotaoLigar.noTopo(antiga, true, H), 2);
        ver("menu", BotaoLigar.noTopo(Arrays.asList(voltar, titulo, menu, mais), false, H), 2);
        ver("só vídeo não serve para voz", BotaoLigar.noTopo(Arrays.asList(voltar, titulo, vid), false, H), -1);
        ver("por id", BotaoLigar.noTopo(Arrays.asList(no("voice_call_btn", "", "", 200, true, true)), false, H), 0);
        No cancelar = no("", "Cancelar", "", 1500, true, false), ligar = no("", "Ligar", "", 1500, true, false);
        ver("confirmação", BotaoLigar.confirmar(Arrays.asList(voz, cancelar, ligar), false, H), 2);
        ver("opção do menu", BotaoLigar.confirmar(Arrays.asList(menu, no("", "Vídeo", "", 500, true, false), no("", "Voz", "", 400, true, false)), false, H), 2);
        ver("não repete o topo", BotaoLigar.confirmar(antiga, false, H), -1);
        ver("microfone de áudio não é ligação", BotaoLigar.confirmar(Arrays.asList(no("voice_note_btn", "", "Mensagem de voz", 2500, true, true)), false, H), -1);
        ver("encerrar não é confirmar", BotaoLigar.confirmar(Arrays.asList(no("end_call_button", "", "Encerrar ligação", 2400, true, true)), false, H), -1);
        // medidas do print de uma conta comercial (menu logo abaixo da barra)
        int A = 2576;
        No tit = no("conversation_contact_name", "Arthur Magalhães BUSINESS", "", 167, true, true);
        No tel = no("", "", "Opções de ligação", 195, true, true);
        for (boolean junto : new boolean[]{true, false}) {
            for (boolean clica : new boolean[]{true, false}) {
                List<No> m = Arrays.asList(tit, tel, no("title", "Ligação de voz", "", 368, clica, junto),
                        no("title", "Ligação de vídeo", "", 535, clica, junto), no("title", "Enviar link de ligação", "", 735, clica, junto));
                ver("comercial: voz " + junto + clica, BotaoLigar.confirmar(m, false, A), 2);
                ver("comercial: vídeo " + junto + clica, BotaoLigar.confirmar(m, true, A), 3);
            }
        }
        ver("comercial: abre o menu", BotaoLigar.noTopo(Arrays.asList(tit, tel, mais), false, A), 1);
        ver("nome com 'call' não é botão", BotaoLigar.noTopo(Arrays.asList(no("conversation_contact", "", "Call Center", 195, true, true)), false, A), -1);
        ver("link não é ligação", BotaoLigar.confirmar(Arrays.asList(tit, no("", "Enviar link de ligação", "", 735, true, false)), false, A), -1);
        // janela "Ligar para ...?" do print de vídeo, com número fictício
        for (boolean p : new boolean[]{true, false}) {
            List<No> d = Arrays.asList(no("", "Ligar para +55 63 0000-0001?", "", 860, false, p),
                    no("", "Deseja iniciar ligação de vídeo?", "", 981, false, p),
                    no("button2", "Cancelar", "", 1149, true, p), no("button1", "Ligação de vídeo", "", 1149, true, p));
            ver("pergunta de vídeo " + p, BotaoLigar.pergunta(d, "Maria", "5563900000001", true, 1999), 3);
            ver("pergunta de outra pessoa " + p, BotaoLigar.pergunta(d, "Maria", "5563900000002", true, 1999), -1);
            ver("vídeo quando pediram voz " + p, BotaoLigar.pergunta(d, "Maria", "5563900000001", false, 1999), -1);
            ver("depois do primeiro toque " + p, BotaoLigar.confirmar(d, true, 1999), 3);
        }
        ver("pergunta pelo nome", BotaoLigar.pergunta(Arrays.asList(no("", "Ligar para Maria?", "", 860, false, false),
                no("", "Cancelar", "", 1149, true, false), no("", "Ligar", "", 1149, true, false)), "Maria", "", false, 1999), 2);
        System.out.println(ok + "/" + total + " passaram"); if (ok != total) System.exit(1);
    }
}
