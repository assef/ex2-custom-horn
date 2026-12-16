package com.ex2.customhorn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

/** Configurações: bolha flutuante (toggle + atribuição dos 3 botões) e importar da USB. */
public class ConfigActivity extends Activity {
    Theme t; UI ui;
    LinearLayout root;

    @Override protected void attachBaseContext(Context base){
        Configuration cfg=new Configuration(base.getResources().getConfiguration());
        cfg.densityDpi=Store.UI_DPI;
        super.attachBaseContext(base.createConfigurationContext(cfg));
    }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        t=Theme.of(this); ui=new UI(this,t);
        ScrollView sc=new ScrollView(this); sc.setBackgroundColor(t.bg); sc.setFillViewport(true);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        int g=ui.dp(20); root.setPadding(g,ui.dp(18),g,ui.dp(24));
        sc.addView(root, new android.widget.FrameLayout.LayoutParams(-1,-2)); setContentView(sc);
        buildUi();
    }
    @Override protected void onResume(){ super.onResume(); buildUi(); }

    void goHome(){
        Intent i=new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i); finish();
    }
    @Override public void onBackPressed(){ goHome(); }

    void buildUi(){
        root.removeAllViews();
        TextView back=new TextView(this); back.setText("‹  Principal"); back.setTextColor(t.blue); back.setTextSize(TypedValue.COMPLEX_UNIT_SP,17);
        back.setPadding(0,0,ui.dp(8),ui.dp(6)); back.setOnClickListener(v-> goHome());
        root.addView(back);
        root.addView(ui.largeTitle("Configurações"));

        root.addView(ui.sectionHeader("Bolha flutuante"));
        LinearLayout bc=ui.card();
        IosToggle sw=new IosToggle(this, t.green, t.separator); sw.setChecked(Store.floatersOn(this),false);
        sw.setOnToggle(this::toggleFloaters);
        bc.addView(ui.row("Mostrar bolha na tela", sw));
        bc.addView(ui.separator()); bc.addView(bubbleColorRow());
        for(int i=0;i<3;i++){ bc.addView(ui.separator()); bc.addView(btnRow(i)); }
        root.addView(bc);
        root.addView(ui.footnote("A bolha fica por cima de qualquer app. Toque nela pra abrir os botões escolhidos; arraste pra mover."));

        // ----- volume -----
        root.addView(ui.sectionHeader("Volume no alto-falante externo"));
        LinearLayout vc=ui.card();
        final TextView vval=new TextView(this); vval.setText(Store.hornVol(this)+"%"); vval.setTextColor(t.secondary); vval.setTextSize(TypedValue.COMPLEX_UNIT_SP,16);
        LinearLayout vr=new LinearLayout(this); vr.setOrientation(LinearLayout.HORIZONTAL); vr.setGravity(Gravity.CENTER_VERTICAL); vr.setPadding(ui.dp(20),ui.dp(12),ui.dp(20),ui.dp(2));
        TextView vl=new TextView(this); vl.setText("Volume"); vl.setTextColor(t.label); vl.setTextSize(TypedValue.COMPLEX_UNIT_SP,16); vl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        vr.addView(vl); vr.addView(vval); vc.addView(vr);
        android.widget.SeekBar sb=new android.widget.SeekBar(this); sb.setMax(100); sb.setProgress(Store.hornVol(this));
        // thumb grande + trilha grossa, fácil de arrastar na central
        GradientDrawable thumb=new GradientDrawable(); thumb.setShape(GradientDrawable.OVAL); thumb.setColor(t.green); thumb.setSize(ui.dp(30),ui.dp(30));
        sb.setThumb(thumb); sb.setThumbOffset(ui.dp(2));
        GradientDrawable track=new GradientDrawable(); track.setColor(t.separator); track.setCornerRadius(ui.dp(5));
        GradientDrawable prog=new GradientDrawable(); prog.setColor(t.green); prog.setCornerRadius(ui.dp(5));
        android.graphics.drawable.ClipDrawable clip=new android.graphics.drawable.ClipDrawable(prog, Gravity.START, android.graphics.drawable.ClipDrawable.HORIZONTAL);
        android.graphics.drawable.LayerDrawable layer=new android.graphics.drawable.LayerDrawable(new android.graphics.drawable.Drawable[]{track, clip});
        layer.setId(0, android.R.id.background); layer.setId(1, android.R.id.progress);
        sb.setProgressDrawable(layer); sb.setMinimumHeight(ui.dp(10));
        sb.setPadding(ui.dp(16),ui.dp(18),ui.dp(16),ui.dp(18));
        sb.setLayoutParams(new LinearLayout.LayoutParams(-1, ui.dp(56)));
        sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(android.widget.SeekBar s,int p,boolean u){ vval.setText(p+"%"); }
            public void onStartTrackingTouch(android.widget.SeekBar s){}
            public void onStopTrackingTouch(android.widget.SeekBar s){ Store.setHornVol(ConfigActivity.this, s.getProgress()); }
        });
        LinearLayout sbrow=new LinearLayout(this); sbrow.setPadding(ui.dp(14),0,ui.dp(14),ui.dp(10)); sbrow.addView(sb);
        vc.addView(sbrow);
        root.addView(vc);
        root.addView(ui.footnote("Sobe o volume do AVAS só durante o som e restaura depois (não mexe no alerta de pedestre)."));

        // ----- prévia -----
        root.addView(ui.sectionHeader("Prévia"));
        LinearLayout pc=ui.card();
        IosToggle psw=new IosToggle(this, t.green, t.separator); psw.setChecked(Store.previewExternal(this),false);
        psw.setOnToggle(on-> Store.setPreviewExternal(this,on));
        pc.addView(ui.row("Prévia no alto-falante externo", psw));
        root.addView(pc);
        root.addView(ui.footnote("Ligado: a prévia toca no alto-falante externo (AVAS), como a buzina. Desligado: toca no som interno do carro, como você ouve música. Os botões da buzina tocam sempre no externo."));

        root.addView(ui.sectionHeader("Importar da USB"));
        LinearLayout ic=ui.card();
        ic.addView(ui.controlRow(pillBtn("Importar áudios agora", v-> doImport())));
        root.addView(ic);
        root.addView(ui.footnote("Procura em: raiz do pendrive, pasta CustomHorn e Download. Formatos: mp3, wav, ogg, m4a. O AVAS é item de segurança — o app só adiciona sons, não desliga o alerta."));
    }

    LinearLayout btnRow(final int idx){
        LinearLayout r=new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(ui.dp(20),ui.dp(12),ui.dp(16),ui.dp(12)); r.setMinimumHeight(ui.dp(58));
        TextView dot=circleView(Store.btnColor(this,idx), Store.btnEmoji(this,idx), ui.dp(38));
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(ui.dp(38),ui.dp(38)); dlp.rightMargin=ui.dp(14); dot.setLayoutParams(dlp);
        dot.setOnClickListener(v-> customize(idx));
        Store.Snd cur=Store.byId(this, Store.btnSound(this,idx));
        TextView tv=new TextView(this); tv.setText("Botão "+(idx+1)+":  "+(cur!=null?cur.label:"—"));
        tv.setTextColor(t.label); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP,16);
        tv.setSingleLine(true); tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        r.addView(dot); r.addView(tv); r.addView(pillBtn("Ícone/cor", v-> customize(idx))); r.addView(pillBtn("Som", v-> pick(idx)));
        return r;
    }

    TextView circleView(int color, String emoji, int size){
        TextView c=new TextView(this); c.setText(emoji); c.setGravity(Gravity.CENTER); c.setTextColor(0xFFFFFFFF);
        c.setTextSize(TypedValue.COMPLEX_UNIT_PX, size*0.5f);
        GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(color); g.setStroke(ui.dp(1), 0x33FFFFFF);
        c.setBackground(g); return c;
    }

    LinearLayout bubbleColorRow(){
        LinearLayout r=new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(ui.dp(20),ui.dp(12),ui.dp(16),ui.dp(12)); r.setMinimumHeight(ui.dp(58));
        final TextView dot=circleView(Store.bubbleColor(this), "📣", ui.dp(38));
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(ui.dp(38),ui.dp(38)); dlp.rightMargin=ui.dp(14); dot.setLayoutParams(dlp);
        dot.setOnClickListener(v-> pickBubbleColor(dot));
        TextView tv=new TextView(this); tv.setText("Cor da bolha"); tv.setTextColor(t.label); tv.setTextSize(TypedValue.COMPLEX_UNIT_SP,16);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        r.addView(dot); r.addView(tv); r.addView(pillBtn("Trocar", v-> pickBubbleColor(dot)));
        return r;
    }
    void pickBubbleColor(final TextView rowDot){
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(ui.dp(20),ui.dp(10),ui.dp(20),ui.dp(8));
        final TextView prev=circleView(Store.bubbleColor(this), "📣", ui.dp(60));
        LinearLayout pl=new LinearLayout(this); pl.setGravity(Gravity.CENTER); pl.setPadding(0,0,0,ui.dp(12));
        pl.addView(prev, new LinearLayout.LayoutParams(ui.dp(60),ui.dp(60))); box.addView(pl);
        box.addView(hdr("Cor da bolha"));
        box.addView(grid(COLORS16.length, 8, i->{ final int col=COLORS16[i];
            TextView sw=new TextView(this); GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(col); g.setStroke(ui.dp(1),0x33FFFFFF); sw.setBackground(g);
            sw.setOnClickListener(v->{ Store.setBubbleColor(this,col);
                ((GradientDrawable)prev.getBackground()).setColor(col);
                ((GradientDrawable)rowDot.getBackground()).setColor(col); rowDot.invalidate(); });
            return sz(sw, ui.dp(40)); }));
        Dialogs.custom(this, t, ui, "Cor da bolha", box, ()->{ if(Store.floatersOn(this)) startFloaters(); });
    }

    static final int[] COLORS16={0xFFE53935,0xFFD81B60,0xFF8E24AA,0xFF5E35B1,0xFF3949AB,0xFF1E88E5,0xFF039BE5,0xFF00ACC1,
        0xFF00897B,0xFF43A047,0xFF7CB342,0xFFFDD835,0xFFFFB300,0xFFFB8C00,0xFFF4511E,0xFF546E7A};
    static final String[] EMOJIS={"📣","🔊","📯","🚗","🚨","🎺","🔔","⚡","🔥","😂","🤡","🎉","💀","👻","🎃","🎄","🐸","🤬","🥳","🎶","🚀","💥","😎","👋"};

    void customize(final int idx){
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(ui.dp(20),ui.dp(10),ui.dp(20),ui.dp(8));
        final TextView prev=circleView(Store.btnColor(this,idx), Store.btnEmoji(this,idx), ui.dp(60));
        LinearLayout pl=new LinearLayout(this); pl.setGravity(Gravity.CENTER); pl.setPadding(0,0,0,ui.dp(12));
        pl.addView(prev, new LinearLayout.LayoutParams(ui.dp(60),ui.dp(60))); box.addView(pl);

        box.addView(hdr("Cor"));
        box.addView(grid(COLORS16.length, 8, i->{ final int col=COLORS16[i];
            TextView sw=new TextView(this); GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(col); g.setStroke(ui.dp(1),0x33FFFFFF); sw.setBackground(g);
            sw.setOnClickListener(v->{ Store.setBtnColor(this,idx,col); ((GradientDrawable)prev.getBackground()).setColor(col); prev.invalidate(); });
            return sz(sw, ui.dp(40)); }));

        box.addView(hdr("Ícone"));
        box.addView(grid(EMOJIS.length, 8, i->{ final String em=EMOJIS[i];
            TextView e=new TextView(this); e.setText(em); e.setGravity(Gravity.CENTER); e.setTextSize(TypedValue.COMPLEX_UNIT_SP,22);
            e.setOnClickListener(v->{ Store.setBtnEmoji(this,idx,em); prev.setText(em); });
            return sz(e, ui.dp(44)); }));

        Dialogs.custom(this, t, ui, "Botão "+(idx+1), box, ()->{ if(Store.floatersOn(this)) startFloaters(); buildUi(); });
    }

    interface Make { View make(int i); }
    LinearLayout grid(int n, int perRow, Make mk){
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row=null;
        for(int i=0;i<n;i++){ if(i%perRow==0){ row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); col.addView(row); }
            View v=mk.make(i); LinearLayout.LayoutParams lp=(LinearLayout.LayoutParams)v.getLayoutParams(); if(lp==null) lp=new LinearLayout.LayoutParams(-2,-2);
            lp.setMargins(ui.dp(5),ui.dp(5),ui.dp(5),ui.dp(5)); v.setLayoutParams(lp); row.addView(v); }
        return col;
    }
    View sz(View v,int s){ v.setLayoutParams(new LinearLayout.LayoutParams(s,s)); return v; }
    TextView hdr(String s){ TextView h=new TextView(this); h.setText(s.toUpperCase()); h.setTextColor(t.secondary); h.setTextSize(TypedValue.COMPLEX_UNIT_SP,13);
        h.setPadding(ui.dp(4),ui.dp(10),0,ui.dp(4)); return h; }

    TextView pillBtn(String txt, View.OnClickListener cl){
        TextView b=new TextView(this); b.setText(txt); b.setTextColor(t.blue); b.setTextSize(TypedValue.COMPLEX_UNIT_SP,16); b.setGravity(Gravity.CENTER);
        b.setPadding(ui.dp(12),ui.dp(6),ui.dp(4),ui.dp(6)); b.setOnClickListener(cl); return b;
    }

    void pick(final int btn){
        final List<Store.Snd> all=Store.all(this);
        String[] labels=new String[all.size()+1]; labels[0]="(nenhum)";
        for(int i=0;i<all.size();i++) labels[i+1]=all.get(i).label;
        Dialogs.list(this, t, ui, "Som do Botão "+(btn+1), labels, null, idx->{
            Store.setBtnSound(this,btn, idx==0?"":all.get(idx-1).id);
            if(Store.floatersOn(this)) startFloaters(); buildUi(); });
    }

    void toggleFloaters(boolean on){
        Store.setFloatersOn(this,on);
        if(on){
            if(!Settings.canDrawOverlays(this)){
                try{ startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()))); }catch(Throwable e){}
                Toast.makeText(this,"Permita sobrepor a outros apps e ligue de novo",Toast.LENGTH_LONG).show();
                Store.setFloatersOn(this,false); buildUi(); return;
            }
            startFloaters();
        } else stopService(new Intent(this, BubbleService.class));
    }
    void startFloaters(){ try{ startForegroundService(new Intent(this, BubbleService.class)); }catch(Throwable e){} }
    void doImport(){ new Thread(()->{ final int n=Store.importExternal(this);
        runOnUiThread(()->{ Toast.makeText(this,n+" áudio(s) importado(s)",Toast.LENGTH_LONG).show(); buildUi(); }); }).start(); }
}
