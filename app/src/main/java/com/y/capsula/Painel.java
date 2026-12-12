package com.y.capsula;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import de.robv.android.xposed.XposedBridge;

/** Painel "Fonte e Cor", aberto ao segurar a cápsula. Visual de vidro fosco. */
final class Painel {
    private static Dialog aberto;

    static void abrir(Context c) {
        if (aberto != null && aberto.isShowing()) return;
        try {
            final float d = c.getResources().getDisplayMetrics().density;
            final Dialog dlg = new Dialog(c, android.R.style.Theme_DeviceDefault_Dialog);
            LinearLayout l = new LinearLayout(c);
            l.setOrientation(LinearLayout.VERTICAL);
            int p = (int) (18 * d);
            l.setPadding(p, (int) (14 * d), p, p);

            TextView cab = new TextView(c);
            cab.setText("Fonte e Cor");
            cab.setTextSize(16);
            cab.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            cab.setTextColor(0xFFFFFFFF);
            cab.setGravity(Gravity.CENTER);
            cab.setPadding(0, 0, 0, (int) (12 * d));
            l.addView(cab);

            // quatro miniaturas "12"; a escolhida ganha moldura arredondada
            LinearLayout fontes = new LinearLayout(c);
            Typeface[] tipos = {Typeface.create("sans-serif-condensed", Typeface.BOLD),
                    Typeface.create("sans-serif-thin", Typeface.NORMAL),
                    Typeface.create("sans-serif-medium", Typeface.NORMAL),
                    Typeface.create("serif", Typeface.NORMAL)};
            int atual = Math.min(Config.fonte(c), 3);
            for (int i = 0; i < tipos.length; i++) {
                final int n = i;
                TextView t = new TextView(c);
                t.setText("12");
                t.setTextSize(34);
                t.setTypeface(tipos[i]);
                t.setTextColor(0xFFFFFFFF);
                t.setGravity(Gravity.CENTER);
                if (i == atual) t.setBackground(moldura(0x33FFFFFF, 0x99FFFFFF, 12 * d, d));
                t.setOnClickListener(v -> {
                    salvar(c, "fonte", n);
                    for (int k = 0; k < fontes.getChildCount(); k++)
                        fontes.getChildAt(k).setBackground(
                                k == n ? moldura(0x33FFFFFF, 0x99FFFFFF, 12 * d, d) : null);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (62 * d), 1);
                lp.setMargins((int) (4 * d), 0, (int) (4 * d), 0);
                fontes.addView(t, lp);
            }
            l.addView(fontes);
            barra(l, "tamanho", 40, 95, Config.tamanho(c));
            divisor(l);

            // bolinhas de cor: a primeira é o "automático" (anel com gradiente)
            HorizontalScrollView rolagem = new HorizontalScrollView(c);
            rolagem.setHorizontalScrollBarEnabled(false);
            LinearLayout cores = new LinearLayout(c);
            int[] lista = {0xFFFFFFFF, 0xFF7FE3FF, 0xFFA9C8FF, 0xFFD6C6FF,
                    0xFFE48DFF, 0xFFFF9FC0, 0xFFFFB59A, 0xFFFFE08A};
            for (int i = -1; i < lista.length; i++) {
                final int cor = i < 0 ? 0xFFFFFFFF : lista[i];
                View v = new View(c);
                GradientDrawable g = new GradientDrawable();
                g.setShape(GradientDrawable.OVAL);
                if (i < 0) {
                    g.setColors(new int[]{0xFF6F8A93, 0xFF7C9A73});
                    g.setStroke((int) (2.5f * d), 0xFFFFFFFF);
                } else {
                    g.setColor(cor);
                }
                v.setBackground(g);
                LinearLayout.LayoutParams lp =
                        new LinearLayout.LayoutParams((int) (40 * d), (int) (40 * d));
                lp.setMargins((int) (5 * d), (int) (10 * d), (int) (5 * d), (int) (10 * d));
                v.setOnClickListener(x -> salvar(c, "cor", cor));
                cores.addView(v, lp);
            }
            rolagem.addView(cores);
            l.addView(rolagem);
            barra(l, "opacidade", 40, 255, Config.opacidade(c));

            // abas Vidro / Sólido
            LinearLayout tipo = new LinearLayout(c);
            tipo.setGravity(Gravity.CENTER);
            tipo.setPadding(0, (int) (10 * d), 0, 0);
            String[] nomes = {"Vidro", "Sólido"};
            final TextView[] abas = new TextView[2];
            for (int i = 0; i < 2; i++) {
                final int n = i;
                TextView bt = new TextView(c);
                bt.setText(nomes[i]);
                bt.setTextSize(15);
                bt.setGravity(Gravity.CENTER);
                bt.setTextColor(i == (Config.solido(c) ? 1 : 0) ? 0xFFFFFFFF : 0x99FFFFFF);
                if (i == (Config.solido(c) ? 1 : 0)) bt.setBackground(forma(0x2EFFFFFF, 100 * d));
                bt.setOnClickListener(v -> {
                    salvar(c, "solido", n);
                    for (int k = 0; k < 2; k++) {
                        abas[k].setTextColor(k == n ? 0xFFFFFFFF : 0x99FFFFFF);
                        abas[k].setBackground(k == n ? forma(0x2EFFFFFF, 100 * d) : null);
                    }
                });
                abas[i] = bt;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (40 * d), 1);
                lp.setMargins((int) (6 * d), 0, (int) (6 * d), 0);
                tipo.addView(bt, lp);
            }
            l.addView(tipo);

            // ajustes extras
            divisor(l);
            rotulo(l, "Posição vertical");
            barra(l, "altura", 0, 250, Config.altura(c));
            rotulo(l, "Blur da cápsula");
            barra(l, "blur", 0, 100, Config.blur(c));
            rotulo(l, "Transparência da cápsula");
            barra(l, "vidro", 0, 160, Config.vidro(c));
            botao(l, "Escolher papel de parede", v -> {
                try {
                    Intent in = new Intent(Intent.ACTION_SET_WALLPAPER);
                    in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    dlg.dismiss();
                    c.startActivity(Intent.createChooser(in, "Papel de parede")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Throwable t) {
                    XposedBridge.log("Capsula: papel de parede, " + t);
                }
            });
            botao(l, "Restaurar padrão", v -> {
                Config.de(c).edit().clear().apply();
                Hook.atualizar();
                dlg.dismiss();
            });

            ScrollView s = new ScrollView(c);
            s.addView(l);
            FrameLayout margem = new FrameLayout(c);
            margem.setPadding((int) (8 * d), 0, (int) (8 * d), (int) (12 * d));
            margem.addView(s);
            dlg.setContentView(margem);

            // cartão de vidro fosco: fundo claro translúcido, borda fina e blur atrás
            s.setBackground(moldura(0x4D3A3550, 0x40FFFFFF, 34 * d, d));
            s.setClipToOutline(true);
            dlg.getWindow().setBackgroundDrawable(forma(0x00000000, 0));
            dlg.getWindow().setType(2017); // TYPE_STATUS_BAR_SUB_PANEL
            dlg.getWindow().setGravity(Gravity.BOTTOM);
            dlg.getWindow().setDimAmount(0.1f);
            try {
                dlg.getWindow().addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                dlg.getWindow().getAttributes().setBlurBehindRadius((int) (40 * d));
            } catch (Throwable t) {
                XposedBridge.log("Capsula: sem blur no painel, " + t);
            }
            dlg.show();
            dlg.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    (int) (c.getResources().getDisplayMetrics().heightPixels * 0.5f));
            aberto = dlg;
        } catch (Throwable t) {
            XposedBridge.log("Capsula: painel falhou, " + t);
        }
    }

    private static GradientDrawable forma(int cor, float raio) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(cor);
        g.setCornerRadius(raio);
        return g;
    }

    private static GradientDrawable moldura(int cor, int borda, float raio, float d) {
        GradientDrawable g = forma(cor, raio);
        g.setStroke((int) Math.max(1, d), borda);
        return g;
    }

    private static void salvar(Context c, String chave, int valor) {
        Config.de(c).edit().putInt(chave, valor).apply();
        Hook.atualizar();
    }

    private static void divisor(LinearLayout l) {
        View v = new View(l.getContext());
        v.setBackgroundColor(0x26FFFFFF);
        float d = l.getResources().getDisplayMetrics().density;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) Math.max(1, d));
        lp.setMargins(0, (int) (6 * d), 0, (int) (4 * d));
        l.addView(v, lp);
    }

    private static void rotulo(LinearLayout l, String t) {
        TextView v = new TextView(l.getContext());
        v.setText(t);
        v.setTextSize(13);
        v.setTextColor(0xB3FFFFFF);
        v.setPadding(0, (int) (8 * l.getResources().getDisplayMetrics().density), 0, 0);
        l.addView(v);
    }

    private static void botao(LinearLayout l, String t, View.OnClickListener ao) {
        Button b = new Button(l.getContext());
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(0xFFFFFFFF);
        b.setBackground(forma(0x26FFFFFF, 100 * l.getResources().getDisplayMetrics().density));
        b.setOnClickListener(ao);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (10 * l.getResources().getDisplayMetrics().density);
        l.addView(b, lp);
    }

    private static void barra(LinearLayout l, String chave, int min, int max, int atual) {
        SeekBar s = new SeekBar(l.getContext());
        s.setMax(max - min);
        s.setProgress(atual - min);
        s.setProgressTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        s.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x40FFFFFF));
        s.setThumbTintList(android.content.res.ColorStateList.valueOf(0xFFFFFFFF));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean usuario) {
                if (usuario) salvar(b.getContext(), chave, v + min);
            }
            public void onStartTrackingTouch(SeekBar b) { }
            public void onStopTrackingTouch(SeekBar b) { }
        });
        l.addView(s);
    }
}
