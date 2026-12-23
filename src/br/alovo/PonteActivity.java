package br.alovo;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

/**
 * Pede a chamada ao WhatsApp como o app de Contatos faz: de uma tela comum e sem NEW_TASK.
 * Com NEW_TASK, se o WhatsApp já estiver aberto, o Android só traz a conversa para a frente
 * e o pedido de ligação se perde. A tela inicial não serve de origem, por isso esta ponte.
 */
public class PonteActivity extends Activity {
    private static final long ESPERA = 9000;
    private boolean pediu;

    static Intent criar(Context c, Uri dado, String mime, String pacote) {
        Intent i = new Intent(c, PonteActivity.class);
        i.setDataAndType(dado, mime);
        i.putExtra("pacote", pacote);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return i;
    }

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        pediu = estado != null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pediu) {
            finish(); // voltou do WhatsApp
            return;
        }
        pediu = true;
        final Context app = getApplicationContext();
        final boolean ocupado = Acoes.emChamada(app);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(getIntent().getData(), getIntent().getType());
        i.setPackage(getIntent().getStringExtra("pacote"));
        try {
            startActivity(i); // sem NEW_TASK, de propósito
        } catch (Exception e) {
            Voz.falar(app, "O WhatsApp não aceitou a ligação.");
            finish();
            return;
        }
        if (ocupado) return; // quem chamou já avisa
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            public void run() {
                if (!Acoes.emChamada(app) && !Anunciador.ativo()) {
                    Voz.falar(app, "O WhatsApp abriu, mas a ligação não começou.");
                }
            }
        }, ESPERA);
    }
}
