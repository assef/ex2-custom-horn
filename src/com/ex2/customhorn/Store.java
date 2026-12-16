package com.ex2.customhorn;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Biblioteca de sons (embutidos + importados da USB/pasta) e atribuição aos 3 botões. */
public class Store {
    public static final int UI_DPI = 190;   // tamanho aprovado pelo usuário
    public static final int[] COLORS = {0xFFE53935, 0xFF43A047, 0xFF1E88E5}; // vermelho, verde, azul
    static final String[] AUDIO_EXT = {".mp3",".wav",".ogg",".m4a",".aac",".flac"};

    public static SharedPreferences prefs(Context c){ return c.getSharedPreferences("customhorn", Context.MODE_PRIVATE); }
    public static File soundsDir(Context c){ File d=new File(c.getExternalFilesDir(null),"sounds"); d.mkdirs(); return d; }

    /** Copia os sons embutidos (assets/sounds) pra pasta de sons, se ainda não estiverem lá. */
    public static void ensureBundled(Context c){
        try{
            String[] names=c.getAssets().list("sounds");
            if(names==null) return;
            File dir=soundsDir(c);
            for(String n: names){
                File out=new File(dir,n);
                if(out.exists()) continue;
                try(java.io.InputStream in=c.getAssets().open("sounds/"+n); java.io.FileOutputStream fo=new java.io.FileOutputStream(out)){
                    byte[] b=new byte[65536]; int r; while((r=in.read(b))>0) fo.write(b,0,r);
                }
            }
        }catch(Throwable e){}
    }

    /** Um som salvo: id "f:/caminho" + rótulo. */
    public static class Snd {
        public final String id, label;
        public Snd(String id,String label){ this.id=id; this.label=label; }
        public boolean isFile(){ return id.startsWith("f:"); }
        public String path(){ return id.substring(2); }
    }

    /** Sons salvos (arquivos na pasta do app: embutidos + baixados + importados). */
    public static List<Snd> all(Context c){
        List<Snd> out=new ArrayList<>();
        File[] fs=soundsDir(c).listFiles((d,n)-> isAudio(n));
        if(fs!=null){
            java.util.Arrays.sort(fs, Comparator.comparing(f->f.getName().toLowerCase()));
            for(File f: fs) out.add(new Snd("f:"+f.getAbsolutePath(), labelOf(c,f.getName())));
        }
        return out;
    }
    public static Snd byId(Context c, String id){
        if(id==null) return null;
        for(Snd s: all(c)) if(s.id.equals(id)) return s;
        return null;
    }

    static boolean isAudio(String n){ n=n.toLowerCase(); for(String e:AUDIO_EXT) if(n.endsWith(e)) return true; return false; }
    static String stripExt(String n){ int i=n.lastIndexOf('.'); return i>0?n.substring(0,i):n; }

    /** Rótulo bonito: usa o nome salvo (My Instants) ou embeleza o nome do arquivo. */
    public static String labelOf(Context c, String fileName){
        String saved=prefs(c).getString("lbl:"+fileName, null);
        if(saved!=null) return saved;
        return pretty(stripExt(fileName));
    }
    public static void setLabel(Context c, String fileName, String label){ prefs(c).edit().putString("lbl:"+fileName, label).apply(); }
    static String pretty(String s){
        // tira sufixo aleatório do My Instants (7+ chars com dígito, ou maiúsc+minúsc misturados)
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("_([A-Za-z0-9]{7,})$").matcher(s);
        if(m.find()){ String suf=m.group(1);
            boolean random = suf.matches(".*[0-9].*") || (suf.matches(".*[a-z].*") && suf.matches(".*[A-Z].*"));
            if(random) s=s.substring(0,m.start());
        }
        s=s.replaceAll("[-_]+"," ").trim();
        if(s.isEmpty()) return "som";
        return Character.toUpperCase(s.charAt(0))+s.substring(1);
    }

    // ---- botões ----
    public static String btnSound(Context c, int i){ return prefs(c).getString("btn"+i, ""); }
    public static void setBtnSound(Context c, int i, String id){ prefs(c).edit().putString("btn"+i, id).apply(); }
    public static int btnColor(Context c, int i){ return prefs(c).getInt("btncolor"+i, COLORS[i]); }
    public static void setBtnColor(Context c, int i, int col){ prefs(c).edit().putInt("btncolor"+i, col).apply(); }
    public static String btnEmoji(Context c, int i){ return prefs(c).getString("btnemoji"+i, "📣"); }
    public static void setBtnEmoji(Context c, int i, String e){ prefs(c).edit().putString("btnemoji"+i, e).apply(); }
    public static int hornVol(Context c){ return prefs(c).getInt("horn_vol", 90); }
    public static void setHornVol(Context c, int v){ prefs(c).edit().putInt("horn_vol", v).apply(); }
    public static boolean previewExternal(Context c){ return prefs(c).getBoolean("preview_external", false); }
    public static void setPreviewExternal(Context c, boolean e){ prefs(c).edit().putBoolean("preview_external", e).apply(); }
    public static int bubbleColor(Context c){ return prefs(c).getInt("bubble_color", 0xFF1E88E5); }
    public static void setBubbleColor(Context c, int col){ prefs(c).edit().putInt("bubble_color", col).apply(); }
    public static boolean floatersOn(Context c){ return prefs(c).getBoolean("floaters_on", false); }
    public static void setFloatersOn(Context c, boolean on){ prefs(c).edit().putBoolean("floaters_on", on).apply(); }

    /** Importa áudios da USB / pastas externas pra pasta do app. Retorna quantos copiou. */
    public static int importExternal(Context c){
        int copied=0;
        List<File> roots=new ArrayList<>();
        File st=new File("/storage");
        File[] mounts=st.listFiles();
        if(mounts!=null) for(File m: mounts){
            String n=m.getName();
            if(n.equals("emulated")||n.equals("self")) continue; // pula interno
            roots.add(m);
        }
        roots.add(new File("/sdcard/CustomHorn"));
        roots.add(new File("/sdcard/Download"));
        File dst=soundsDir(c);
        for(File r: roots){
            if(r==null || !r.isDirectory()) continue;
            copied += scanCopy(r, dst, 0);
        }
        return copied;
    }
    static int scanCopy(File dir, File dst, int depth){
        if(depth>4) return 0; int n=0;
        File[] fs=dir.listFiles(); if(fs==null) return 0;
        for(File f: fs){
            try{
                if(f.isDirectory()){ n+=scanCopy(f,dst,depth+1); }
                else if(isAudio(f.getName())){
                    File out=new File(dst, f.getName());
                    if(!out.exists() && f.length()>0 && f.length()<30_000_000L){ copy(f,out); n++; }
                }
            }catch(Throwable e){}
        }
        return n;
    }
    static void copy(File a, File b) throws Exception {
        try(FileInputStream in=new FileInputStream(a); FileOutputStream out=new FileOutputStream(b)){
            byte[] buf=new byte[65536]; int r; while((r=in.read(buf))>0) out.write(buf,0,r);
        }
    }
}
