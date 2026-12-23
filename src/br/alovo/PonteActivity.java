package br.alovo;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/**
 * Pede a chamada ao WhatsApp, em até duas tentativas:
 * 1) como o app de Contatos: de uma tela comum e sem NEW_TASK (com NEW_TASK, se o WhatsApp já
 *    estiver aberto, o Android pode só trazê-lo para a frente);
 * 2) em alguns celulares o WhatsApp abre e fecha na hora, sem ligar e sem erro. Aí abre a
 *    conversa e repete o pedido com o WhatsApp já na tela.
 * No fim, avisa em voz alta se a ligação não começou.
 */
public class PonteActivity extends Activity {
    private static final Handler MAO = new Handler(Looper.getMainLooper());
    private static final long VOLTA_RAPIDA = 5000;

    private boolean pediu;
    private boolean repetindo;
    private long inicio;

    static Intent criar(Context c, Uri dado, String mime, String pacote, Uri conversa) {
        Intent i = new Intent(c, PonteActivity.class);
        i.setDataAndType(dado, mime);
        i.putExtra("pacote", pacote);
        if (conversa != null) {
            i.putExtra("conversa", conversa.toString());
        }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return i;
    }

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        if (estado != null) finish(); // recriada pelo sistema: não ligar de novo
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing() || repetindo) return;
        final Context app = getApplicationContext();
        if (!pediu) {
            pediu = true;
            inicio = SystemClock.elapsedRealtime();
            if (Acoes.emChamada(app)) {
                // já há outra ligação: tenta uma vez só, quem chamou avisa
                pedir(this, dado(), false);
                finish();
                return;
            }
            if (!pedir(this, dado(), false)) {
                Voz.falar(app, "O WhatsApp não aceitou a ligação.");
                finish();
                return;
            }
            // o WhatsApp ficou na tela, mas não ligou
            MAO.postDelayed(new Runnable() {
                public void run() {
                    if (!repetindo) conferir(app);
                }
            }, 9000);
            return;
        }
        if (SystemClock.elapsedRealtime() - inicio > VOLTA_RAPIDA) {
            finish(); // voltou depois de usar o WhatsApp
            return;
        }
        // Fechou na hora. Dá um tempo: a chamada pode estar começando.
        repetindo = true;
        MAO.postDelayed(new Runnable() {
            public void run() {
                if (!isFinishing()) {
                    if (!Acoes.emChamada(app)) segundaTentativa(app);
                    finish();
                }
            }
        }, 1500);
    }

    private void segundaTentativa(final Context app) {
        final Intent chamada = dado();
        String conversa = getIntent().getStringExtra("conversa");
        if (conversa != null) {
            Intent c = new Intent(Intent.ACTION_VIEW);
            c.setData(Uri.parse(conversa));
            c.setPackage(getIntent().getStringExtra("pacote"));
            pedir(this, c, true);
        }
        MAO.postDelayed(new Runnable() {
            public void run() {
                if (!Acoes.emChamada(app)) pedir(app, chamada, true);
            }
        }, 2000);
        MAO.postDelayed(new Runnable() {
            public void run() {
                conferir(app);
            }
        }, 9000);
    }

    private Intent dado() {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(getIntent().getData(), getIntent().getType());
        i.setPackage(getIntent().getStringExtra("pacote"));
        return i;
    }

    private static boolean pedir(Context c, Intent i, boolean tarefaNova) {
        try {
            if (tarefaNova) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static void conferir(Context app) {
        if (!Acoes.emChamada(app) && !Anunciador.ativo()) {
            Voz.falar(app, ToqueWhatsApp.pronto() ? "O WhatsApp não começou a ligação."
                    : "O WhatsApp não começou a ligação. Falta ligar a ajuda para ligações nos ajustes.");
        }
    }
}
