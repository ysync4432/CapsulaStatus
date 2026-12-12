package com.y.capsula;

import android.content.Context;
import android.content.SharedPreferences;

/** Ajustes salvos dentro da SystemUI. */
final class Config {
    static SharedPreferences de(Context c) {
        return c.createDeviceProtectedStorageContext()
                .getSharedPreferences("capsula", Context.MODE_PRIVATE);
    }
    static int cor(Context c)       { return de(c).getInt("cor", 0xFFFFFFFF); }
    static int tamanho(Context c)   { return de(c).getInt("tamanho", 78); }   // % da largura
    static int altura(Context c)    { return de(c).getInt("altura", 60); }    // posição, em dp
    static int opacidade(Context c) { return de(c).getInt("opacidade", 165); }
    static boolean solido(Context c){ return de(c).getInt("solido", 0) == 1; }
    static int fonte(Context c)     { return de(c).getInt("fonte", 0); }
    static int blur(Context c)      { return de(c).getInt("blur", 40); }
    static int vidro(Context c)     { return de(c).getInt("vidro", 50); }     // alfa da cápsula
}
