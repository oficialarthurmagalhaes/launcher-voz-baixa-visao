package br.alovo;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.telephony.TelephonyManager;

/** Avisos de chamada do celular. */
public class ChamadaReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (i == null || !"android.intent.action.PHONE_STATE".equals(i.getAction())) return;
        String estado = i.getStringExtra(TelephonyManager.EXTRA_STATE);
        if (TelephonyManager.EXTRA_STATE_RINGING.equals(estado)) {
            String numero = i.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER);
            String nome = null;
            if (numero != null && numero.length() > 0) {
                try {
                    nome = Agenda.nomeDoNumero(c, numero);
                } catch (Exception e) {
                    // sem permissão de contatos
                }
            }
            Anunciador.tocando(c, nome == null ? Anunciador.DESCONHECIDO : nome,
                    false, null, null);
        } else if (TelephonyManager.EXTRA_STATE_OFFHOOK.equals(estado)
                || TelephonyManager.EXTRA_STATE_IDLE.equals(estado)) {
            // anúncio do WhatsApp só é encerrado pelo WhatsApp
            if (!Anunciador.ativo() || !Anunciador.whatsapp) Anunciador.parou(c);
        }
    }
}
