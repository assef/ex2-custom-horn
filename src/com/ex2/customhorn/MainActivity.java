package com.ex2.customhorn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Soundboard estilo My Instants: busca sons no myinstants.com. Toque = prévia no alto-falante
 *  externo (AVAS); segure = salvar. Seus sons ficam salvos pra uso offline e pros 3 botões. */
public class MainActivity extends Activity {
    Theme t; UI ui;
    LinearLayout content; TextView statusLine, clearBtn; EditText search;
    String query=""; List<MyInstants.Result> results=new ArrayList<>();
    static final int[] PAL={0xFFE53935,0xFFF4511E,0xFFFB8C00,0xFF43A047,0xFF00897B,0xFF00ACC1,0xFF1E88E5,0xFF3949AB,0xFF8E24AA,0xFFD81B60};

    @Override protected void attachBaseContext(Context base){
        Configuration cfg=new Configuration(base.getResources().getConfiguration());
        cfg.densityDpi=Store.UI_DPI;
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        t=Theme.of(this); ui=new UI(this,t);
        AvasPlayer.I.init(this);
        Store.ensureBundled(this);

        LinearLayout rootV=new LinearLayout(this); rootV.setOrientation(LinearLayout.VERTICAL); rootV.setBackgroundColor(t.bg);
        int g=ui.dp(16);

        // top bar (com respiro p/ a barra de status)
        LinearLayout bar=new LinearLayout(this); bar.setOrientation(LinearLayout.HORIZONTAL); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setPadding(g,ui.dp(18),g,ui.dp(6));
        TextView title=new TextView(this); title.setText("EX2 Custom Horn"); title.setTextColor(t.label);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP,22); title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f)); bar.addView(title);
        bar.addView(pill("■ Parar", v-> AvasPlayer.I.stop())); bar.addView(space(ui.dp(8)));
        bar.addView(pill("⚙", v-> startActivity(new Intent(this, ConfigActivity.class))));
        rootV.addView(bar);

        // search row
        LinearLayout sr=new LinearLayout(this); sr.setOrientation(LinearLayout.HORIZONTAL); sr.setGravity(Gravity.CENTER_VERTICAL); sr.setPadding(g,ui.dp(4),g,ui.dp(8));
        search=new EditText(this); search.setHint("Buscar som no My Instants…"); search.setSingleLine(true);
        search.setTextColor(t.label); search.setHintTextColor(t.secondary); search.setTextSize(TypedValue.COMPLEX_UNIT_SP,17);
        search.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setBackground(bg(t.card,12)); search.setPadding(ui.dp(14),ui.dp(10),ui.dp(14),ui.dp(10));
        search.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        search.setOnEditorActionListener((v,a,e)->{ doSearch(); return true; });
        clearBtn=pill("✕ Limpar", v-> clearSearch()); clearBtn.setVisibility(View.GONE);
        sr.addView(search); sr.addView(space(ui.dp(8))); sr.addView(clearBtn); sr.addView(space(ui.dp(8))); sr.addView(pill("Buscar", v-> doSearch()));
        rootV.addView(sr);

        statusLine=new TextView(this); statusLine.setTextColor(t.secondary); statusLine.setTextSize(TypedValue.COMPLEX_UNIT_SP,13);
        statusLine.setPadding(g+ui.dp(4),0,g,ui.dp(6)); rootV.addView(statusLine);

        ScrollView sc=new ScrollView(this); sc.setFillViewport(true);
        content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(g,0,g,ui.dp(20));
        sc.addView(content, new FrameLayout.LayoutParams(-1,-2));   // largura cheia -> tiles não transbordam
        rootV.addView(sc, new LinearLayout.LayoutParams(-1,-1));
        setContentView(rootV);
        showSaved();
    }
    @Override protected void onResume(){ super.onResume(); if(query.isEmpty()) showSaved(); }

    int cols(){ int w=Math.round(getResources().getDisplayMetrics().widthPixels/getResources().getDisplayMetrics().density); return Math.max(3, Math.min(7, w/210)); }

    void showSaved(){
        query=""; results.clear(); clearBtn.setVisibility(View.GONE);
        content.removeAllViews();
        List<Store.Snd> all=Store.all(this);
        statusLine.setText(all.isEmpty()?"Busque um som acima pra começar.":"Meus sons ("+all.size()+")  ·  toque pra tocar, segure pra opções");
        List<View> tiles=new ArrayList<>();
        for(int i=0;i<all.size();i++){ final Store.Snd s=all.get(i);
            tiles.add(tile(s.label, PAL[i%PAL.length], () -> AvasPlayer.I.playId(s.id), () -> manageSaved(s))); }
        layoutGrid(tiles);
    }

    void clearSearch(){ search.setText(""); hideKeyboard(); showSaved(); }
    void hideKeyboard(){ try{ InputMethodManager im=(InputMethodManager)getSystemService(INPUT_METHOD_SERVICE); im.hideSoftInputFromWindow(search.getWindowToken(),0); }catch(Throwable e){} }

    void doSearch(){
        final String q=search.getText().toString().trim();
        if(q.isEmpty()){ showSaved(); return; }
        query=q; clearBtn.setVisibility(View.VISIBLE); hideKeyboard();
        content.removeAllViews(); statusLine.setText("Buscando \""+q+"\"…");
        new Thread(()->{ final List<MyInstants.Result> r=MyInstants.search(q);
            runOnUiThread(()->{ if(!query.equals(q)) return; results=r; showResults(); }); }).start();
    }

    void showResults(){
        content.removeAllViews();
        statusLine.setText(results.isEmpty()?"Nada encontrado (ou sem internet)."
                :"Toque = prévia · segure = salvar  ·  "+results.size()+" resultados");
        List<View> tiles=new ArrayList<>();
        for(final MyInstants.Result r: results){
            tiles.add(tile(r.name, parseColor(r.color,0xFF1E88E5), () -> AvasPlayer.I.previewUrl(r.mp3), () -> saveResult(r)));
        }
        layoutGrid(tiles);
    }

    void saveResult(final MyInstants.Result r){
        Toast.makeText(this,"Salvando "+r.name+"…",Toast.LENGTH_SHORT).show();
        new Thread(()->{
            File dest=new File(Store.soundsDir(this), r.fileName());
            boolean ok = dest.exists() || MyInstants.download(r, dest);
            if(ok) Store.setLabel(this, r.fileName(), r.name);
            runOnUiThread(()-> Toast.makeText(this, ok?("Salvo em Meus sons: "+r.name):"Falha ao salvar", Toast.LENGTH_SHORT).show());
        }).start();
    }

    void manageSaved(final Store.Snd s){
        Dialogs.list(this, t, ui, s.label,
            new String[]{"▶  Tocar","Atribuir ao Botão 1","Atribuir ao Botão 2","Atribuir ao Botão 3","Excluir"},
            new int[]{t.label, t.label, t.label, t.label, t.red},
            w->{
                if(w==0) AvasPlayer.I.playId(s.id);
                else if(w<4){ Store.setBtnSound(this,w-1,s.id); if(Store.floatersOn(this)) try{ startForegroundService(new Intent(this,BubbleService.class)); }catch(Throwable e){}
                    Toast.makeText(this,"Atribuído ao Botão "+w,Toast.LENGTH_SHORT).show(); }
                else { try{ new File(s.path()).delete(); }catch(Throwable e){} showSaved(); }
            });
    }

    // ---- grade / tiles ----
    void layoutGrid(List<View> tiles){
        int c=cols(); LinearLayout rowL=null;
        for(int i=0;i<tiles.size();i++){
            if(i%c==0){ rowL=new LinearLayout(this); rowL.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(-1,ui.dp(74)); rlp.topMargin=ui.dp(8); rowL.setLayoutParams(rlp); content.addView(rowL); }
            rowL.addView(tiles.get(i));
        }
        if(rowL!=null){ int rem=tiles.size()%c; if(rem!=0) for(int k=rem;k<c;k++){ View e=new View(this);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f); lp.setMargins(ui.dp(4),0,ui.dp(4),0); e.setLayoutParams(lp); rowL.addView(e); } }
    }

    View tile(String label, int color, final Runnable onTap, final Runnable onLong){
        TextView tv=new TextView(this); tv.setText(label); tv.setGravity(Gravity.CENTER);
        tv.setTextColor(Color.WHITE); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP,13); tv.setTypeface(tv.getTypeface(), android.graphics.Typeface.BOLD);
        tv.setPadding(ui.dp(6),ui.dp(4),ui.dp(6),ui.dp(4)); tv.setMaxLines(2); tv.setEllipsize(TextUtils.TruncateAt.END);
        GradientDrawable bg=new GradientDrawable(); bg.setColor(color); bg.setCornerRadius(ui.dp(14)); tv.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1f); lp.setMargins(ui.dp(4),0,ui.dp(4),0); tv.setLayoutParams(lp); // altura = linha (fixa) -> tiles uniformes
        tv.setOnClickListener(v->{ onTap.run(); v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(70).withEndAction(()->v.animate().scaleX(1f).scaleY(1f).setDuration(70).start()).start(); });
        tv.setOnLongClickListener(v->{ onLong.run(); return true; });
        return tv;
    }

    // ---- helpers ----
    static int parseColor(String hex, int def){ try{ return Color.parseColor(hex); }catch(Throwable e){ return def; } }
    TextView pill(String txt, View.OnClickListener cl){ TextView b=new TextView(this); b.setText(txt); b.setTextColor(t.label); b.setTextSize(TypedValue.COMPLEX_UNIT_SP,15); b.setGravity(Gravity.CENTER);
        b.setPadding(ui.dp(14),ui.dp(8),ui.dp(14),ui.dp(8)); b.setBackground(bg(0x22FFFFFF,18)); b.setOnClickListener(cl); return b; }
    View space(int w){ View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(w,1)); return v; }
    GradientDrawable bg(int color,float r){ GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(ui.dp(r)); return g; }
}
