package br.alovo;

import android.app.ActivityManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

/** Anuncia em voz alta quem está ligando. Usar só na thread principal. */
public class Anunciador {
    static final String DESCONHECIDO = "Número desconhecido";
    private static final String PREFS = "anunciador";
    private static final String VOLUME = "volumeToque";
    private static final Handler MAO = new Handler(Looper.getMainLooper());

    private static Context app;
    private static boolean emCurso;
    private static boolean calado; // já atendida/dispensada: não fala, mas é a mesma chamada
    static boolean teste;
    static boolean whatsapp;
    static String nome;
    static PendingIntent atender;
    static PendingIntent recusar;

    private static final Runnable REPETIR = new Runnable() {
        public void run() {
            if (!emCurso || calado || !somLigado()) return;
            Voz.falarAlarme(app, nome + " está ligando" + (whatsapp ? " pelo WhatsApp" : "")
                    + (ChamadaActivity.aberta() ? ". Toque no meio para atender. Embaixo, desliga." : ""));
            MAO.postDelayed(this, ChamadaActivity.aberta() ? 8000 : 4500);
        }
    };
    private static final Runnable ABRIR = new Runnable() {
        public void run() {
            if (emCurso && !calado && (teste || podeAbrir())) abrirTela();
        }
    };
    private static final Runnable LIMITE = new Runnable() {
        public void run() {
            parou(app);
        }
    };

    public static boolean ativo() {
        return emCurso;
    }

    public static void tocando(Context c, String quem, boolean peloWhatsApp,
            PendingIntent aceitar, PendingIntent rejeitar) {
        app = c.getApplicationContext();
        if (quem == null || quem.trim().length() == 0) quem = DESCONHECIDO;
        if (emCurso && !teste) {
            if (whatsapp == peloWhatsApp) {
                // mesma chamada: só melhora os dados
                if (!DESCONHECIDO.equals(quem)) nome = quem;
                if (aceitar != null) atender = aceitar;
                if (rejeitar != null) recusar = rejeitar;
                ChamadaActivity.atualizar();
                return;
            }
            if (peloWhatsApp) return; // chamada de celular tem prioridade
        }
        if (emCurso) parou(app);
        iniciar(quem, peloWhatsApp, aceitar, rejeitar, false);
    }

    private static void iniciar(String quem, boolean peloWhatsApp, PendingIntent aceitar,
            PendingIntent rejeitar, boolean ehTeste) {
        emCurso = true;
        calado = false;
        teste = ehTeste;
        nome = quem;
        whatsapp = peloWhatsApp;
        atender = aceitar;
        recusar = rejeitar;
        ChamadaActivity.atualizar();
        if (somLigado()) {
            baixarToque();
            // pequena espera para o número chegar no segundo aviso
            MAO.postDelayed(REPETIR, 300);
        }
        MAO.postDelayed(ABRIR, 1200);
        MAO.postDelayed(LIMITE, ehTeste ? 10000 : 90000);
    }

    public static void parou(Context c) {
        app = c.getApplicationContext();
        boolean falando = emCurso && !calado;
        emCurso = false;
        calado = false;
        teste = false;
        atender = null;
        recusar = null;
        cancelar();
        if (falando) Voz.parar();
        restaurarVolume(app);
        ChamadaActivity.fechar();
    }

    /** Depois de tocar num botão: para o anúncio sem deixar a mesma chamada recomeçar. */
    static void silenciar(Context c) {
        if (!emCurso) return;
        if (teste) {
            parou(c);
            return;
        }
        calado = true;
        MAO.removeCallbacks(REPETIR);
        MAO.removeCallbacks(ABRIR);
        Voz.parar();
        restaurarVolume(c);
    }

    private static void cancelar() {
        MAO.removeCallbacks(REPETIR);
        MAO.removeCallbacks(ABRIR);
        MAO.removeCallbacks(LIMITE);
    }

    public static void testar(Context c) {
        if (emCurso && !teste) return;
        if (emCurso) parou(c);
        app = c.getApplicationContext();
        iniciar("Arthur", false, null, null, true);
    }

    private static boolean somLigado() {
        try {
            AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            return am.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
        } catch (Exception e) {
            return true;
        }
    }

    private static void baixarToque() {
        try {
            AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
            SharedPreferences p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            int original = p.getInt(VOLUME, -1);
            if (original < 0) {
                original = am.getStreamVolume(AudioManager.STREAM_RING);
                if (original <= 1) return;
                p.edit().putInt(VOLUME, original).commit(); // grava ANTES de mudar
            }
            am.setStreamVolume(AudioManager.STREAM_RING,
                    Math.max(1, Math.round(original * 0.4f)), 0);
        } catch (SecurityException e) {
            // "não perturbe": mantém o volume
        } catch (Exception e) {
            // sem controle de volume
        }
    }

    public static void restaurarVolume(Context c) {
        if (emCurso && !calado) return; // anúncio em andamento: restaura no fim
        try {
            SharedPreferences p = c.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            int original = p.getInt(VOLUME, -1);
            if (original < 0) return;
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            am.setStreamVolume(AudioManager.STREAM_RING, original, 0);
            p.edit().remove(VOLUME).commit();
        } catch (SecurityException e) {
            // tenta de novo na próxima vez
        } catch (Exception e) {
            // sem controle de volume
        }
    }

    private static boolean podeAbrir() {
        try {
            if (Settings.canDrawOverlays(app)) return true;
            ActivityManager.RunningAppProcessInfo i = new ActivityManager.RunningAppProcessInfo();
            ActivityManager.getMyMemoryState(i);
            return i.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE;
        } catch (Exception e) {
            return false;
        }
    }

    private static void abrirTela() {
        try {
            Intent i = new Intent(app, ChamadaActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            app.startActivity(i);
        } catch (Exception e) {
            // fica só o anúncio; a tela do sistema continua disponível
        }
    }
}
