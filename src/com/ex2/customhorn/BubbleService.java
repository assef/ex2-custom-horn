package com.ex2.customhorn;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Bolha flutuante única. Toque abre um leque com os botões que o usuário escolheu (até 3);
 *  toque num botão toca o som no alto-falante externo e recolhe. Arrastável. */
public class BubbleService extends Service {
    static final String CH="horn";
    WindowManager wm;
    View rootV; LinearLayout row; TextView bubble; LinearLayout fan;
    WindowManager.LayoutParams lp;
    boolean expanded=false;
    int screenW;
    int slotCount=0; String singleSid=null; String playingSid=null;

    int px(float dp){ return Math.round(dp*Store.UI_DPI/160f); }

    @Override public void onCreate(){
        super.onCreate();
        startForeground(0xB0, note());
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        screenW=getResources().getDisplayMetrics().widthPixels;
    }
    @Override public int onStartCommand(Intent i, int f, int id){ build(); return START_STICKY; }
    @Override public IBinder onBind(Intent i){ return null; }
    @Override public void onDestroy(){ super.onDestroy(); remove(); }

    void remove(){ if(rootV!=null){ try{ wm.removeView(rootV); }catch(Throwable e){} rootV=null; } }

    void build(){
        remove();
        row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);

        fan=new LinearLayout(this); fan.setOrientation(LinearLayout.HORIZONTAL); fan.setGravity(Gravity.CENTER_VERTICAL);
        fan.setVisibility(View.GONE);
        List<int[]> slots=new ArrayList<>();
        for(int i=0;i<3;i++){ String sid=Store.btnSound(this,i); if(sid!=null && !sid.isEmpty()) slots.add(new int[]{i}); }
        slotCount=slots.size(); singleSid=slotCount==1?Store.btnSound(this,slots.get(0)[0]):null;
        for(int[] s: slots){
            final int idx=s[0]; final String sid=Store.btnSound(this,idx);
            TextView b=circle(px(64), Store.btnColor(this,idx), Store.btnEmoji(this,idx), 26);
            LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(px(64),px(64)); blp.setMargins(px(6),0,px(6),0); b.setLayoutParams(blp);
            b.setOnClickListener(v->{ bump(v); toggleSound(sid); });
            fan.addView(b);
        }

        bubble=circle(px(72), Store.bubbleColor(this), "📣", 30);
        bubble.setLayoutParams(new LinearLayout.LayoutParams(px(72),px(72)));

        row.addView(fan); row.addView(bubble);   // leque à esquerda, bolha à direita (expande p/ dentro)
        rootV=row;

        lp=new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.START;
        lp.x=Store.prefs(this).getInt("bx", screenW-px(90));
        lp.y=Store.prefs(this).getInt("by", px(120));

        rootV.setOnTouchListener(outside);
        attachDrag(bubble);
        try{ wm.addView(rootV, lp); }catch(Throwable e){}
    }

    final View.OnTouchListener outside=new View.OnTouchListener(){
        @Override public boolean onTouch(View v, MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_OUTSIDE){ collapse(); return true; }
            return false;
        }
    };

    void attachDrag(View v){
        v.setOnTouchListener(new View.OnTouchListener(){
            int x0,y0; float tx,ty; boolean moved;
            @Override public boolean onTouch(View view, MotionEvent e){
                switch(e.getActionMasked()){
                    case MotionEvent.ACTION_DOWN: x0=lp.x; y0=lp.y; tx=e.getRawX(); ty=e.getRawY(); moved=false; return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx=(int)(e.getRawX()-tx), dy=(int)(e.getRawY()-ty);
                        if(Math.abs(dx)>px(8)||Math.abs(dy)>px(8)) moved=true;
                        lp.x=x0+dx; lp.y=y0+dy; try{ wm.updateViewLayout(rootV,lp); }catch(Throwable ex){}
                        return true;
                    case MotionEvent.ACTION_UP:
                        if(moved){ Store.prefs(BubbleService.this).edit().putInt("bx",lp.x).putInt("by",lp.y).apply(); }
                        else { bump(view); onBubbleTap(); }
                        return true;
                }
                return false;
            }
        });
    }

    /** Mesmo som tocando → para; som diferente → troca. */
    void toggleSound(String sid){
        if(sid==null || sid.isEmpty()) return;
        if(AvasPlayer.I.isPlaying() && sid.equals(playingSid)){ AvasPlayer.I.stop(); playingSid=null; }
        else { AvasPlayer.I.playId(sid); playingSid=sid; }
    }
    /** 1 som = a bolha é o gatilho (toca/para o mesmo); 2+ = abre/fecha o leque; 0 = nada. */
    void onBubbleTap(){
        if(slotCount==1){ toggleSound(singleSid); }
        else if(slotCount>=2){ if(expanded) collapse(); else expand(); }
    }
    void expand(){
        if(fan.getChildCount()==0) return;
        expanded=true; fan.setVisibility(View.VISIBLE); if(bubble!=null) bubble.setText("✕");
        rootV.post(()->{ // garante que o leque caiba na tela
            rootV.measure(View.MeasureSpec.UNSPECIFIED,View.MeasureSpec.UNSPECIFIED);
            int w=rootV.getMeasuredWidth();
            if(lp.x+w>screenW-px(8)){ lp.x=Math.max(px(8), screenW-px(8)-w); try{ wm.updateViewLayout(rootV,lp); }catch(Throwable e){} }
        });
    }
    void collapse(){ expanded=false; if(fan!=null) fan.setVisibility(View.GONE); if(bubble!=null) bubble.setText("📣"); }

    void bump(View v){ v.animate().scaleX(1.18f).scaleY(1.18f).setDuration(90).withEndAction(()->v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()).start(); }

    TextView circle(int size, int color, String glyph, int spDummy){
        TextView b=new TextView(this); b.setText(glyph); b.setGravity(Gravity.CENTER); b.setTextColor(Color.WHITE);
        b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size*0.42f);
        GradientDrawable g=new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor(color);
        g.setStroke(px(2), 0x66FFFFFF); b.setBackground(g); b.setElevation(px(6));
        return b;
    }

    Notification note(){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26 && nm.getNotificationChannel(CH)==null)
            nm.createNotificationChannel(new NotificationChannel(CH,"Buzina",NotificationManager.IMPORTANCE_LOW));
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CH):new Notification.Builder(this);
        return b.setContentTitle("EX2 Custom Horn").setContentText("Bolha flutuante ativa")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off).build();
    }
}
