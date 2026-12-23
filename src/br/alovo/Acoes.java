package br.alovo;

import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.telecom.TelecomManager;
import java.util.Calendar;
import java.util.List;

/** Abre os aplicativos. Retorna false se não conseguiu; quem chama é que fala. */
public class Acoes {

    private static final String[] WHATS = {"com.whatsapp", "com.whatsapp.w4b"};
    private static final String[] YOUTUBE = {"com.google.android.youtube", "com.google.android.apps.youtube.mango"};

    private static final String[] FOTOS = {"com.miui.gallery", "com.google.android.apps.photos",
            "com.google.android.apps.photosgo"};

    /** Ícone do aplicativo instalado que o botão abre; null se não achar. */
    public static Drawable icone(Context ctx, Comando.Tipo tipo) {
        try {
            PackageManager pm = ctx.getPackageManager();
            if (tipo == Comando.Tipo.ABRIR_WHATSAPP) return iconeDe(pm, WHATS);
            if (tipo == Comando.Tipo.ABRIR_YOUTUBE) return iconeDe(pm, YOUTUBE);
            if (tipo == Comando.Tipo.ABRIR_FOTOS) return iconeDe(pm, FOTOS);
            if (tipo == Comando.Tipo.ABRIR_TELEFONE) {
                TelecomManager tm = (TelecomManager) ctx.getSystemService(Context.TELECOM_SERVICE);
                return iconeDe(pm, new String[]{tm.getDefaultDialerPackage()});
            }
            if (tipo == Comando.Tipo.ABRIR_CAMERA) {
                List<ResolveInfo> cameras = pm.queryIntentActivities(
                        new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), 0);
                if (!cameras.isEmpty()) return cameras.get(0).loadIcon(pm);
            }
        } catch (Exception e) {
            // fica o desenho padrão
        }
        return null;
    }

    private static Drawable iconeDe(PackageManager pm, String[] pacotes) {
        for (String pacote : pacotes) {
            try {
                if (pacote != null && pm.getLaunchIntentForPackage(pacote) != null) {
                    return pm.getApplicationIcon(pacote);
                }
            } catch (PackageManager.NameNotFoundException e) {
                // tenta o próximo
            }
        }
        return null;
    }

    public static boolean ligar(Context ctx, String numero) {
        if (numero == null || numero.length() == 0) return false;
        return abrir(ctx, new Intent(Intent.ACTION_CALL, Uri.fromParts("tel", numero, null)));
    }

    /** emergência só abre o discador: o Android não deixa ligar direto */
    public static boolean emergencia(Context ctx, String numero) {
        return abrir(ctx, new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", numero, null)));
    }

    private static final String MIME = "vnd.android.cursor.item/vnd.";

    /**
     * Com a permissão de acessibilidade: abre a conversa pelo número e toca no botão de ligar.
     * Sem ela: pede a chamada pela linha da agenda, que alguns celulares ignoram.
     */
    public static boolean ligarWhatsApp(Context ctx, Contato contato, boolean video) {
        for (String pacote : WHATS) {
            Uri dado = uriDado(acharDado(ctx, contato, MIME + pacote + (video ? ".video.call" : ".voip.call")));
            if (dado == null) continue;
            String numero = numeroWhatsApp(ctx, contato, pacote);
            if (ToqueWhatsApp.ligadoNosAjustes(ctx) && numero != null && !emChamada(ctx)) {
                if (abrirConversa(ctx, pacote, numero, true)) {
                    ToqueWhatsApp.armar(ctx.getApplicationContext(), contato.nome, numero, video);
                    return true;
                }
            }
            ToqueWhatsApp.guardar(ctx, "Pedido direto ao WhatsApp, sem o toque automático (passo 10 desligado).");
            if (abrir(ctx, PonteActivity.criar(ctx, dado, MIME + pacote + (video ? ".video.call" : ".voip.call"),
                    pacote, numero == null ? null : linkConversa(numero)))) return true;
        }
        return false;
    }

    public static boolean conversaWhatsApp(Context ctx, Contato contato) {
        for (String pacote : WHATS) {
            if (acharDado(ctx, contato, MIME + pacote + ".profile") < 0) continue;
            String numero = numeroWhatsApp(ctx, contato, pacote);
            if (numero != null && abrirConversa(ctx, pacote, numero, false)) return true;
        }
        return false;
    }

    private static Uri linkConversa(String numero) {
        return Uri.parse("whatsapp://send?phone=" + numero);
    }

    /** doZero fecha a conversa que estava aberta, para nunca tocar em ligar na pessoa errada. */
    private static boolean abrirConversa(Context ctx, String pacote, String numero, boolean doZero) {
        Intent i = new Intent(Intent.ACTION_VIEW, linkConversa(numero));
        i.setPackage(pacote);
        if (doZero) i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return abrir(ctx, i);
    }

    /** Número com código do país, só algarismos: do WhatsApp se der, senão o da agenda com 55. */
    private static String numeroWhatsApp(Context ctx, Contato contato, String pacote) {
        long id = acharDado(ctx, contato, MIME + pacote + ".profile");
        Cursor c = null;
        try {
            c = id < 0 ? null : ctx.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                    new String[]{ContactsContract.Data.DATA1, ContactsContract.Data.DATA3},
                    ContactsContract.Data._ID + "=?", new String[]{String.valueOf(id)}, null);
            if (c != null && c.moveToFirst()) {
                String jid = c.getString(0);
                if (jid != null && jid.endsWith("@s.whatsapp.net")) return jid.replaceAll("[^0-9]", "");
                String n = c.getString(1) == null ? "" : c.getString(1).replaceAll("[^0-9]", "");
                if (n.length() >= 12 && n.length() <= 15) return n;
            }
        } catch (Exception e) {
            // usa o número da agenda
        } finally {
            if (c != null) c.close();
        }
        String n = contato.numero.replaceAll("[^0-9]", "");
        if (contato.numero.trim().startsWith("+")) return n;
        n = n.replaceFirst("^0+", "");
        if (n.length() == 10 || n.length() == 11) return "55" + n;
        return n.length() >= 12 ? n : null;
    }

    /**
     * Usa a linha que o próprio WhatsApp grava na agenda. A pessoa pode estar salva mais de uma
     * vez e só um dos contatos ter essa linha: por isso procura também pelo número.
     */
    private static long acharDado(Context ctx, Contato contato, String mime) {
        if (contato == null) return -1;
        String fim = finalDoNumero(contato.numero);
        long id = -1;
        int melhor = 0;
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                    new String[]{ContactsContract.Data._ID, ContactsContract.Data.CONTACT_ID,
                            ContactsContract.Data.DATA1, ContactsContract.Data.DATA3},
                    ContactsContract.Data.MIMETYPE + "=?", new String[]{mime}, null);
            while (c != null && c.moveToNext()) {
                int nota = c.getLong(1) == contato.id ? 1 : 0;
                if (fim.length() == 8 && (fim.equals(finalDoNumero(c.getString(2)))
                        || fim.equals(finalDoNumero(c.getString(3))))) {
                    nota += 2;
                }
                if (nota > melhor) {
                    melhor = nota;
                    id = c.getLong(0);
                }
            }
        } catch (Exception e) {
            return -1;
        } finally {
            if (c != null) c.close();
        }
        return id;
    }

    private static Uri uriDado(long id) {
        return id < 0 ? null : Uri.parse("content://com.android.contacts/data/" + id);
    }

    /** O WhatsApp conhece esta pessoa? */
    public static boolean temWhatsApp(Context ctx, Contato contato) {
        return acharDado(ctx, contato, "vnd.android.cursor.item/vnd.com.whatsapp.profile") >= 0
                || acharDado(ctx, contato, "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile") >= 0;
    }

    /** 8 últimos algarismos: ignora +55, DDD e o nono dígito */
    private static String finalDoNumero(String s) {
        if (s == null) return "";
        int arroba = s.indexOf('@');
        String n = (arroba >= 0 ? s.substring(0, arroba) : s).replaceAll("[^0-9]", "");
        return n.length() > 8 ? n.substring(n.length() - 8) : n;
    }

    /** Quantos contatos o WhatsApp deixa chamar direto; -1 se não der para ler a agenda. */
    public static int contatosNoWhatsApp(Context ctx) {
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                    new String[]{ContactsContract.Data._ID},
                    ContactsContract.Data.MIMETYPE + " IN (?,?)",
                    new String[]{"vnd.android.cursor.item/vnd.com.whatsapp.voip.call",
                            "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call"}, null);
            return c == null ? -1 : c.getCount();
        } catch (Exception e) {
            return -1;
        } finally {
            if (c != null) c.close();
        }
    }

    /** Já existe uma ligação aberta (de qualquer app)? O WhatsApp costuma recusar outra. */
    public static boolean emChamada(Context ctx) {
        try {
            int modo = ((AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE)).getMode();
            return modo == AudioManager.MODE_IN_CALL || modo == AudioManager.MODE_IN_COMMUNICATION;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean abrirWhatsApp(Context ctx) {
        return abrirPacote(ctx, WHATS[0]) || abrirPacote(ctx, WHATS[1]);
    }

    public static boolean abrirYouTube(Context ctx) {
        return abrirPacote(ctx, YOUTUBE[0]) || abrirPacote(ctx, YOUTUBE[1])
                || abrir(ctx, new Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com")));
    }

    public static boolean buscarYouTube(Context ctx, String busca) {
        if (busca == null || busca.length() == 0) return abrirYouTube(ctx);
        for (String pacote : YOUTUBE) {
            Intent i = new Intent(Intent.ACTION_SEARCH);
            i.setPackage(pacote);
            i.putExtra(SearchManager.QUERY, busca);
            if (abrir(ctx, i)) return true;
        }
        return abrir(ctx, new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://m.youtube.com/results?search_query=" + Uri.encode(busca))));
    }

    public static boolean abrirConfiguracoes(Context ctx) {
        return abrir(ctx, new Intent(android.provider.Settings.ACTION_SETTINGS));
    }

    public static boolean abrirCamera(Context ctx) {
        return abrir(ctx, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
    }

    public static boolean abrirFotos(Context ctx) {
        for (String pacote : FOTOS) {
            if (abrirPacote(ctx, pacote)) return true;
        }
        if (abrir(ctx, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY))) return true;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setType("image/*");
        return abrir(ctx, i);
    }

    public static String horas() {
        Calendar agora = Calendar.getInstance();
        int h = agora.get(Calendar.HOUR_OF_DAY);
        int m = agora.get(Calendar.MINUTE);
        String hora;
        if (h == 0) hora = "É meia-noite";
        else if (h == 12) hora = "É meio-dia";
        else if (h == 1) hora = "É uma hora";
        else if (h == 2) hora = "São duas horas";
        else if (h == 22) hora = "São vinte e duas horas";
        else hora = "São " + h + " horas";
        if (m == 0) return hora + ".";
        return hora + " e " + m + (m == 1 ? " minuto." : " minutos.");
    }

    public static String bateria(Context ctx) {
        try {
            Intent i = ctx.getApplicationContext().registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int escala = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            if (nivel < 0 || escala <= 0) return "Não consegui ver a bateria.";
            int pct = nivel * 100 / escala;
            boolean carregando = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            String frase = "A bateria está em " + pct + " por cento.";
            if (carregando) return frase + " Está carregando.";
            if (pct <= 20) return frase + " Coloque o celular para carregar.";
            return frase;
        } catch (Exception e) {
            return "Não consegui ver a bateria.";
        }
    }

    private static boolean abrirPacote(Context ctx, String pacote) {
        try {
            Intent i = ctx.getPackageManager().getLaunchIntentForPackage(pacote);
            return i != null && abrir(ctx, i);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean abrir(Context ctx, Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
