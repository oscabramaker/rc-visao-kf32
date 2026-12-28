package rc;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.net.wifi.*;
import android.os.*;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
import java.lang.reflect.*;
import java.util.Locale;

public class Probe extends TextView implements Runnable {
    Lens owner;
    final int mint=0xff81edc6,ink=0xff0e1e26,white=0xffedf7f7;
    final SharedPreferences storage;
    final boolean camera;
    boolean running;
    Sample sample;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    public Probe(Context c,AttributeSet a){
        super(c,a);
        storage=c.getSharedPreferences("diagnostic",0);
        camera=activity().getClass().getName().endsWith("ControlActivity");
        setGravity(Gravity.CENTER);setTextSize(14);setTypeface(Typeface.DEFAULT_BOLD);setTextColor(ink);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xff203740);bg.setCornerRadius(dp(16));setTextColor(mint);setBackground(bg);
        idle();
        setOnClickListener(v->{if(running)finish(true,true);else if(camera)start();else options();});
        setOnLongClickListener(v->{if(!running)options();return true;});
    }
    Context activity(){
        Context c=getContext();
        for(int i=0;i<10&&c instanceof ContextWrapper&&!(c instanceof Activity);i++)c=((ContextWrapper)c).getBaseContext();
        return c;
    }
    void idle(){setText(camera?"Analisar • 15 s":"Diagnóstico Wi-Fi");}
    void options(){
        String old=storage.getString("last","");
        AlertDialog.Builder d=new AlertDialog.Builder(getContext()).setTitle("RC Diagnóstico")
            .setMessage(camera?"Deixe o carrinho parado durante a medição.":"Para medir o vídeo, toque em Play e depois em Analisar. Se a câmera não abrir, faça o teste de Wi-Fi aqui.")
            .setPositiveButton(camera?"Analisar":"Testar Wi-Fi",(box,i)->start()).setNegativeButton("Fechar",null);
        if(!old.isEmpty())d.setNeutralButton("Último relatório",(box,i)->showResult(old));
        d.show();
    }
    void start(){if(running)return;sample=new Sample();running=true;run();}
    public void run(){
        if(!running)return;
        sample.measure();
        long elapsed=SystemClock.elapsedRealtime()-sample.begin;
        if(elapsed>=15000){finish(false,true);return;}
        setText("Parar  •  "+(15-elapsed/1000)+" s");
        if(sample.n%5==0)storage.edit().putString("last",sample.report(true)).apply();
        postDelayed(this,1000);
    }
    void finish(boolean partial,boolean display){
        if(!running)return;
        running=false;removeCallbacks(this);idle();
        String report=sample.report(partial);sample=null;
        storage.edit().putString("last",report).apply();
        if(display)showResult(report);
    }
    protected void onDetachedFromWindow(){finish(true,false);super.onDetachedFromWindow();}
    protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);
        if(visibility!=VISIBLE&&running)finish(true,false);
    }
    void showResult(String report){
        Context c=getContext();Dialog dialog=new Dialog(c,android.R.style.Theme_Holo_NoActionBar);
        LinearLayout panel=new LinearLayout(c);panel.setOrientation(1);panel.setPadding(dp(18),dp(10),dp(18),dp(10));panel.setBackgroundColor(ink);
        TextView title=new TextView(c);title.setText("RC VISÃO    /    Relatório local");title.setTextSize(18);title.setTextColor(mint);
        panel.addView(title);
        ScrollView scroll=new ScrollView(c);
        TextView text=new TextView(c);text.setText(report);text.setTextSize(13);text.setTextColor(white);text.setTextIsSelectable(true);text.setPadding(0,dp(8),0,dp(8));scroll.addView(text);
        panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout row=new LinearLayout(c);
        Button copy=new Button(c);copy.setText("Copiar relatório");copy.setTextSize(13);copy.setBackgroundColor(mint);copy.setTextColor(ink);
        copy.setOnClickListener(v->{
            try{
                ClipboardManager clipboard=(ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("RC Diagnóstico",report));
                copy.setText("Copiado ✓");
            }catch(Exception e){Toast.makeText(c,"Segure o texto para selecionar e copiar.",Toast.LENGTH_LONG).show();}
        });
        row.addView(copy,new LinearLayout.LayoutParams(0,dp(48),2));
        Button close=new Button(c);close.setText("Fechar");close.setTextColor(white);close.setTextSize(13);
        close.setOnClickListener(v->dialog.dismiss());row.addView(close,new LinearLayout.LayoutParams(0,dp(48),1));
        panel.addView(row);dialog.setContentView(panel);dialog.show();dialog.getWindow().setLayout(-1,-1);
    }
    static Object field(Object o,String key){
        if(o==null)return null;
        for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass()){
            try{Field f=c.getDeclaredField(key);f.setAccessible(true);return f.get(o);}catch(Exception ignored){}
        }return null;
    }
    static Object call(Object o,String name){
        if(o==null)return null;
        try{Method m=o.getClass().getMethod(name);m.setAccessible(true);return m.invoke(o);}
        catch(Exception|LinkageError e){return null;}
    }
    static double number(Object o,String key){
        Object value=call(o,key);return value instanceof Number?((Number)value).doubleValue():-1;
    }
    static String type(Object o){return o==null?"indisponível":o.getClass().getSimpleName();}
    static String safe(Object s){
        if(!(s instanceof String))return "indisponível";
        String v=(String)s;
        return v.matches("[a-zA-Z0-9_. /-]{1,48}")?v:"indisponível";
    }
    final class Sample {
        final long begin=SystemClock.elapsedRealtime();
        int n,playing,connected,linkRead,playRead,zero,freq,changes;
        String network="indisponível",gateway="indisponível",route="indisponível",resolution="indisponível",display="",driver="indisponível",controller="indisponível",stream="indisponível",engine="indisponível",codec="indisponível";
        boolean lastPlaying;
        Stats signal=new Stats(),speed=new Stats(),fps=new Stats(),decode=new Stats(),queue=new Stats(),packets=new Stats(),bitrate=new Stats();
        void measure(){
            n++;
            try{
                Context context=getContext().getApplicationContext();
                WifiManager wm=(WifiManager)context.getSystemService(Context.WIFI_SERVICE);
                WifiInfo info=wm.getConnectionInfo();
                if(info!=null){
                    network=wm.isWifiEnabled()?Stats.network(info.getSSID()):"Wi-Fi desligado";
                    int strength=info.getRssi();if(strength>-127&&strength<0)signal.add(strength);
                    if(info.getLinkSpeed()>0)speed.add(info.getLinkSpeed());
                    int f=(int)number(info,"getFrequency");if(f>0)freq=f;
                }
                DhcpInfo dhcp=wm.getDhcpInfo();
                if(dhcp!=null)gateway=Stats.gateway(dhcp.gateway);
            }catch(Exception ignored){}
            try{
                ConnectivityManager mgr=(ConnectivityManager)getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo active=mgr.getActiveNetworkInfo();
                route=active==null?"sem rota padrão":active.getType()==ConnectivityManager.TYPE_WIFI?"Wi-Fi":active.getType()==ConnectivityManager.TYPE_MOBILE?"dados móveis":"outra";
            }catch(Exception ignored){}
            if(!camera)return;
            Object activity=activity(),video=field(activity,"ijkVideoView"),device=field(activity,"devices");
            if(video==null&&getParent() instanceof ViewGroup)video=((ViewGroup)getParent()).getChildAt(0);
            Object link=call(device,"getVideoCommunicator"),player=field(video,"mMediaPlayer");
            if(device!=null)driver=type(device);
            Object protocol=field(activity,"rxTxProtocol");if(protocol!=null)controller=type(protocol);
            if(link!=null)stream=type(link);
            if(player!=null)engine=type(player);
            Object up=call(link,"isConnected");
            if(up instanceof Boolean){linkRead++;if((Boolean)up)connected++;}
            Object play=call(video,"isPlaying");
            if(play instanceof Boolean){
                boolean on=(Boolean)play;if(playRead>0&&on!=lastPlaying)changes++;
                lastPlaying=on;playRead++;if(on)playing++;
            }
            int w=(int)number(video,"getmVideoWidth"),h=(int)number(video,"getmVideoHeight");
            if(w>0&&h>0)resolution=w+" × "+h+" ("+String.format(Locale.US,"%.3f",(double)w/h)+":1)";
            if(video instanceof View){
                View v=(View)video;display=v.getWidth()+" × "+v.getHeight();
            }
            if(player==null)return;
            if(codec.equals("indisponível")){
                Object media=call(player,"getMediaInfo");
                String decoder=safe(field(media,"mVideoDecoder"));
                if(!decoder.equals("indisponível"))codec=decoder+" / "+safe(field(media,"mVideoDecoderImpl"));
            }
            double f=number(player,"getVideoOutputFramesPerSecond");if(f>=0){fps.add(f);if(f==0)zero++;}
            f=number(player,"getVideoDecodeFramesPerSecond");if(f>=0)decode.add(f);
            f=number(player,"getVideoCachedDuration");if(f>=0)queue.add(f);
            f=number(player,"getVideoCachedPackets");if(f>=0)packets.add(f);
            f=number(player,"getBitRate");if(f>0)bitrate.add(f/1000);
        }
        String report(boolean partial){
            StringBuilder b=new StringBuilder("RC Visão 3.0 • ");
            b.append(camera?"Wi-Fi + câmera":"somente Wi-Fi").append(partial?" • parcial":"").append("\n");
            b.append("Android ").append(Build.VERSION.RELEASE).append(" • API ").append(Build.VERSION.SDK_INT);
            b.append(" • ").append((SystemClock.elapsedRealtime()-begin)/1000).append(" s • ").append(n).append(" leituras\n");
            b.append("Mín / média / máx (amostras válidas)\n\n");
            b.append("Rede: ").append(network).append(" • padrão: ").append(route).append("\n");
            b.append("Gateway local: ").append(gateway).append("\n");
            if(freq>0)b.append("Frequência: ").append(freq).append(" MHz\n");
            b.append(signal.line("Sinal","dBm")).append(speed.line("Enlace Wi-Fi","Mb/s"));
            if(camera){
                b.append("\nDispositivo: ").append(driver).append("\nControle: ").append(controller).append("\nTransporte: ").append(stream);
                b.append("\nPlayer: ").append(engine).append("\nDecoder: ").append(codec);
                b.append("\nVídeo: ").append(resolution).append("\nÁrea do player: ").append(display).append("\n");
                b.append("Conexão ativa: ").append(linkRead==0?"indisponível":connected+"/"+linkRead).append("\n");
                b.append("Reproduzindo: ").append(playRead==0?"indisponível":playing+"/"+playRead).append(" • transições: ").append(changes).append("\n");
                b.append(fps.line("Saída","fps")).append(decode.line("Decodificação","fps"));
                if(fps.n>0)b.append("Leituras a 0 fps: ").append(zero).append("/").append(fps.n).append("\n");
                b.append(queue.line("Fila de vídeo","ms")).append(packets.line("Fila","pacotes")).append(bitrate.line("Bitrate informado","kb/s"));
                b.append("A fila não representa a latência total.\n");
            }
            if(owner!=null){
                b.append("Modo ").append(owner.names[owner.val("mode")]).append(" • zoom ").append(owner.val("zoom")).append("% • X/Y ").append(owner.val("width")).append("/").append(owner.val("height")).append("%\n");
                b.append(owner.vision==null?"IA desligada":owner.vision.summary()).append("\n");
            }
            return b.append("Fim do relatório.").toString();
        }
    }
}
