package br.alovo;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CallLog;
import android.provider.ContactsContract;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Leitura da agenda e do registro de chamadas. */
public class Agenda {

    /** um por pessoa, com o melhor número; favoritos primeiro, depois alfabética */
    public static List<Contato> listar(Context ctx) {
        Map<Long, Contato> pessoas = new LinkedHashMap<Long, Contato>();
        Map<Long, Integer> notas = new LinkedHashMap<Long, Integer>();
        Cursor c = null;
        try {
            c = ctx.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.STARRED,
                            ContactsContract.CommonDataKinds.Phone.TYPE,
                            ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY},
                    null, null, null);
            while (c != null && c.moveToNext()) {
                long id = c.getLong(0);
                String nome = c.getString(1);
                String numero = c.getString(2);
                if (nome == null || numero == null) continue;
                int nota = (c.getInt(5) != 0 ? 2 : 0)
                        + (c.getInt(4) == ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE ? 1 : 0);
                Integer atual = notas.get(id);
                if (atual == null || nota > atual) {
                    notas.put(id, nota);
                    pessoas.put(id, new Contato(id, nome, numero, c.getInt(3) != 0));
                }
            }
        } catch (Exception e) {
            // sem permissão: lista vazia
        } finally {
            if (c != null) c.close();
        }
        List<Contato> lista = new ArrayList<Contato>();
        Set<String> vistos = new LinkedHashSet<String>();
        for (Contato p : pessoas.values()) {
            // contato salvo duas vezes: mesmo nome e mesmos 8 últimos algarismos
            String n = p.numero.replaceAll("[^0-9]", "");
            if (n.length() > 8) n = n.substring(n.length() - 8);
            if (vistos.add(p.nome.trim().toLowerCase(new Locale("pt", "BR")) + "|" + n)) lista.add(p);
        }
        final Collator ordem = Collator.getInstance(new Locale("pt", "BR"));
        Collections.sort(lista, new Comparator<Contato>() {
            @Override
            public int compare(Contato a, Contato b) {
                if (a.favorito != b.favorito) return a.favorito ? -1 : 1;
                return ordem.compare(a.nome, b.nome);
            }
        });
        return lista;
    }

    /** nome de quem tem o número, ou null */
    public static String nomeDoNumero(Context ctx, String numero) {
        if (numero == null || numero.length() == 0) return null;
        Cursor c = null;
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(numero));
            c = ctx.getContentResolver().query(uri,
                    new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Exception e) {
            // sem permissão
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    /** ligações perdidas das últimas 24 horas, até 3 nomes */
    public static String ultimasPerdidas(Context ctx) {
        Set<String> nomes = new LinkedHashSet<String>();
        Cursor c = null;
        try {
            long desde = System.currentTimeMillis() - 24L * 60 * 60 * 1000;
            c = ctx.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME},
                    CallLog.Calls.TYPE + "=? AND " + CallLog.Calls.DATE + ">?",
                    new String[]{String.valueOf(CallLog.Calls.MISSED_TYPE), String.valueOf(desde)},
                    CallLog.Calls.DATE + " DESC");
            if (c == null) return "Não consegui ver as ligações.";
            while (nomes.size() < 3 && c.moveToNext()) {
                String nome = c.getString(1);
                if (nome == null || nome.length() == 0) nome = nomeDoNumero(ctx, c.getString(0));
                nomes.add(nome == null ? "número desconhecido" : nome);
            }
        } catch (Exception e) {
            return "Não tenho permissão para ver as ligações.";
        } finally {
            if (c != null) c.close();
        }
        if (nomes.isEmpty()) return "Ninguém ligou sem você atender.";
        List<String> l = new ArrayList<String>(nomes);
        StringBuilder frase = new StringBuilder("Ligações perdidas de ");
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) frase.append(i == l.size() - 1 ? " e " : ", ");
            frase.append(l.get(i));
        }
        return frase.append('.').toString();
    }
}
