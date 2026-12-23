package br.alovo;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

/** Voz do aplicativo (TTS em pt-BR). Só a última fala vale. */
public class Voz {
    private static final Handler MAO = new Handler(Looper.getMainLooper());
    private static TextToSpeech tts;
    private static boolean pronto;
    // Fala atual: interromper troca o número e descarta o "depois" antigo
    private static int atual;
    private static String texto;
    private static boolean alarme;
    private static Runnable depois;
    private static Runnable limite;

    public static void falar(Context c, String frase) {
        pedir(c, frase, false, null);
    }

    public static void falarEDepois(Context c, String frase, Runnable r) {
        pedir(c, frase, false, r);
    }

    /** Usado pelo anúncio de chamada: toca no volume de alarme. */
    static void falarAlarme(Context c, String frase) {
        pedir(c, frase, true, null);
    }

    public static void parar() {
        naPrincipal(new Runnable() {
            public void run() {
                descartar();
                texto = null;
                try {
                    if (tts != null) tts.stop();
                } catch (Exception e) {
                    // motor de voz indisponível
                }
            }
        });
    }

    // Na thread principal roda já, para manter a ordem entre falar() e parar()
    private static void naPrincipal(Runnable r) {
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else MAO.post(r);
    }

    private static void pedir(Context c, final String frase, final boolean comoAlarme,
            final Runnable r) {
        final Context app = c.getApplicationContext();
        Runnable pedido = new Runnable() {
            public void run() {
                descartar();
                texto = frase;
                alarme = comoAlarme;
                depois = r;
                if (r != null) {
                    // Garante o "depois" mesmo se o TTS falhar em silêncio
                    final int id = atual;
                    limite = new Runnable() {
                        public void run() {
                            terminou(id);
                        }
                    };
                    int tamanho = frase == null ? 0 : frase.length();
                    MAO.postDelayed(limite, 5000 + tamanho * 120L);
                }
                if (tts == null) iniciar(app);
                else if (pronto) emitir();
                // senão: onInit emite a última fala pedida
            }
        };
        naPrincipal(pedido);
    }

    private static void descartar() {
        atual++;
        depois = null;
        if (limite != null) MAO.removeCallbacks(limite);
        limite = null;
    }

    private static void iniciar(Context app) {
        try {
            tts = new TextToSpeech(app, new TextToSpeech.OnInitListener() {
                public void onInit(final int status) {
                    // post: o onInit pode chegar antes de o campo tts ser atribuído
                    MAO.post(new Runnable() {
                        public void run() {
                            configurar(status);
                        }
                    });
                }
            });
        } catch (Exception e) {
            tts = null;
            falhou();
        }
    }

    private static void configurar(int status) {
        if (tts == null) return;
        if (status != TextToSpeech.SUCCESS) {
            try {
                tts.shutdown();
            } catch (Exception e) {
                // nada a fazer
            }
            tts = null; // tenta de novo na próxima fala
            falhou();
            return;
        }
        try {
            tts.setLanguage(new Locale("pt", "BR"));
            tts.setSpeechRate(0.9f);
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                public void onStart(String id) {
                }

                public void onDone(String id) {
                    avisar(id);
                }

                public void onError(String id) {
                    avisar(id);
                }
            });
        } catch (Exception e) {
            // segue com a voz padrão
        }
        pronto = true;
        if (texto != null) emitir();
    }

    private static void emitir() {
        try {
            AudioAttributes attr = new AudioAttributes.Builder()
                    .setUsage(alarme ? AudioAttributes.USAGE_ALARM : AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
            tts.setAudioAttributes(attr);
            if (tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, String.valueOf(atual))
                    != TextToSpeech.SUCCESS) {
                // motor caiu: recria na próxima fala
                tts.shutdown();
                tts = null;
                pronto = false;
                falhou();
            }
        } catch (Exception e) {
            falhou();
        }
    }

    private static void falhou() {
        final int id = atual;
        MAO.postDelayed(new Runnable() {
            public void run() {
                terminou(id);
            }
        }, 1500);
    }

    private static void avisar(final String id) {
        MAO.post(new Runnable() {
            public void run() {
                try {
                    terminou(Integer.parseInt(id));
                } catch (NumberFormatException e) {
                    // id de outra origem
                }
            }
        });
    }

    private static void terminou(int id) {
        if (id != atual) return; // fala interrompida
        Runnable r = depois;
        depois = null;
        texto = null;
        if (limite != null) MAO.removeCallbacks(limite);
        limite = null;
        if (r != null) r.run();
    }
}
