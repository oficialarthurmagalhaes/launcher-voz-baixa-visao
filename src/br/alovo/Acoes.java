package br.alovo;

import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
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

    public static boolean ligarWhatsApp(Context ctx, Contato contato, boolean video) {
        String tipo = video ? "video.call" : "voip.call";
        return abrirDado(ctx, contato, "com.whatsapp", "vnd.android.cursor.item/vnd.com.whatsapp." + tipo)
                || abrirDado(ctx, contato, "com.whatsapp.w4b", "vnd.android.cursor.item/vnd.com.whatsapp.w4b." + tipo);
    }

    public static boolean conversaWhatsApp(Context ctx, Contato contato) {
        return abrirDado(ctx, contato, "com.whatsapp", "vnd.android.cursor.item/vnd.com.whatsapp.profile")
                || abrirDado(ctx, contato, "com.whatsapp.w4b", "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile");
    }

    /** usa a linha que o próprio WhatsApp grava na agenda */
    private static boolean abrirDado(Context ctx, Contato contato, String pacote, String mime) {
        if (contato == null) return false;
        long id = -1;
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                    new String[]{ContactsContract.Data._ID},
                    ContactsContract.Data.CONTACT_ID + "=? AND " + ContactsContract.Data.MIMETYPE + "=?",
                    new String[]{String.valueOf(contato.id), mime}, null);
            if (c != null && c.moveToFirst()) id = c.getLong(0);
        } catch (Exception e) {
            return false;
        } finally {
            if (c != null) c.close();
        }
        if (id < 0) return false;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(Uri.parse("content://com.android.contacts/data/" + id), mime);
        i.setPackage(pacote);
        return abrir(ctx, i);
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
