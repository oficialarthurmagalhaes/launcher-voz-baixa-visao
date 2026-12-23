package br.alovo;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Lista de contatos com nomes enormes. */
public class TelefoneActivity extends Activity {
    private final List<Contato> contatos = new ArrayList<Contato>();
    private BaseAdapter adaptador;
    private View lista;
    private TextView aviso;
    private Contato pessoa;     // pessoa aberta (null = lista)
    private long pedido = -1;   // veio pelo extra "contato"
    private boolean naFrente;
    private boolean naLista = true;
    private int vez;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        pedido = getIntent().getLongExtra("contato", -1);
        lista = montarLista();
        setContentView(lista);
    }

    private View montarLista() {
        LinearLayout tela = Estilo.tela(this);
        aviso = Estilo.titulo(this, "ABRINDO...", 36);
        tela.addView(aviso);

        adaptador = new BaseAdapter() {
            public int getCount() {
                return contatos.size();
            }

            public Object getItem(int i) {
                return contatos.get(i);
            }

            public long getItemId(int i) {
                return contatos.get(i).id;
            }

            public View getView(int i, View velha, ViewGroup pai) {
                TextView t = (TextView) velha;
                if (t == null) {
                    t = Estilo.titulo(TelefoneActivity.this, "", 40);
                    t.setLayoutParams(new AbsListView.LayoutParams(
                            AbsListView.LayoutParams.MATCH_PARENT, Estilo.dp(TelefoneActivity.this, 114)));
                    t.setMaxLines(2);
                    t.setLineSpacing(0, 0.9f);
                    t.setEllipsize(TextUtils.TruncateAt.END);
                    int m = Estilo.dp(TelefoneActivity.this, 8);
                    t.setPadding(m, 0, m, 0);
                }
                t.setText(contatos.get(i).nome.toUpperCase());
                t.setContentDescription(contatos.get(i).nome);
                return t;
            }
        };
        ListView l = new ListView(this);
        l.setAdapter(adaptador);
        l.setDivider(new ColorDrawable(Estilo.AMARELO));
        l.setDividerHeight(Estilo.dp(this, 4));
        l.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> a, View v, int i, long id) {
                abrirPessoa(contatos.get(i));
            }
        });
        Estilo.por(tela, l, 1);

        LinearLayout barra = new LinearLayout(this);
        Estilo.Botao voltar = new Estilo.Botao(this, "VOLTAR", 0, Estilo.AMARELO, Estilo.PRETO);
        voltar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Voz.falar(TelefoneActivity.this, "Voltar");
                finish();
            }
        });
        Estilo.Botao sos = new Estilo.Botao(this, "EMERGÊNCIA 192", 0, Estilo.VERMELHO, Estilo.BRANCO);
        sos.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmarEmergencia();
            }
        });
        int m = Estilo.dp(this, 4);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        p.setMargins(m, m, m, m);
        barra.addView(voltar, p);
        barra.addView(sos, p);
        tela.addView(barra, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Estilo.dp(this, 110)));
        return tela;
    }

    private void carregar() {
        new Thread() {
            @Override
            public void run() {
                List<Contato> lidos = null;
                try {
                    lidos = Agenda.listar(getApplicationContext());
                } catch (Exception e) {
                    // sem permissão de contatos
                }
                final List<Contato> r = lidos;
                runOnUiThread(new Runnable() {
                    public void run() {
                        mostrarContatos(r);
                    }
                });
            }
        }.start();
    }

    private void mostrarContatos(List<Contato> lidos) {
        if (isFinishing()) {
            return;
        }
        contatos.clear();
        if (lidos != null) {
            contatos.addAll(lidos);
        }
        adaptador.notifyDataSetChanged();
        aviso.setText("SEM CONTATOS");
        aviso.setVisibility(contatos.isEmpty() ? View.VISIBLE : View.GONE);
        if (contatos.isEmpty() && naFrente) {
            Voz.falar(this, "Não achei contatos. Peça para ajustar as permissões");
        }
        if (pedido >= 0 && pessoa == null) {
            for (Contato c : contatos) {
                if (c.id == pedido) {
                    abrirPessoa(c);
                    break;
                }
            }
        }
    }

    private void abrirPessoa(Contato c) {
        pessoa = c;
        mostrarPessoa();
        Voz.falar(this, c.nome + ". Telefone, WhatsApp ou vídeo?");
    }

    private void mostrarPessoa() {
        vez++;
        naLista = false;
        LinearLayout tela = Estilo.tela(this);
        Estilo.Botao nome = new Estilo.Botao(this, pessoa.nome.toUpperCase(), 0, Estilo.PRETO, Estilo.BRANCO);
        nome.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Voz.falar(TelefoneActivity.this, pessoa.nome);
            }
        });
        Estilo.por(tela, nome, 1.2f);
        acao(tela, "TELEFONE", R.drawable.ic_telefone, Estilo.AZUL, Comando.Tipo.LIGAR);
        acao(tela, "WHATSAPP", R.drawable.ic_balao, Estilo.VERDE, Comando.Tipo.LIGAR_WHATSAPP);
        acao(tela, "VÍDEO", R.drawable.ic_camera, Estilo.ROXO, Comando.Tipo.VIDEO_WHATSAPP);
        Estilo.Botao voltar = new Estilo.Botao(this, "VOLTAR", 0, Estilo.AMARELO, Estilo.PRETO);
        voltar.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Voz.falar(TelefoneActivity.this, "Voltar");
                voltar();
            }
        });
        Estilo.por(tela, voltar, 1.3f);
        setContentView(tela);
    }

    private void acao(LinearLayout tela, String nome, int icone, int cor, final Comando.Tipo tipo) {
        Estilo.Botao b = new Estilo.Botao(this, nome, icone, cor, Estilo.BRANCO);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                chamar(tipo);
            }
        });
        Estilo.por(tela, b, 1.3f);
    }

    private void chamar(final Comando.Tipo tipo) {
        final Contato c = pessoa;
        String frase = "Ligando para " + c.nome;
        if (tipo == Comando.Tipo.LIGAR_WHATSAPP) {
            frase += " pelo WhatsApp";
        } else if (tipo == Comando.Tipo.VIDEO_WHATSAPP) {
            frase = "Chamada de vídeo para " + c.nome;
        }
        final int minha = ++vez;
        setContentView(Estilo.telaEspera(this, frase, new View.OnClickListener() {
            public void onClick(View v) {
                Voz.falar(TelefoneActivity.this, "Cancelado");
                mostrarPessoa();
            }
        }));
        Voz.falarEDepois(this, frase, new Runnable() {
            public void run() {
                if (minha != vez || !naFrente) {
                    return;
                }
                mostrarPessoa();
                boolean ok = tipo == Comando.Tipo.LIGAR
                        ? Acoes.ligar(TelefoneActivity.this, c.numero)
                        : Acoes.ligarWhatsApp(TelefoneActivity.this, c, tipo == Comando.Tipo.VIDEO_WHATSAPP);
                if (!ok) {
                    Voz.falar(TelefoneActivity.this, "Não consegui ligar.");
                }
            }
        });
    }

    private void confirmarEmergencia() {
        naLista = false;
        LinearLayout tela = Estilo.tela(this);
        Estilo.por(tela, new Estilo.Botao(this, "CHAMAR AMBULÂNCIA?", 0, Estilo.PRETO, Estilo.BRANCO), 1)
                .setClickable(false);
        Estilo.Botao sim = new Estilo.Botao(this, "SIM, 192", 0, Estilo.VERMELHO, Estilo.BRANCO);
        sim.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                voltar();
                if (Acoes.emergencia(TelefoneActivity.this, "192")) {
                    Voz.falar(TelefoneActivity.this, "Toque no botão verde para ligar");
                } else {
                    Voz.falar(TelefoneActivity.this, "Não consegui abrir o telefone.");
                }
            }
        });
        Estilo.por(tela, sim, 1.2f);
        Estilo.Botao nao = new Estilo.Botao(this, "NÃO", 0, Estilo.AMARELO, Estilo.PRETO);
        nao.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Voz.falar(TelefoneActivity.this, "Cancelado");
                voltar();
            }
        });
        Estilo.por(tela, nao, 1.2f);
        setContentView(tela);
        Voz.falar(this, "Chamar a ambulância? Para sim, toque no vermelho, no meio. Para não, toque embaixo.");
    }

    private void voltar() {
        vez++;
        if (pessoa != null && pedido >= 0) {
            finish();
            return;
        }
        pessoa = null;
        naLista = true;
        setContentView(lista);
    }

    @Override
    public void onBackPressed() {
        if (naLista) {
            finish();
        } else {
            Voz.parar();
            voltar();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        naFrente = true;
        carregar();
    }

    @Override
    protected void onPause() {
        naFrente = false;
        vez++;
        super.onPause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Se saiu no meio de "Ligando para...", volta à tela da pessoa
        if (pessoa != null && !isFinishing()) {
            mostrarPessoa();
        }
    }
}
