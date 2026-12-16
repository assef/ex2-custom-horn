package com.ex2.customhorn;

import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Busca sons no myinstants.com raspando o HTML público (nome + mp3 + cor).
 *  Uso pessoal: o app baixa/toca um som que o usuário escolhe, no carro dele. */
public class MyInstants {
    static final String BASE="https://www.myinstants.com";
    static final String UA="Mozilla/5.0 (Linux; Android 9; EX2) AppleWebKit/537.36";

    public static class Result {
        public final String name, mp3, color;
        public Result(String name,String mp3,String color){ this.name=name; this.mp3=mp3; this.color=color; }
        public String fileName(){ int i=mp3.lastIndexOf('/'); String n=i>=0?mp3.substring(i+1):mp3; return n; }
    }

    static final Pattern P_MP3   = Pattern.compile("play\\('(/media/sounds/[^']+)'");
    static final Pattern P_NAME  = Pattern.compile("class=\"instant-link[^\"]*\">([^<]+)</a>");
    static final Pattern P_COLOR = Pattern.compile("small-button-background\" style=\"background-color:(#[0-9A-Fa-f]{6})");

    public static List<Result> search(String q){ return parse(get(BASE+"/en/search/?name="+enc(q))); }
    public static List<Result> trending(){ return parse(get(BASE+"/en/index/br/")); }

    static List<Result> parse(String html){
        List<Result> out=new ArrayList<>();
        if(html==null) return out;
        List<String> mp3=all(P_MP3,html), name=all(P_NAME,html), color=all(P_COLOR,html);
        int n=mp3.size();
        for(int i=0;i<n;i++){
            String nm = i<name.size()? unescape(name.get(i)) : "som";
            String cl = i<color.size()? color.get(i) : "#444444";
            out.add(new Result(nm, BASE+mp3.get(i), cl));
        }
        return out;
    }
    static List<String> all(Pattern p, String s){ List<String> l=new ArrayList<>(); Matcher m=p.matcher(s); while(m.find()) l.add(m.group(1)); return l; }

    /** Baixa um som pra um arquivo. */
    public static boolean download(Result r, File dest){
        try{
            byte[] data=bytes(r.mp3);
            if(data==null || data.length<256) return false;
            File tmp=new File(dest.getAbsolutePath()+".part");
            try(FileOutputStream fo=new FileOutputStream(tmp)){ fo.write(data); }
            return tmp.renameTo(dest);
        }catch(Throwable e){ Log.w("CustomHorn","mi download",e); return false; }
    }

    static String get(String url){ byte[] b=bytes(url); return b==null?null:new String(b, java.nio.charset.StandardCharsets.UTF_8); }
    static byte[] bytes(String url){
        HttpURLConnection c=null;
        try{
            c=(HttpURLConnection)new URL(url).openConnection();
            c.setRequestProperty("User-Agent",UA);
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(12000); c.setReadTimeout(20000);
            int code=c.getResponseCode();
            if(code>=300&&code<400){ String loc=c.getHeaderField("Location"); c.disconnect();
                c=(HttpURLConnection)new URL(loc).openConnection(); c.setRequestProperty("User-Agent",UA);
                c.setConnectTimeout(12000); c.setReadTimeout(20000); code=c.getResponseCode(); }
            if(code<200||code>=300) return null;
            try(InputStream in=c.getInputStream(); ByteArrayOutputStream bo=new ByteArrayOutputStream()){
                byte[] buf=new byte[65536]; int rd; long tot=0;
                while((rd=in.read(buf))>0){ bo.write(buf,0,rd); tot+=rd; if(tot>40_000_000L) break; }
                return bo.toByteArray();
            }
        }catch(Throwable e){ Log.w("CustomHorn","mi get "+url,e); return null; }
        finally{ if(c!=null) c.disconnect(); }
    }
    static String enc(String s){ try{ return URLEncoder.encode(s,"UTF-8"); }catch(Throwable e){ return s; } }
    static String unescape(String s){ return s.replace("&amp;","&").replace("&#39;","'").replace("&quot;","\"").replace("&gt;",">").replace("&lt;","<").trim(); }
}
