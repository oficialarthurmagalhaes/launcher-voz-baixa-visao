package br.alovo;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Toca no botão de ligar do WhatsApp. Só olha a tela depois de armar(), por até 15 segundos,
 * só em janelas do WhatsApp e só toca se a conversa for da pessoa pedida.
 */
public class ToqueWhatsApp extends AccessibilityService {
    private static final long PRAZO = 15000;
    private static final Handler MAO = new Handler(Looper.getMainLooper());
    private static ToqueWhatsApp servico;

    private String nome;
    private String numero;
    private boolean video;
    private long armado;     // 0 = parado
    private long ultimoToque;
    private int toques;
    private boolean viuConversa;
    private boolean viuPessoa;
    private String topo = "";

    /** Ligado nos ajustes do Android e funcionando agora. */
    static boolean pronto() {
        return servico != null;
    }

    static boolean ligadoNosAjustes(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        ComponentName eu = new ComponentName(c, ToqueWhatsApp.class);
        return s != null && (s.contains(eu.flattenToString()) || s.contains(eu.flattenToShortString()));
    }

    static void armar(String nome, String numero, boolean video) {
        ToqueWhatsApp t = servico;
        if (t == null) return;
        t.parar();
        t.nome = nome;
        t.numero = numero;
        t.video = video;
        t.toques = 0;
        t.ultimoToque = 0;
        t.viuConversa = false;
        t.viuPessoa = false;
        t.topo = "";
        t.armado = SystemClock.elapsedRealtime();
        MAO.postDelayed(t.passo, 900);
    }

    private void parar() {
        armado = 0;
        MAO.removeCallbacks(passo);
    }

    private final Runnable passo = new Runnable() {
        public void run() {
            if (armado == 0) return;
            long agora = SystemClock.elapsedRealtime();
            if (Acoes.emChamada(ToqueWhatsApp.this)) {
                guardar("Funcionou: a ligação começou.");
                parar();
                return;
            }
            if (agora - armado > PRAZO) {
                falhou();
                return;
            }
            try {
                olhar(agora);
            } catch (Exception e) {
                // a tela mudou no meio da leitura: tenta de novo
            }
            if (armado != 0) MAO.postDelayed(this, 300);
        }
    };

    private void olhar(long agora) {
        if (toques >= 3 || agora - ultimoToque < 900) return;
        List<BotaoLigar.No> nos = new ArrayList<BotaoLigar.No>();
        List<AccessibilityNodeInfo> origem = new ArrayList<AccessibilityNodeInfo>();
        int altura = getResources().getDisplayMetrics().heightPixels;
        int largura = getResources().getDisplayMetrics().widthPixels;
        for (AccessibilityWindowInfo j : getWindows()) {
            AccessibilityNodeInfo raiz = j.getRoot();
            if (raiz == null || !doWhatsApp(raiz)) continue;
            Rect r = new Rect();
            j.getBoundsInScreen(r);
            boolean principal = r.width() >= largura * 0.9 && r.height() >= altura * 0.7;
            juntar(raiz, nos, origem, principal, false, false, 0);
        }
        if (nos.isEmpty()) return;
        int i;
        if (toques == 0) {
            anotarTopo(nos, altura);
            if (!BotaoLigar.conversaCerta(nos, nome, numero)) return;
            viuPessoa = true;
            i = BotaoLigar.noTopo(nos, video, altura);
        } else {
            i = BotaoLigar.confirmar(nos, video, altura);
        }
        if (i == BotaoLigar.ESPERAR) return;
        if (tocar(origem.get(i))) {
            toques++;
            ultimoToque = agora;
        }
    }

    private static boolean doWhatsApp(AccessibilityNodeInfo n) {
        CharSequence p = n.getPackageName();
        return p != null && ("com.whatsapp".contentEquals(p) || "com.whatsapp.w4b".contentEquals(p));
    }

    private static void juntar(AccessibilityNodeInfo n, List<BotaoLigar.No> nos, List<AccessibilityNodeInfo> origem,
            boolean principal, boolean naLista, boolean clicavelAcima, int nivel) {
        if (n == null || nivel > 40 || nos.size() > 1500) return;
        String id = n.getViewIdResourceName() == null ? "" : n.getViewIdResourceName();
        String classe = n.getClassName() == null ? "" : n.getClassName().toString();
        // na conversa, tudo que rola é mensagem; em menus, a lista tem as opções
        if (principal && (id.endsWith("/list") || id.endsWith("/messages_list") || id.endsWith("/conversation_listview")
                || classe.endsWith("ListView") || classe.endsWith("RecyclerView"))) {
            naLista = true;
        }
        if (naLista) return; // não lê as mensagens
        boolean clicavel = clicavelAcima || (n.isClickable() && n.isEnabled());
        if (n.isVisibleToUser()) {
            BotaoLigar.No no = new BotaoLigar.No();
            no.id = id;
            no.texto = n.getText() == null ? "" : n.getText().toString();
            no.descricao = n.getContentDescription() == null ? "" : n.getContentDescription().toString();
            Rect r = new Rect();
            n.getBoundsInScreen(r);
            no.meioY = r.centerY();
            no.clicavel = clicavel;
            no.janelaPrincipal = principal;
            nos.add(no);
            origem.add(n);
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            juntar(n.getChild(i), nos, origem, principal, false, clicavel, nivel + 1);
        }
    }

    private static boolean tocar(AccessibilityNodeInfo n) {
        for (int i = 0; n != null && i < 8; i++) {
            if (n.isClickable() && n.isEnabled()) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            n = n.getParent();
        }
        return false;
    }

    /** Só nomes de botões do alto da conversa, para descobrir o que mudou se falhar. */
    private void anotarTopo(List<BotaoLigar.No> nos, int altura) {
        StringBuilder b = new StringBuilder();
        for (BotaoLigar.No no : nos) {
            if (no.id.endsWith("/conversation_contact_name")) viuConversa = true;
            if (!no.clicavel || no.meioY > altura / 5 || b.length() > 500) continue;
            String id = no.id.substring(no.id.lastIndexOf('/') + 1);
            if (id.length() == 0 && no.descricao.length() == 0) continue;
            b.append("[").append(id).append(" | ").append(no.descricao).append("] ");
        }
        if (b.length() > 0) topo = b.toString();
    }

    private void falhou() {
        String motivo = !viuConversa ? "a conversa não abriu"
                : !viuPessoa ? "o nome no alto da conversa não bateu com o contato"
                : toques == 0 ? "não achei o botão de ligar"
                : "toquei no botão, mas a ligação não começou";
        guardar("Falhou: " + motivo + ". Toques: " + toques + ". Botões: " + topo);
        parar();
        Voz.falar(this, "A ligação não começou, porque " + motivo + ".");
    }

    private void guardar(String s) {
        getSharedPreferences("config", MODE_PRIVATE).edit().putString("toque", s).apply();
    }

    static String ultimaTentativa(Context c) {
        return c.getSharedPreferences("config", MODE_PRIVATE).getString("toque", null);
    }

    @Override
    protected void onServiceConnected() {
        servico = this;
    }

    @Override
    public boolean onUnbind(android.content.Intent i) {
        parar();
        servico = null;
        return super.onUnbind(i);
    }

    @Override
    public void onDestroy() {
        parar();
        if (servico == this) servico = null;
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        // de propósito: não acompanha o uso do celular
    }

    @Override
    public void onInterrupt() {
    }
}
