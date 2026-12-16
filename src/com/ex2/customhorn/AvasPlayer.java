package com.ex2.customhorn;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.util.Log;

/** Toca áudio no alto-falante EXTERNO (AVAS), via AudioAttributes usage=31 (USAGE_AVAS no
 *  framework ECARX), roteado pro bus6_avas_out. Controle de volume: sobe o stream do AVAS só
 *  durante a reprodução e restaura depois, pra não mexer no alerta de pedestre. */
public class AvasPlayer {
    static final String TAG="CustomHorn";
    public static final int USAGE_AVAS = 31;

    public static final AvasPlayer I = new AvasPlayer();

    private MediaPlayer mp;
    private Context app;
    private AudioManager am;
    private int streamAvas = -1;     // stream do AVAS (reflection), -1 se não achar
    private int savedVol = -1;       // volume original pra restaurar

    public void init(Context c){
        if(app!=null) return;
        app=c.getApplicationContext();
        am=(AudioManager)app.getSystemService(Context.AUDIO_SERVICE);
        streamAvas=findAvasStream();
        Log.i(TAG,"STREAM_AVAS="+streamAvas);
    }
    int findAvasStream(){
        for(String cls: new String[]{"android.media.AudioManager","android.media.AudioSystem"}){
            try{ return Class.forName(cls).getField("STREAM_AVAS").getInt(null); }catch(Throwable e){}
        }
        return -1;
    }

    static AudioAttributes avasAttrs(){ return new AudioAttributes.Builder().setUsage(USAGE_AVAS).build(); }
    static AudioAttributes mediaAttrs(){ return new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(); }

    // Buzina: sempre no alto-falante EXTERNO (AVAS).
    public void playId(String id){
        if(id==null || id.isEmpty()) return;
        if(id.startsWith("f:")) play(id.substring(2), false, true);
        else if(id.startsWith("u:")) play(id.substring(2), true, true);
    }
    public synchronized void playFile(String path){ play(path, false, true); }
    public synchronized void playUrl(String url){ play(url, true, true); }

    // Prévia: externo (AVAS) ou interno (cabine), conforme a preferência (padrão interno).
    public synchronized void previewUrl(String url){ play(url, true, Store.previewExternal(app)); }
    public synchronized void previewFile(String path){ play(path, false, Store.previewExternal(app)); }
    public void previewId(String id){
        if(id==null || id.isEmpty()) return;
        if(id.startsWith("f:")) previewFile(id.substring(2));
        else if(id.startsWith("u:")) previewUrl(id.substring(2));
    }

    void play(final String src, boolean stream, final boolean external){
        stop();
        try{
            if(external) applyVolume();
            MediaPlayer m=new MediaPlayer();
            m.setAudioAttributes(external ? avasAttrs() : mediaAttrs());
            m.setDataSource(src);
            final float v = external ? vol01() : 1f;   // interno: usa o volume de mídia do carro
            m.setOnPreparedListener(p->{ try{ p.setVolume(v,v); }catch(Throwable e){} p.start(); });
            m.setOnCompletionListener(p->{ try{p.release();}catch(Throwable e){} if(mp==p) mp=null; restoreVolume(); });
            m.setOnErrorListener((p,w,x)->{ try{p.release();}catch(Throwable e){} if(mp==p) mp=null; restoreVolume(); return true; });
            if(stream) m.prepareAsync(); else { m.prepare(); }
            if(!stream){ m.setVolume(v,v); m.start(); }
            mp=m;
        }catch(Throwable e){ Log.w(TAG,"play "+src,e); restoreVolume(); }
    }

    public synchronized boolean isPlaying(){ try{ return mp!=null && mp.isPlaying(); }catch(Throwable e){ return false; } }

    public synchronized void stop(){
        if(mp!=null){ try{mp.stop();}catch(Throwable e){} try{mp.release();}catch(Throwable e){} mp=null; }
        restoreVolume();
    }

    float vol01(){ try{ return Math.max(0f, Math.min(1f, Store.hornVol(app)/100f)); }catch(Throwable e){ return 1f; } }

    /** Sobe o volume do stream AVAS pro nível escolhido, guardando o original. */
    void applyVolume(){
        if(am==null || streamAvas<0 || savedVol>=0) return;
        try{
            savedVol=am.getStreamVolume(streamAvas);
            int max=am.getStreamMaxVolume(streamAvas);
            int target=Math.round(max * Math.max(0,Math.min(100,Store.hornVol(app)))/100f);
            am.setStreamVolume(streamAvas, Math.max(1,target), 0);
        }catch(Throwable e){ Log.w(TAG,"applyVolume",e); }
    }
    void restoreVolume(){
        if(am==null || streamAvas<0 || savedVol<0) return;
        try{ am.setStreamVolume(streamAvas, savedVol, 0); }catch(Throwable e){}
        savedVol=-1;
    }
}
