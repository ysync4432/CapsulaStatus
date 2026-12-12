package com.y.capsula;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Relógio e data da tela de bloqueio no estilo vidro: dígitos altos e condensados. */
public class Relogio extends View {
    private final Paint texto = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint miolo = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borda = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sombra = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint medidor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Runnable relogio = new Runnable() {
        public void run() {
            invalidate();
            postDelayed(this, 1000);
        }
    };

    public Relogio(Context c) {
        super(c);
        texto.setColor(0xFFFFFFFF);
        texto.setTextAlign(Paint.Align.CENTER);
        texto.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        borda.setStyle(Paint.Style.STROKE);
        borda.setStrokeJoin(Paint.Join.ROUND);
        sombra.setStyle(Paint.Style.STROKE);
        sombra.setStrokeJoin(Paint.Join.ROUND);
        medidor.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        medidor.setTextSize(100);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        relogio.run();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(relogio);
        super.onDetachedFromWindow();
    }

    private static String data(Date agora) {
        Locale l = Locale.getDefault();
        if ("pt".equals(l.getLanguage())) {
            String dia = new SimpleDateFormat("EEE", l).format(agora).replace(".", "");
            String mes = new SimpleDateFormat("MMM", l).format(agora).replace(".", "");
            dia = Character.toUpperCase(dia.charAt(0)) + dia.substring(1);
            return dia + ". " + new SimpleDateFormat("d", l).format(agora) + " de " + mes + ".";
        }
        return new SimpleDateFormat("EEEE, MMMM d", l).format(agora);
    }

    @Override protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        Context cx = getContext();
        Date agora = new Date();

        texto.setTextSize(21 * d);
        texto.setColor(0xF2FFFFFF);
        c.drawText(data(agora), getWidth() / 2f, 24 * d, texto);

        String h = new SimpleDateFormat(
                DateFormat.is24HourFormat(cx) ? "HHmm" : "hhmm", Locale.US).format(agora);
        setTranslationY(Config.altura(cx) * d);
        int cor = Config.cor(cx), fonte = Config.fonte(cx);
        int alfa = Config.opacidade(cx);
        boolean solido = Config.solido(cx);
        float escala = getWidth() * Config.tamanho(cx) / 100f / 300f;
        c.save();
        c.translate((getWidth() - 300 * escala) / 2f, 40 * d);
        c.scale(escala, escala);
        c.saveLayer(-10, -10, 310, 300, null);

        if (fonte > 0) {
            Typeface[] tipos = {null,
                Typeface.create("sans-serif-thin", Typeface.NORMAL),
                Typeface.create("sans-serif-medium", Typeface.NORMAL),
                Typeface.create("serif", Typeface.NORMAL)};
            Paint n = new Paint(Paint.ANTI_ALIAS_FLAG);
            n.setTypeface(tipos[Math.min(fonte, 3)]);
            n.setColor(cor);
            n.setAlpha(alfa);
            n.setTextAlign(Paint.Align.CENTER);
            String s = h.substring(0, 2) + ":" + h.substring(2);
            n.setTextSize(120);
            n.setTextSize(120 * 300f / n.measureText(s));
            c.drawText(s, 150, 130, n);
            c.restore();
            c.restore();
            return;
        }

        // dois pares de dígitos, cada um esticado até a altura total (estilo condensado alto)
        Path esq = par(h.substring(0, 2), 0, 125, 285);
        Path dir = par(h.substring(2), 175, 125, 285);

        int rgb = cor & 0xFFFFFF;
        int a = solido ? 255 : alfa;
        int forte = (Math.min(255, a + 60) << 24) | rgb;
        int fraco = (Math.max(0, a - 60) << 24) | rgb;
        int meio = (a << 24) | rgb;
        miolo.setStyle(Paint.Style.FILL);
        miolo.setShader(solido ? null : new LinearGradient(0, 0, 0, 285,
                new int[]{forte, fraco, meio, forte},
                new float[]{0f, 0.4f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        miolo.setColor(meio);

        if (!solido) {
            // sombra suave embaixo do vidro, dá profundidade
            sombra.setColor(0x33000000);
            sombra.setStrokeWidth(5);
            c.save();
            c.translate(0, 3);
            c.drawPath(esq, sombra);
            c.drawPath(dir, sombra);
            c.drawCircle(150, 95, 11, sombra);
            c.drawCircle(150, 195, 11, sombra);
            c.restore();
        }
        c.drawPath(esq, miolo);
        c.drawPath(dir, miolo);
        c.drawCircle(150, 95, 11, miolo);
        c.drawCircle(150, 195, 11, miolo);

        if (!solido) {
            // borda de vidro: fio claro, mais forte no canto superior esquerdo
            borda.setStrokeWidth(2.2f);
            borda.setShader(new LinearGradient(0, 0, 300, 285,
                    new int[]{0xE6FFFFFF, 0x40FFFFFF, 0x99FFFFFF},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            c.drawPath(esq, borda);
            c.drawPath(dir, borda);
            c.drawCircle(150, 95, 11, borda);
            c.drawCircle(150, 195, 11, borda);
        }
        c.restore();
        c.restore();
    }

    /** Texto convertido em caminho, esticado para caber na caixa x..x+w, 0..alt. */
    private Path par(String s, float x, float w, float alt) {
        Path p = new Path();
        medidor.getTextPath(s, 0, s.length(), 0, 0, p);
        RectF r = new RectF();
        p.computeBounds(r, true);
        Matrix m = new Matrix();
        m.postTranslate(-r.left, -r.top);
        m.postScale(w / r.width(), alt / r.height());
        m.postTranslate(x, 0);
        p.transform(m);
        return p;
    }
}
