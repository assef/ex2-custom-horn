package com.ex2.customhorn;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Diálogos no estilo do app (card escuro arredondado, bom contraste) — nada de AlertDialog cinza. */
public class Dialogs {
    public interface OnPick { void pick(int i); }

    static int dp(UI ui, float v){ return ui.dp(v); }

    static GradientDrawable cardBg(Theme t, UI ui){
        GradientDrawable g=new GradientDrawable(); g.setColor(t.card); g.setCornerRadius(ui.dp(22)); return g;
    }
    static TextView title(Activity a, Theme t, UI ui, String s){
        TextView tv=new TextView(a); tv.setText(s); tv.setTextColor(t.label); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP,21);
        tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD); tv.setPadding(ui.dp(4),0,0,ui.dp(10)); return tv;
    }
    static View sep(Activity a, Theme t, UI ui){
        View v=new View(a); v.setBackgroundColor(t.separator);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,Math.max(1,ui.dp(0.5f))); v.setLayoutParams(lp); return v;
    }
    static Dialog make(Activity a, View card, int widthPx){
        Dialog d=new Dialog(a); d.requestWindowFeature(Window.FEATURE_NO_TITLE); d.setContentView(card);
        Window w=d.getWindow();
        if(w!=null){ w.setBackgroundDrawable(new ColorDrawable(0)); w.setLayout(widthPx, LinearLayout.LayoutParams.WRAP_CONTENT); }
        return d;
    }
    static int width(Activity a, UI ui, int dpW){ int sw=a.getResources().getDisplayMetrics().widthPixels; return Math.min(ui.dp(dpW), (int)(sw*0.62f)); }

    /** Lista de opções (título + itens), cada item com uma cor opcional. */
    public static void list(final Activity a, Theme t, UI ui, String ttl, String[] items, int[] colors, final OnPick cb){
        LinearLayout card=new LinearLayout(a); card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg(t,ui)); card.setPadding(ui.dp(20),ui.dp(18),ui.dp(20),ui.dp(10));
        if(ttl!=null) card.addView(title(a,t,ui,ttl));
        ScrollView sv=new ScrollView(a); LinearLayout col=new LinearLayout(a); col.setOrientation(LinearLayout.VERTICAL); sv.addView(col);
        final Dialog d=make(a, card, width(a,ui,460));
        for(int i=0;i<items.length;i++){
            final int idx=i;
            if(i>0) col.addView(sep(a,t,ui));
            TextView it=new TextView(a); it.setText(items[i]);
            it.setTextColor(colors!=null && colors[i]!=0 ? colors[i] : t.label);
            it.setTextSize(TypedValue.COMPLEX_UNIT_SP,18); it.setPadding(ui.dp(6),ui.dp(15),ui.dp(6),ui.dp(15));
            it.setOnClickListener(v->{ try{ cb.pick(idx); }finally{ d.dismiss(); } });
            col.addView(it);
        }
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,-2);
        slp.topMargin=ui.dp(2); sv.setLayoutParams(slp); card.addView(sv);
        d.show();
    }

    /** Conteúdo custom (grids etc.) com título e botão "Pronto". */
    public static void custom(final Activity a, Theme t, UI ui, String ttl, View content, final Runnable onDone){
        LinearLayout card=new LinearLayout(a); card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg(t,ui)); card.setPadding(ui.dp(20),ui.dp(18),ui.dp(20),ui.dp(10));
        card.addView(title(a,t,ui,ttl));
        ScrollView sv=new ScrollView(a); sv.addView(content); card.addView(sv, new LinearLayout.LayoutParams(-1,-2));
        final Dialog d=make(a, card, width(a,ui,560));
        TextView done=new TextView(a); done.setText("Pronto"); done.setTextColor(t.blue); done.setTextSize(TypedValue.COMPLEX_UNIT_SP,17);
        done.setTypeface(done.getTypeface(), android.graphics.Typeface.BOLD); done.setPadding(ui.dp(16),ui.dp(14),ui.dp(8),ui.dp(8));
        done.setOnClickListener(v->{ d.dismiss(); if(onDone!=null) onDone.run(); });
        LinearLayout dr=new LinearLayout(a); dr.setGravity(Gravity.END); dr.addView(done); card.addView(dr);
        d.show();
    }
}
