package br.alovo;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextClock;

import java.util.ArrayList;
import java.util.List;

/** Tela inicial: hora, FALAR e cinco botões. */
public class HomeActivity extends Activity {
    private static final int PEDIDO_VOZ = 1;
    private static final String NAO_ENTENDI = "Não entendi. Toque em falar e tente de novo.";

    private final Handler relogio = new Handler();
    private View principal;
    private Estilo.Botao falar;
    private SpeechRecognizer ouvido;
    private boolean ouvindo;
    private int repeticoes;     // o serviço de voz às vezes falha ao começar
    private boolean naFrente;
    private boolean escolhendo; // mostrando a espera ou a lista de nomes
    private int vez;            // muda a cada cancelamento: ações antigas são ignoradas

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        principal = montar();
        setContentView(principal);
        SharedPreferences p = getSharedPreferences("config", MODE_PRIVATE);
        if (!p.getBoolean("aberta", false)) {
            p.edit().putBoolean("aberta", true).apply();
            startActivity(new Intent(this, ConfigActivity.class));
        }
    }

    private View montar() {
        LinearLayout tela = Estilo.tela(this);

        final TextClock hora = new TextClock(this);
        hora.setFormat12Hour("HH:mm");
        hora.setFormat24Hour("HH:mm");
        hora.setTextColor(Estilo.BRANCO);
        hora.setTypeface(Typeface.DEFAULT_BOLD);
        hora.setIncludeFontPadding(false);
        hora.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 68);
        hora.setGravity(Gravity.CENTER);
        hora.setContentDescription("Hora. Toque para ouvir a hora e a bateria");
        hora.setClickable(true);
        hora.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Voz.falar(HomeActivity.this, Acoes.horas() + ". " + Acoes.bateria(HomeActivity.this));
            }
        });
        // Segurar 3 segundos abre os ajustes
        final Runnable ajustes = new Runnable() {
            public void run() {
                hora.setTag(null);
                startActivity(new Intent(HomeActivity.this, ConfigActivity.class));
            }
        };
        hora.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    v.setTag(Boolean.TRUE);
                    relogio.postDelayed(ajustes, 3000);
                } else if (e.getAction() == MotionEvent.ACTION_UP) {
                    relogio.removeCallbacks(ajustes);
                    if (v.getTag() != null) {
                        v.performClick();
                    }
                } else if (e.getAction() == MotionEvent.ACTION_CANCEL) {
                    relogio.removeCallbacks(ajustes);
                }
                return true;
            }
        });
        Estilo.por(tela, hora, 1);

        falar = new Estilo.Botao(this, "FALAR", R.drawable.ic_microfone, Estilo.AMARELO, Estilo.PRETO).emPe();
        falar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                tocouFalar();
            }
        });
        Estilo.por(tela, falar, 2.2f);

        botao(tela, "TELEFONE", R.drawable.ic_telefone, Estilo.AZUL, Estilo.BRANCO, Comando.Tipo.ABRIR_TELEFONE);
        botao(tela, "WHATSAPP", R.drawable.ic_balao, Estilo.VERDE, Estilo.BRANCO, Comando.Tipo.ABRIR_WHATSAPP);
        botao(tela, "YOUTUBE", R.drawable.ic_play, Estilo.VERMELHO, Estilo.BRANCO, Comando.Tipo.ABRIR_YOUTUBE);
        botao(tela, "CÂMERA", R.drawable.ic_camera, Estilo.BRANCO, Estilo.PRETO, Comando.Tipo.ABRIR_CAMERA);
        botao(tela, "FOTOS", R.drawable.ic_imagem, Estilo.ROXO, Estilo.BRANCO, Comando.Tipo.ABRIR_FOTOS);
        return tela;
    }

    private void botao(LinearLayout tela, String nome, int icone, int fundo, int cor, final Comando.Tipo tipo) {
        Estilo.Botao b = new Estilo.Botao(this, nome, icone, fundo, cor).comIcone(Acoes.icone(this, tipo));
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                pararDeOuvir();
                vez++;
                abrir(tipo);
            }
        });
        Estilo.por(tela, b, 1);
    }

    private void abrir(Comando.Tipo tipo) {
        boolean ok = true;
        if (tipo == Comando.Tipo.ABRIR_TELEFONE) {
            Voz.falar(this, "Telefone");
            startActivity(new Intent(this, TelefoneActivity.class));
        } else if (tipo == Comando.Tipo.ABRIR_WHATSAPP) {
            Voz.falar(this, "WhatsApp");
            ok = Acoes.abrirWhatsApp(this);
        } else if (tipo == Comando.Tipo.ABRIR_YOUTUBE) {
            Voz.falar(this, "YouTube");
            ok = Acoes.abrirYouTube(this);
        } else if (tipo == Comando.Tipo.ABRIR_CAMERA) {
            Voz.falar(this, "Câmera");
            ok = Acoes.abrirCamera(this);
        } else if (tipo == Comando.Tipo.ABRIR_FOTOS) {
            Voz.falar(this, "Fotos");
            ok = Acoes.abrirFotos(this);
        } else if (tipo == Comando.Tipo.ABRIR_CONFIGURACOES) {
            Voz.falar(this, "Configurações do celular");
            ok = Acoes.abrirConfiguracoes(this);
        } else if (tipo == Comando.Tipo.ABRIR_AJUSTES) {
            Voz.falar(this, "Ajustes do Alô Vô");
            startActivity(new Intent(this, ConfigActivity.class));
        }
        if (!ok) {
            Voz.falar(this, "Não consegui abrir.");
        }
    }

    // ---------- Voz ----------

    private void tocouFalar() {
        if (ouvindo) {
            pararDeOuvir();
            vez++;
            Voz.falar(this, "Cancelado");
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Voz.falar(this, "Peça para ajustar as permissões");
            return;
        }
        ouvindo = true;
        falar.setTexto("OUVINDO");
        final int minha = ++vez;
        Voz.falarEDepois(this, "Pode falar", new Runnable() {
            public void run() {
                if (minha == vez && naFrente) {
                    repeticoes = 0;
                    ouvir();
                }
            }
        });
    }

    private Intent pedidoDeVoz() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        return i;
    }

    private void ouvir() {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                pararDeOuvir();
                startActivityForResult(pedidoDeVoz(), PEDIDO_VOZ);
                return;
            }
            destruirOuvido();
            ouvido = SpeechRecognizer.createSpeechRecognizer(this);
            ouvido.setRecognitionListener(new Escuta(vez));
            Intent i = pedidoDeVoz();
            i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
            ouvido.startListening(i);
        } catch (Exception e) {
            pararDeOuvir();
            Voz.falar(this, "Este celular não consegue ouvir. Peça ajuda.");
        }
    }

    private class Escuta implements RecognitionListener {
        private final int minha;
        private final long inicio = SystemClock.elapsedRealtime();
        private boolean falou;
        private boolean acabou;

        Escuta(int minha) {
            this.minha = minha;
        }

        public void onResults(Bundle r) {
            if (minha != vez || !ouvindo || acabou) {
                return;
            }
            acabou = true;
            pararDeOuvir();
            entender(r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION));
        }

        public void onError(int erro) {
            if (minha != vez || !ouvindo || acabou) {
                return;
            }
            acabou = true;
            // erro antes de a pessoa falar: tenta de novo sem incomodar
            if (!falou && repeticoes < 3 && SystemClock.elapsedRealtime() - inicio < 1500
                    && erro != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                repeticoes++;
                relogio.postDelayed(new Runnable() {
                    public void run() {
                        if (minha == vez && ouvindo && naFrente) {
                            ouvir();
                        }
                    }
                }, 400);
                return;
            }
            pararDeOuvir();
            String frase = NAO_ENTENDI;
            if (erro == SpeechRecognizer.ERROR_NETWORK || erro == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                    || erro == SpeechRecognizer.ERROR_SERVER) {
                frase = "Estou sem internet. Não consigo ouvir agora.";
            } else if (erro == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                frase = "Peça para ajustar as permissões";
            }
            Voz.falar(HomeActivity.this, frase);
        }

        public void onReadyForSpeech(Bundle b) {
        }

        public void onBeginningOfSpeech() {
            falou = true;
        }

        public void onRmsChanged(float v) {
        }

        public void onBufferReceived(byte[] b) {
        }

        public void onEndOfSpeech() {
        }

        public void onPartialResults(Bundle b) {
        }

        public void onEvent(int tipo, Bundle b) {
        }
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, Intent dados) {
        if (pedido != PEDIDO_VOZ || resultado != RESULT_OK || dados == null) {
            return;
        }
        naFrente = true; // o resultado chega logo antes do onResume
        entender(dados.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS));
    }

    private void pararDeOuvir() {
        ouvindo = false;
        if (falar != null) {
            falar.setTexto("FALAR");
        }
        if (ouvido != null) {
            try {
                ouvido.cancel();
            } catch (Exception e) {
                // serviço de voz já fechado
            }
        }
    }

    private void destruirOuvido() {
        if (ouvido != null) {
            try {
                ouvido.destroy();
            } catch (Exception e) {
                // serviço de voz já fechado
            }
            ouvido = null;
        }
    }

    // ---------- Comandos ----------

    private static boolean precisaContato(Comando.Tipo t) {
        return t == Comando.Tipo.LIGAR || t == Comando.Tipo.LIGAR_WHATSAPP
                || t == Comando.Tipo.VIDEO_WHATSAPP || t == Comando.Tipo.CONVERSA_WHATSAPP;
    }

    private static boolean precisaWhatsApp(Comando.Tipo t) {
        return t == Comando.Tipo.LIGAR_WHATSAPP || t == Comando.Tipo.VIDEO_WHATSAPP
                || t == Comando.Tipo.CONVERSA_WHATSAPP;
    }

    /** Evita perguntar "qual deles?" quando só um tem WhatsApp. */
    private List<Contato> soComWhatsApp(List<Contato> l) {
        if (l.size() < 2) {
            return l;
        }
        List<Contato> com = new ArrayList<Contato>();
        for (Contato p : l) {
            if (Acoes.temWhatsApp(getApplicationContext(), p)) {
                com.add(p);
            }
        }
        return com.isEmpty() ? l : com;
    }

    /** Nomes iguais: diz o final do número para dar para diferenciar. */
    private static String rotulo(Contato p, List<Contato> todos) {
        int iguais = 0;
        for (Contato o : todos) {
            if (o.nome.trim().equalsIgnoreCase(p.nome.trim())) {
                iguais++;
            }
        }
        String n = p.numero.replaceAll("[^0-9]", "");
        return iguais < 2 || n.length() < 4 ? p.nome : p.nome + ", final " + n.substring(n.length() - 4);
    }

    /** Lê a agenda fora da tela e escolhe a melhor hipótese do que foi dito. */
    private void entender(final ArrayList<String> frases) {
        if (frases == null || frases.isEmpty()) {
            Voz.falar(this, NAO_ENTENDI);
            return;
        }
        final int minha = ++vez;
        new Thread() {
            @Override
            public void run() {
                List<Contato> todos = new ArrayList<Contato>();
                try {
                    todos = Agenda.listar(getApplicationContext());
                } catch (Exception e) {
                    // sem permissão de contatos
                }
                Comando escolhido = null;
                List<Contato> achados = new ArrayList<Contato>();
                Comando semContato = null;
                for (String f : frases) {
                    Comando c = Comando.interpretar(f);
                    if (c.tipo == Comando.Tipo.DESCONHECIDO) {
                        continue;
                    }
                    if (precisaContato(c.tipo)) {
                        List<Contato> l = Buscador.achar(todos, c.alvo);
                        if (l.isEmpty()) {
                            if (semContato == null) {
                                semContato = c;
                            }
                            continue;
                        }
                        achados = precisaWhatsApp(c.tipo) ? soComWhatsApp(l) : l;
                    }
                    escolhido = c;
                    break;
                }
                if (escolhido == null) {
                    escolhido = semContato;
                }
                if (escolhido == null) {
                    // Nenhum comando: quem sabe é só o nome de alguém
                    for (String f : frases) {
                        escolhido = Comando.interpretar(f);
                        String nome = escolhido.alvo == null || escolhido.alvo.length() == 0 ? f : escolhido.alvo;
                        achados = Buscador.achar(todos, nome);
                        if (!achados.isEmpty()) {
                            break;
                        }
                    }
                }
                final Comando c = escolhido;
                final List<Contato> l = achados;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (minha == vez && naFrente) {
                            executar(c, l);
                        }
                    }
                });
            }
        }.start();
    }

    private void executar(final Comando c, List<Contato> achados) {
        Comando.Tipo t = c.tipo;
        if (precisaContato(t)) {
            if (achados.isEmpty()) {
                Voz.falar(this, "Não achei " + (c.alvo == null ? "esse nome" : c.alvo) + " nos contatos");
            } else if (achados.size() == 1) {
                contato(t, achados.get(0));
            } else {
                escolher(t, achados);
            }
        } else if (t == Comando.Tipo.DISCAR) {
            final String numero = c.alvo;
            if (numero == null || numero.length() == 0) {
                Voz.falar(this, NAO_ENTENDI);
                return;
            }
            // número falado algarismo por algarismo
            esperar("Ligando para " + numero, "Ligando para " + numero.replaceAll("(.)", "$1 "), new Runnable() {
                public void run() {
                    if (!Acoes.ligar(HomeActivity.this, numero)) {
                        Voz.falar(HomeActivity.this, "Não consegui ligar.");
                    }
                }
            });
        } else if (t == Comando.Tipo.EMERGENCIA) {
            String numero = c.alvo == null || !c.alvo.matches("[0-9]+") ? "192" : c.alvo;
            if (Acoes.emergencia(this, numero)) {
                Voz.falar(this, "Toque no botão verde para ligar");
            } else {
                Voz.falar(this, "Não consegui abrir o telefone.");
            }
        } else if (t == Comando.Tipo.BUSCAR_YOUTUBE) {
            Voz.falar(this, "Procurando " + c.alvo + " no YouTube");
            if (!Acoes.buscarYouTube(this, c.alvo)) {
                Voz.falar(this, "Não consegui abrir.");
            }
        } else if (t == Comando.Tipo.HORAS) {
            Voz.falar(this, Acoes.horas());
        } else if (t == Comando.Tipo.BATERIA) {
            Voz.falar(this, Acoes.bateria(this));
        } else if (t == Comando.Tipo.QUEM_LIGOU) {
            Voz.falar(this, Agenda.ultimasPerdidas(this));
        } else if (t == Comando.Tipo.LER_MENSAGENS) {
            Voz.falar(this, Notificacoes.mensagensWhatsApp());
        } else if (t == Comando.Tipo.AJUDA) {
            Voz.falar(this, "Você pode dizer: ligar para Maria. Que horas são. Ou: abrir o YouTube.");
        } else if (t == Comando.Tipo.CANCELAR) {
            Voz.falar(this, "Cancelado");
        } else if (t == Comando.Tipo.DESCONHECIDO) {
            if (achados.isEmpty()) {
                Voz.falar(this, NAO_ENTENDI);
            } else if (achados.size() == 1) {
                perguntar(achados.get(0));
            } else {
                escolher(t, achados);
            }
        } else {
            abrir(t);
        }
    }

    private void perguntar(Contato p) {
        Intent i = new Intent(this, TelefoneActivity.class);
        i.putExtra("contato", p.id);
        startActivity(i);
    }

    private void contato(final Comando.Tipo t, final Contato p) {
        String frase;
        if (t == Comando.Tipo.LIGAR) {
            frase = "Ligando para " + p.nome;
        } else if (t == Comando.Tipo.LIGAR_WHATSAPP) {
            frase = "Ligando para " + p.nome + " pelo WhatsApp";
        } else if (t == Comando.Tipo.VIDEO_WHATSAPP) {
            frase = "Chamada de vídeo para " + p.nome + " pelo WhatsApp";
        } else {
            frase = "Abrindo conversa com " + p.nome;
        }
        esperar(frase, frase, new Runnable() {
            public void run() {
                boolean ok;
                boolean ocupado = t != Comando.Tipo.LIGAR && Acoes.emChamada(HomeActivity.this);
                if (t == Comando.Tipo.LIGAR) {
                    ok = Acoes.ligar(HomeActivity.this, p.numero);
                } else if (t == Comando.Tipo.CONVERSA_WHATSAPP) {
                    ok = Acoes.conversaWhatsApp(HomeActivity.this, p);
                } else {
                    ok = Acoes.ligarWhatsApp(HomeActivity.this, p, t == Comando.Tipo.VIDEO_WHATSAPP);
                }
                if (!ok) {
                    Voz.falar(HomeActivity.this, t == Comando.Tipo.LIGAR ? "Não consegui ligar."
                            : "Não achei o WhatsApp de " + p.nome);
                } else if (ocupado) {
                    Voz.falar(HomeActivity.this, "Já tem outra ligação aberta. Desligue e tente de novo.");
                }
            }
        });
    }

    /** Mostra CANCELAR enquanto fala; só age se ninguém cancelou. */
    private void esperar(String escrito, String falado, final Runnable acao) {
        final int minha = ++vez;
        escolhendo = true;
        setContentView(Estilo.telaEspera(this, escrito, new View.OnClickListener() {
            public void onClick(View v) {
                voltarAoInicio();
                Voz.falar(HomeActivity.this, "Cancelado");
            }
        }));
        Voz.falarEDepois(this, falado, new Runnable() {
            public void run() {
                if (minha == vez && naFrente) {
                    voltarAoInicio();
                    acao.run();
                }
            }
        });
    }

    /** Vários nomes parecidos: até quatro botões gigantes. */
    private void escolher(final Comando.Tipo t, List<Contato> achados) {
        vez++;
        escolhendo = true;
        LinearLayout tela = Estilo.tela(this);
        StringBuilder nomes = new StringBuilder("Qual deles? ");
        int n = Math.min(4, achados.size());
        for (int i = 0; i < n; i++) {
            final Contato p = achados.get(i);
            final String rotulo = rotulo(p, achados);
            nomes.append(rotulo.replaceAll("([0-9])", "$1 ")).append(". ");
            Estilo.Botao b = new Estilo.Botao(this, rotulo.toUpperCase(), 0,
                    i % 2 == 0 ? Estilo.AZUL : Estilo.BRANCO, i % 2 == 0 ? Estilo.BRANCO : Estilo.PRETO);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (t == Comando.Tipo.DESCONHECIDO) {
                        voltarAoInicio();
                        perguntar(p);
                    } else {
                        contato(t, p);
                    }
                }
            });
            Estilo.por(tela, b, 1);
        }
        Estilo.Botao cancelar = new Estilo.Botao(this, "CANCELAR", 0, Estilo.VERMELHO, Estilo.BRANCO);
        cancelar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                voltarAoInicio();
                Voz.falar(HomeActivity.this, "Cancelado");
            }
        });
        Estilo.por(tela, cancelar, 1);
        setContentView(tela);
        Voz.falar(this, nomes.toString());
    }

    private void voltarAoInicio() {
        vez++;
        if (escolhendo) {
            escolhendo = false;
            setContentView(principal);
        }
    }

    // ---------- Ciclo de vida ----------

    @Override
    protected void onResume() {
        super.onResume();
        naFrente = true;
        if (!Anunciador.ativo()) {
            Anunciador.restaurarVolume(this);
        }
    }

    @Override
    protected void onPause() {
        naFrente = false;
        boolean interrompeu = escolhendo || ouvindo;
        pararDeOuvir();
        voltarAoInicio();
        // não cortar o anúncio de quem está ligando
        if (interrompeu && !Anunciador.ativo()) {
            Voz.parar();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        destruirOuvido();
        relogio.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        // É a tela inicial: voltar só fecha a espera ou a lista de nomes
        if (escolhendo) {
            voltarAoInicio();
            Voz.parar();
        }
    }
}
