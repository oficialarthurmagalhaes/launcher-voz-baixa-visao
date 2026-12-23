import br.alovo.Buscador;
import br.alovo.Comando;
import br.alovo.Contato;
import java.util.ArrayList;
import java.util.List;

public class Teste {
    static int total, falhas;

    static void cmd(String frase, Comando.Tipo tipo, String alvo) {
        total++;
        Comando c = Comando.interpretar(frase);
        if (c.tipo != tipo || !alvo.equals(c.alvo)) {
            falhas++;
            System.out.println("FALHOU \"" + frase + "\": " + c.tipo + " [" + c.alvo + "], esperado " + tipo + " [" + alvo + "]");
        }
    }

    static void busca(String agenda, String nome, String esperado) {
        total++;
        List<Contato> todos = new ArrayList<Contato>();
        long id = 1;
        for (String n : agenda.split(",")) todos.add(new Contato(id++, n, "1", false));
        StringBuilder r = new StringBuilder();
        for (Contato c : Buscador.achar(todos, nome)) r.append(r.length() > 0 ? "," : "").append(c.nome);
        if (!r.toString().equals(esperado)) {
            falhas++;
            System.out.println("FALHOU busca \"" + nome + "\" em " + agenda + ": [" + r + "], esperado [" + esperado + "]");
        }
    }

    public static void main(String[] args) {
        Comando.Tipo L = Comando.Tipo.LIGAR, LW = Comando.Tipo.LIGAR_WHATSAPP, V = Comando.Tipo.VIDEO_WHATSAPP,
                CW = Comando.Tipo.CONVERSA_WHATSAPP, D = Comando.Tipo.DISCAR, E = Comando.Tipo.EMERGENCIA,
                BY = Comando.Tipo.BUSCAR_YOUTUBE, X = Comando.Tipo.DESCONHECIDO;
        cmd("ligar para o Saulo", L, "saulo");
        cmd("Liga pro Saulo.", L, "saulo");
        cmd("telefona pra Maria", L, "maria");
        cmd("telefone para a Maria", L, "maria");
        cmd("por favor liga pro João agora", L, "joão");
        cmd("quero ligar para o meu filho", L, "meu filho");
        cmd("chamar o Zé", L, "zé");
        cmd("fazer uma ligação para Antônio", L, "antônio");
        cmd("ligar para Camila", L, "camila");
        cmd("ligar para o João Bombeiro", L, "joão bombeiro");
        cmd("ligar para Maria de Lourdes", L, "maria de lourdes");
        cmd("ligar para o Arthur pelo WhatsApp", LW, "arthur");
        cmd("liga pro Arthur no zap", LW, "arthur");
        cmd("liga para o Arthur no whats", LW, "arthur");
        cmd("ligar pelo whatsapp para o Arthur", LW, "arthur");
        cmd("chamada de vídeo com a Ana", V, "ana");
        cmd("fazer chamada de vídeo para a Ana", V, "ana");
        cmd("ligar por vídeo para o Saulo", V, "saulo");
        cmd("videochamada com Saulo no zap", V, "saulo");
        cmd("mandar mensagem para o Arthur", CW, "arthur");
        cmd("manda uma mensagem pro Arthur no zap", CW, "arthur");
        cmd("ligar para 63 90000 0000", D, "63900000000");
        cmd("disca 63 90000-0000", D, "63900000000");
        cmd("chamar o SAMU", E, "192");
        cmd("chama uma ambulância", E, "192");
        cmd("emergência", E, "192");
        cmd("socorro", E, "192");
        cmd("ligar para Maria com vídeo", Comando.Tipo.VIDEO_WHATSAPP, "maria");
        cmd("ligar para Maria de vídeo", Comando.Tipo.VIDEO_WHATSAPP, "maria");
        cmd("abrir configurações", Comando.Tipo.ABRIR_CONFIGURACOES, "");
        cmd("abre as configurações do celular", Comando.Tipo.ABRIR_CONFIGURACOES, "");
        cmd("configurações", Comando.Tipo.ABRIR_CONFIGURACOES, "");
        cmd("abrir configuração", Comando.Tipo.ABRIR_CONFIGURACOES, "");
        cmd("abrir o aplicativo de configurações", Comando.Tipo.ABRIR_CONFIGURACOES, "");
        cmd("abrir ajustes", Comando.Tipo.ABRIR_AJUSTES, "");
        cmd("ajustes do alô vô", Comando.Tipo.ABRIR_AJUSTES, "");
        cmd("ligar para Joaci via WhatsApp", Comando.Tipo.LIGAR_WHATSAPP, "joaci");
        cmd("ligar para Joaci pelo aplicativo WhatsApp", Comando.Tipo.LIGAR_WHATSAPP, "joaci");
        cmd("falar com o Joaci no WhatsApp", Comando.Tipo.LIGAR_WHATSAPP, "joaci");
        cmd("ligar para a Socorro", Comando.Tipo.LIGAR, "socorro");
        cmd("chamar socorro", E, "192");
        cmd("ligar para a polícia", E, "190");
        cmd("chamar os bombeiros", E, "193");
        cmd("abrir o YouTube", Comando.Tipo.ABRIR_YOUTUBE, "");
        cmd("YouTube", Comando.Tipo.ABRIR_YOUTUBE, "");
        cmd("tocar Amado Batista no YouTube", BY, "amado batista");
        cmd("procurar missa no youtube", BY, "missa");
        cmd("colocar o Roberto Carlos no YouTube", BY, "roberto carlos");
        cmd("tocar música sertaneja", BY, "música sertaneja");
        cmd("tirar foto", Comando.Tipo.ABRIR_CAMERA, "");
        cmd("abrir a câmera", Comando.Tipo.ABRIR_CAMERA, "");
        cmd("ver fotos", Comando.Tipo.ABRIR_FOTOS, "");
        cmd("galeria", Comando.Tipo.ABRIR_FOTOS, "");
        cmd("que horas são?", Comando.Tipo.HORAS, "");
        cmd("bateria", Comando.Tipo.BATERIA, "");
        cmd("quanto tem de bateria", Comando.Tipo.BATERIA, "");
        cmd("quem me ligou", Comando.Tipo.QUEM_LIGOU, "");
        cmd("ler mensagens", Comando.Tipo.LER_MENSAGENS, "");
        cmd("ler minhas mensagens do zap", Comando.Tipo.LER_MENSAGENS, "");
        cmd("ajuda", Comando.Tipo.AJUDA, "");
        cmd("cancelar", Comando.Tipo.CANCELAR, "");
        cmd("ligar", Comando.Tipo.ABRIR_TELEFONE, "");
        cmd("telefone", Comando.Tipo.ABRIR_TELEFONE, "");
        cmd("abrir o WhatsApp", Comando.Tipo.ABRIR_WHATSAPP, "");
        cmd("Saulo", X, "saulo");
        cmd("", X, "");

        busca("Saulo,Saulo Tio,Paulo", "saulo", "Saulo");
        busca("Saulo Tio,Paulo", "saulo", "Saulo Tio");
        busca("Saulo Tio,Saulo Pai,Paulo", "saulo", "Saulo Tio,Saulo Pai");
        busca("Saulo,Saulo Tio", "o saulo tio", "Saulo Tio");
        busca("Paulo", "saulo", "");
        busca("Saulo", "paulo", "");
        busca("João,Joana", "joao", "João");
        busca("Antônio Carlos", "antonio", "Antônio Carlos");
        busca("Arthur,Maria", "artur", "Arthur");
        busca("Thiago", "tiago", "Thiago");
        busca("Ana Maria", "anamaria", "Ana Maria");
        busca("Ana,Mariana", "ana", "Ana");
        busca("Fernanda", "fernando", "");
        busca("Daniela", "daniel", "");
        busca("Francisco", "francisgo", "Francisco");
        busca("Maria", "pedro", "");
        busca("Maria", "", "");

        System.out.println((total - falhas) + "/" + total + " passaram");
        if (falhas > 0) System.exit(1);
    }
}
