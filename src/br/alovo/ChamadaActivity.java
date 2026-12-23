package br.alovo;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tela de chamada: nome gigante, ATENDER (verde) e DESLIGAR (vermelho). */
public class ChamadaActivity extends Activity {
    private static ChamadaActivity tela;
    private TextView titulo;
    private long abertaEm;
    private boolean agiu;

    static void atualizar() {
        if (tela != null) tela.mostrarNome();
    }

    static boolean aberta() {
        return tela != null;
    }

    static void fechar() {
        if (tela != null) tela.finish();
    }

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        if (!Anunciador.ativo()) {
            finish();
            return;
        }
        tela = this;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        acordar();

        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(Color.BLACK);

        titulo = new TextView(this);
        titulo.setTextColor(Color.WHITE);
        titulo.setTypeface(Typeface.DEFAULT_BOLD);
        titulo.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 48);
        titulo.setGravity(Gravity.CENTER);
        titulo.setMaxLines(3);
        titulo.setPadding(16, 32, 16, 32);
        raiz.addView(titulo, new LinearLayout.LayoutParams(-1, -2));

        // ATENDER ocupa o dobro: o meio da tela sempre atende
        raiz.addView(botao("ATENDER", Color.rgb(0, 130, 0), true),
                new LinearLayout.LayoutParams(-1, 0, 2));
        raiz.addView(botao("DESLIGAR", Color.rgb(200, 0, 0), false),
                new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(raiz);
        mostrarNome();
        abertaEm = SystemClock.elapsedRealtime();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Anunciador.ativo()) finish();
    }

    @Override
    protected void onDestroy() {
        if (tela == this) tela = null;
        super.onDestroy();
    }

    private void mostrarNome() {
        if (titulo == null) return;
        String n = Anunciador.nome.toUpperCase(new java.util.Locale("pt", "BR"));
        titulo.setText(Anunciador.whatsapp ? n + "\nWHATSAPP" : n);
    }

    private Button botao(String rotulo, int cor, final boolean atender) {
        Button b = new Button(this);
        b.setText(rotulo);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 56);
        b.setBackgroundColor(cor);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                tocou(atender);
            }
        });
        return b;
    }

    private void tocou(boolean atender) {
        // evita toque duplo e toque sem querer logo que a tela aparece
        if (agiu || SystemClock.elapsedRealtime() - abertaEm < 500) return;
        agiu = true;
        Context app = getApplicationContext();
        if (Anunciador.teste) {
            Anunciador.parou(app);
            Voz.falar(app, atender ? "Teste: atender" : "Teste: desligar");
            return;
        }
        boolean zap = Anunciador.whatsapp;
        boolean ok = zap ? enviar(atender ? Anunciador.atender : Anunciador.recusar)
                : celular(atender);
        Anunciador.silenciar(app);
        if (!ok) {
            Voz.falar(app, (atender ? "Atenda" : "Desligue") + " na tela do "
                    + (zap ? "WhatsApp" : "telefone"));
        }
        finish();
    }

    private boolean enviar(PendingIntent p) {
        if (p == null) return false;
        try {
            p.send();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // Métodos de API 26/28: chamados por reflexão
    private boolean celular(boolean atender) {
        try {
            if (checkSelfPermission("android.permission.ANSWER_PHONE_CALLS")
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
            Object tm = getSystemService("telecom");
            Object r = tm.getClass()
                    .getMethod(atender ? "acceptRingingCall" : "endCall").invoke(tm);
            return !Boolean.FALSE.equals(r);
        } catch (Exception e) {
            return false;
        }
    }

    private void acordar() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ligarOpcao("setShowWhenLocked");
        ligarOpcao("setTurnScreenOn");
    }

    private void ligarOpcao(String metodo) {
        try {
            Activity.class.getMethod(metodo, boolean.class).invoke(this, Boolean.TRUE);
        } catch (Exception e) {
            // Android antigo: valem as flags da janela
        }
    }
}
