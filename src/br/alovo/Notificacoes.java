package br.alovo;

import android.app.Notification;
import android.app.PendingIntent;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.telecom.TelecomManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Lê as notificações: chamadas e mensagens do WhatsApp. */
public class Notificacoes extends NotificationListenerService {
    private static Notificacoes servico;
    private static String chaveTocando;

    @Override
    public void onListenerConnected() {
        servico = this;
    }

    @Override
    public void onDestroy() {
        if (servico == this) servico = null;
        super.onDestroy();
    }

    private static boolean ehWhatsApp(String pacote) {
        return "com.whatsapp".equals(pacote) || "com.whatsapp.w4b".equals(pacote);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            if (sbn == null || sbn.getNotification() == null) return;
            Notification n = sbn.getNotification();
            boolean chamada = "call".equals(n.category);
            if (!ehWhatsApp(sbn.getPackageName())) {
                if (chamada) melhorarNome(sbn.getPackageName(), n);
                return;
            }
            Bundle x = n.extras == null ? new Bundle() : n.extras;
            PendingIntent atender = intencao(x, "android.answerIntent");
            PendingIntent recusar = intencao(x, "android.declineIntent");
            boolean temAtender = atender != null;
            if (n.actions != null) {
                for (int k = 0; k < n.actions.length; k++) {
                    Notification.Action a = n.actions[k];
                    if (a == null || a.title == null) continue;
                    String t = a.title.toString().trim().toLowerCase(Locale.ROOT);
                    if (comeca(t, "atender", "aceitar", "answer", "accept")) {
                        temAtender = true;
                        if (atender == null) atender = a.actionIntent;
                    } else if (recusar == null
                            && comeca(t, "recusar", "rejeitar", "decline")) {
                        recusar = a.actionIntent;
                    }
                }
            }
            // callType: 1 = tocando; 2 = em andamento; sem ele, vale o botão de atender
            int tipo = x.getInt("android.callType", 0);
            boolean tocando = chamada && (tipo == 1 || (tipo == 0 && temAtender));
            if (tocando) {
                chaveTocando = sbn.getKey();
                Anunciador.tocando(this, texto(x, "android.title"), true, atender, recusar);
            } else if (sbn.getKey().equals(chaveTocando)) {
                encerrar();
            }
        } catch (Exception e) {
            // notificação inesperada: ignora
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null && sbn.getKey().equals(chaveTocando)) encerrar();
    }

    private void encerrar() {
        chaveTocando = null;
        if (Anunciador.ativo() && Anunciador.whatsapp) Anunciador.parou(this);
    }

    /** O discador do sistema às vezes sabe o nome quando o aviso de chamada não traz. */
    private void melhorarNome(String pacote, Notification n) {
        if (!Anunciador.ativo() || Anunciador.whatsapp || Anunciador.teste
                || !Anunciador.DESCONHECIDO.equals(Anunciador.nome)
                || n.extras == null || pacote.equals(getPackageName())) {
            return;
        }
        boolean discador = pacote.contains("dialer") || pacote.contains("incallui")
                || pacote.contains("telecom") || pacote.contains("phone")
                || pacote.contains("contacts");
        if (!discador) {
            TelecomManager tm = (TelecomManager) getSystemService("telecom");
            discador = tm != null && pacote.equals(tm.getDefaultDialerPackage());
        }
        String t = texto(n.extras, "android.title");
        String m = t.toLowerCase(Locale.ROOT);
        if (discador && t.length() > 0 && !t.matches("[\\p{P}\\p{Z}\\p{S}\\p{Cf}0-9]+")
                && !m.contains("chamada") && !m.contains("call") && !m.contains("ligação")) {
            Anunciador.tocando(this, t, false, null, null);
        }
    }

    private static boolean comeca(String t, String... opcoes) {
        for (int k = 0; k < opcoes.length; k++) {
            if (t.startsWith(opcoes[k])) return true;
        }
        return false;
    }

    private static PendingIntent intencao(Bundle x, String chave) {
        Parcelable p = x.getParcelable(chave);
        return p instanceof PendingIntent ? (PendingIntent) p : null;
    }

    private static String texto(Bundle x, String chave) {
        CharSequence s = x.getCharSequence(chave);
        return s == null ? "" : s.toString().trim();
    }

    public static String mensagensWhatsApp() {
        String semAcesso = "Peça para ativar o acesso às notificações";
        if (servico == null) return semAcesso;
        try {
            StatusBarNotification[] ativas = servico.getActiveNotifications();
            if (ativas == null) return semAcesso;
            List<StatusBarNotification> lista =
                    new ArrayList<StatusBarNotification>(Arrays.asList(ativas));
            Collections.sort(lista, new Comparator<StatusBarNotification>() {
                public int compare(StatusBarNotification a, StatusBarNotification b) {
                    return Long.valueOf(b.getPostTime()).compareTo(a.getPostTime());
                }
            });
            List<String> frases = new ArrayList<String>();
            for (int k = 0; k < lista.size() && frases.size() < 5; k++) {
                StatusBarNotification s = lista.get(k);
                Notification n = s.getNotification();
                if (!ehWhatsApp(s.getPackageName()) || n.extras == null) continue;
                int ignorar = Notification.FLAG_ONGOING_EVENT | 0x200; // 0x200 = resumo de grupo
                if ((n.flags & ignorar) != 0 || "call".equals(n.category)) continue;
                String de = texto(n.extras, "android.title");
                String msg = texto(n.extras, "android.text");
                if (de.length() == 0 || msg.length() == 0) continue;
                String frase = "Mensagem de " + de + ": " + msg;
                if (!frases.contains(frase)) frases.add(frase);
            }
            if (frases.isEmpty()) return "Nenhuma mensagem nova";
            StringBuilder b = new StringBuilder();
            for (int k = 0; k < frases.size(); k++) b.append(frases.get(k)).append(". ");
            return b.toString().trim();
        } catch (Exception e) {
            return semAcesso;
        }
    }
}
