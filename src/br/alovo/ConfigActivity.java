package br.alovo;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Ajustes, para o neto preparar o celular. */
public class ConfigActivity extends Activity {
    private static final String[] PERMISSOES = {
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        "android.permission.ANSWER_PHONE_CALLS",
        Manifest.permission.RECORD_AUDIO
    };

    private LinearLayout corpo;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackgroundColor(Estilo.PRETO);
        rolagem.setFitsSystemWindows(true);
        corpo = new LinearLayout(this);
        corpo.setOrientation(LinearLayout.VERTICAL);
        int m = Estilo.dp(this, 16);
        corpo.setPadding(m, m, m, m);
        rolagem.addView(corpo);
        setContentView(rolagem);
    }

    @Override
    protected void onResume() {
        super.onResume();
        montar();
    }

    @Override
    public void onRequestPermissionsResult(int pedido, String[] p, int[] r) {
        montar();
    }

    private void montar() {
        corpo.removeAllViews();
        texto("AJUSTES DO ALÔ VÔ", 22);
        texto("Para voltar aqui: segure a hora por 3 segundos ou toque em FALAR e diga \"ajustes\". "
                + "Para as configurações do celular, diga \"abrir configurações\".", 18);
        botao("Configurações do Android", abrir(new Intent(Settings.ACTION_SETTINGS)));

        boolean permitido = true;
        for (String p : PERMISSOES) {
            permitido &= checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED;
        }
        passo(permitido, "1. Permissões", "Contatos, telefone, histórico de chamadas e microfone. "
                + "Se a janela não aparecer, abra as informações do app > Permissões.");
        botao("Dar permissões", new View.OnClickListener() {
            public void onClick(View v) {
                requestPermissions(PERMISSOES, 1);
            }
        });
        botaoInfo();

        String ouvintes = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        String servico = new ComponentName(getPackageName(), "br.alovo.Notificacoes").flattenToString();
        passo(ouvintes != null && ouvintes.contains(servico), "2. Acesso a notificações",
                "Para anunciar chamadas e ler mensagens do WhatsApp. No Android 13 ou mais novo, se estiver "
                + "bloqueado: Informações do app > \u22ee > Permitir configurações restritas, e tente de novo.");
        botao("Abrir acesso a notificações", abrir(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));
        botaoInfo();

        passo(Settings.canDrawOverlays(this), "3. Sobrepor a outros apps",
                "Para mostrar os botões de atender e desligar por cima da tela.");
        botao("Permitir sobreposição", abrir(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote())));

        PowerManager energia = (PowerManager) getSystemService(POWER_SERVICE);
        passo(energia.isIgnoringBatteryOptimizations(getPackageName()), "4. Ignorar otimização de bateria",
                "Para o celular não fechar o app.");
        botao("Liberar bateria", abrir(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pacote())));

        Intent casa = new Intent(Intent.ACTION_MAIN);
        casa.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo atual = getPackageManager().resolveActivity(casa, PackageManager.MATCH_DEFAULT_ONLY);
        passo(atual != null && atual.activityInfo != null
                        && getPackageName().equals(atual.activityInfo.packageName),
                "5. Tela inicial padrão",
                "Escolha Alô Vô. Neste mesmo lugar dá para voltar à tela inicial antiga.");
        botao("Escolher tela inicial", abrir(new Intent(Settings.ACTION_HOME_SETTINGS)));

        passo(null, "6. Só Xiaomi (conferir à mão)",
                "Ligue \"Mostrar na tela de bloqueio\", \"Abrir janelas pop-up em segundo plano\" "
                + "e o Início automático.");
        botao("Permissões da Xiaomi", new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent("miui.intent.action.APP_PERM_EDITOR");
                i.putExtra("extra_pkgname", getPackageName());
                try {
                    startActivity(i);
                } catch (Exception e) {
                    tentar(informacoes());
                }
            }
        });

        passo(null, "7. Letras grandes", "Aumente a fonte e o tamanho da tela do sistema. "
                + "No WhatsApp: Configurações > Conversas > Tamanho da fonte > Grande.");
        botao("Abrir ajustes de tela", abrir(new Intent(Settings.ACTION_DISPLAY_SETTINGS)));

        passo(null, "8. Dois chips", "Se o celular tem dois chips, escolha um padrão para chamadas. "
                + "Senão ele pergunta qual usar a cada ligação.");
        botao("Configurações do Android", abrir(new Intent(Settings.ACTION_SETTINGS)));

        int zap = Acoes.contatosNoWhatsApp(this);
        passo(zap > 0, "9. Ligar pelo WhatsApp", zap > 0
                ? zap + " contatos prontos para ligar pelo WhatsApp."
                : "Nenhum contato pronto. Nas configurações do Android, em Apps > WhatsApp > Permissões, "
                + "libere Contatos. Depois abra o WhatsApp, toque em nova conversa e atualize a lista.");

        passo(ToqueWhatsApp.ligadoNosAjustes(this) && ToqueWhatsApp.pronto(), "10. Ajuda para ligar pelo WhatsApp",
                "Alguns celulares não deixam o app ligar direto. Com esta permissão de acessibilidade, o Alô Vô "
                + "abre a conversa e toca no botão de ligar por você. Ela é forte: permite ler e tocar na tela. "
                + "O Alô Vô só usa no WhatsApp, por até 15 segundos depois do pedido.\n"
                + "Em Acessibilidade, procure \"Apps baixados\" e ligue \"Alô Vô: ligar pelo WhatsApp\". "
                + "Se estiver bloqueado: Informações do app > \u22ee > Permitir configurações restritas.");
        botao("Abrir acessibilidade", abrir(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        botaoInfo();
        String tentativa = ToqueWhatsApp.ultimaTentativa(this);
        if (tentativa != null) {
            texto("Última ligação pelo WhatsApp: " + tentativa, 16);
        }

        passo(null, "11. Testar o anúncio", "Ouça como o celular vai dizer quem está ligando.");
        botao("Testar anúncio", new View.OnClickListener() {
            public void onClick(View v) {
                Anunciador.testar(ConfigActivity.this);
            }
        });

        botao("Fechar", new View.OnClickListener() {
            public void onClick(View v) {
                finish();
            }
        });
    }

    /** feito == null: passo que não dá para verificar. */
    private void passo(Boolean feito, String titulo, String explicacao) {
        String marca = feito == null ? "\u2022" : feito.booleanValue() ? "\u2713" : "\u2717";
        TextView t = texto(marca + " " + titulo, 20);
        if (feito != null) {
            t.setTextColor(feito.booleanValue() ? 0xFF69F0AE : 0xFFFF8A80);
        }
        texto(explicacao, 18);
    }

    private TextView texto(String s, float tamanho) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Estilo.BRANCO);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, tamanho);
        t.setPadding(0, Estilo.dp(this, 10), 0, 0);
        corpo.addView(t);
        return t;
    }

    private void botao(String nome, View.OnClickListener ao) {
        Button b = new Button(this);
        b.setText(nome);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        b.setContentDescription(nome);
        b.setOnClickListener(ao);
        corpo.addView(b);
    }

    private void botaoInfo() {
        botao("Informações do app", abrir(informacoes()));
    }

    private Uri pacote() {
        return Uri.parse("package:" + getPackageName());
    }

    private Intent informacoes() {
        return new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote());
    }

    private View.OnClickListener abrir(final Intent i) {
        return new View.OnClickListener() {
            public void onClick(View v) {
                tentar(i);
            }
        };
    }

    private void tentar(Intent i) {
        try {
            startActivity(i);
        } catch (Exception e) {
            Voz.falar(this, "Não consegui abrir este ajuste.");
        }
    }
}
