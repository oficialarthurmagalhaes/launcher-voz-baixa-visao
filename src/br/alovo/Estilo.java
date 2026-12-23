package br.alovo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Botões e textos gigantes, de alto contraste. */
public class Estilo {
    public static final int PRETO = 0xFF000000;
    public static final int BRANCO = 0xFFFFFFFF;
    public static final int AMARELO = 0xFFFFD600;
    public static final int AZUL = 0xFF0D47A1;
    public static final int VERDE = 0xFF00701A;
    public static final int VERMELHO = 0xFFC50000;
    public static final int ROXO = 0xFF7B1FA2;
    public static final int CINZA = 0xFF424242;

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    /** Botão que desenha ícone e texto no maior tamanho que couber. */
    public static class Botao extends View {
        private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fundo = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF area = new RectF();
        private final int corFundo;
        private final int corTexto;
        private Drawable icone;
        private String texto;
        private boolean emPe;
        private boolean iconeReal; // ícone colorido do próprio aplicativo

        public Botao(Context c, String texto, int iconeRes, int corFundo, int corTexto) {
            super(c);
            this.texto = texto;
            this.corFundo = corFundo;
            this.corTexto = corTexto;
            if (iconeRes != 0) {
                icone = c.getDrawable(iconeRes).mutate();
            }
            tinta.setTypeface(Typeface.DEFAULT_BOLD);
            setClickable(true);
            setFocusable(true);
            setContentDescription(texto);
        }

        /** Ícone em cima do texto (botão FALAR). */
        public Botao emPe() {
            emPe = true;
            return this;
        }

        /** Troca o desenho pelo ícone do aplicativo instalado; null mantém o desenho. */
        public Botao comIcone(Drawable d) {
            if (d != null) {
                icone = d;
                iconeReal = true;
            }
            return this;
        }

        public void setTexto(String t) {
            texto = t;
            setContentDescription(t);
            invalidate();
        }

        /** Vibra no toque: quem não enxerga sente que apertou. */
        @Override
        public boolean performClick() {
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            return super.performClick();
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override
        public CharSequence getAccessibilityClassName() {
            return "android.widget.Button";
        }

        @Override
        protected void onDraw(Canvas tela) {
            float w = getWidth();
            float h = getHeight();
            float margem = dp(getContext(), 8);
            fundo.setColor(isPressed() ? CINZA : corFundo);
            area.set(0, 0, w, h);
            tela.drawRoundRect(area, margem * 2, margem * 2, fundo);
            tinta.setColor(isPressed() ? BRANCO : corTexto);

            float lado = 0;
            float largura = w - 2 * margem;
            float altura = h - margem;
            if (icone != null) {
                if (!iconeReal) {
                    icone.setTint(tinta.getColor());
                }
                if (emPe) {
                    lado = h * 0.55f;
                    altura = h - lado - margem;
                } else {
                    lado = Math.min(h * (iconeReal ? 0.8f : 0.6f), w * (iconeReal ? 0.2f : 0.17f));
                    largura -= lado + margem;
                }
            }

            // Uma linha ou duas (nomes compridos): fica a que der letra maior
            String[] linhas = {texto};
            float tamanho = caber(linhas, largura, altura);
            int meio = texto.length() / 2;
            int corte = -1;
            for (int i = 0; i < texto.length(); i++) {
                if (texto.charAt(i) == ' ' && (corte < 0 || Math.abs(i - meio) < Math.abs(corte - meio))) {
                    corte = i;
                }
            }
            if (corte > 0) {
                String[] duas = {texto.substring(0, corte), texto.substring(corte + 1)};
                float t2 = caber(duas, largura, altura);
                if (t2 > tamanho) {
                    linhas = duas;
                    tamanho = t2;
                }
            }
            tinta.setTextSize(tamanho);
            float maior = 0;
            for (String l : linhas) {
                maior = Math.max(maior, tinta.measureText(l));
            }
            float alturaLinha = tamanho * 1.05f;
            float bloco = alturaLinha * linhas.length;
            float xTexto;
            float topo;
            if (icone != null && emPe) {
                float y = (h - lado - bloco) / 2;
                desenharIcone(tela, (w - lado) / 2, y, lado);
                topo = y + lado;
                xTexto = (w - maior) / 2;
            } else {
                float x = (w - maior - (icone != null ? lado + margem : 0)) / 2;
                if (icone != null) {
                    desenharIcone(tela, x, (h - lado) / 2, lado);
                    x += lado + margem;
                }
                xTexto = x;
                topo = (h - bloco) / 2;
            }
            for (int i = 0; i < linhas.length; i++) {
                float x = xTexto + (maior - tinta.measureText(linhas[i])) / 2;
                float base = topo + alturaLinha * i + alturaLinha / 2 - (tinta.ascent() + tinta.descent()) / 2;
                tela.drawText(linhas[i], x, base, tinta);
            }
        }

        private float caber(String[] linhas, float largura, float altura) {
            tinta.setTextSize(100);
            float maior = 1;
            for (String l : linhas) {
                maior = Math.max(maior, tinta.measureText(l));
            }
            return Math.min(100 * largura / maior, altura * 0.85f / (linhas.length * 1.05f));
        }

        private void desenharIcone(Canvas tela, float x, float y, float lado) {
            if (iconeReal) {
                // placa atrás do ícone: verde sobre verde não some
                tinta.setColor(isPressed() ? BRANCO : corTexto);
                area.set(x, y, x + lado, y + lado);
                tela.drawRoundRect(area, lado * 0.24f, lado * 0.24f, tinta);
                float borda = lado * 0.07f;
                x += borda;
                y += borda;
                lado -= 2 * borda;
            }
            icone.setBounds((int) x, (int) y, (int) (x + lado), (int) (y + lado));
            icone.draw(tela);
        }
    }

    /** Tela vertical preta que respeita as barras do sistema. */
    public static LinearLayout tela(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundColor(PRETO);
        l.setFitsSystemWindows(true);
        return l;
    }

    /** Adiciona uma view ocupando a largura toda, com altura por peso. */
    public static <T extends View> T por(LinearLayout tela, T v, float peso) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, peso);
        int m = dp(tela.getContext(), 4);
        p.setMargins(m, m, m, m);
        tela.addView(v, p);
        return v;
    }

    public static TextView titulo(Context c, String texto, float tamanhoDp) {
        TextView t = new TextView(c);
        t.setText(texto);
        t.setTextColor(BRANCO);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, tamanhoDp);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** Tela "Ligando para X" com o botão CANCELAR gigante. */
    public static View telaEspera(Context c, String frase, View.OnClickListener cancelar) {
        LinearLayout l = tela(c);
        por(l, new Botao(c, frase.toUpperCase(), 0, PRETO, BRANCO), 1).setClickable(false);
        por(l, new Botao(c, "CANCELAR", 0, VERMELHO, BRANCO), 1.4f).setOnClickListener(cancelar);
        return l;
    }
}
