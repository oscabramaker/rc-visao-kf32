package rc;
import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.input.InputManager;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.lang.reflect.*;

public class Lens extends TextView implements Runnable,InputManager.InputDeviceListener {
    final int mint=0xff7ce4c4, ink=0xff0d1921, slate=0xff20343e, white=0xffeaf4f7;
    LinearLayout dock;
    View oldBar;
    TextView rec,driveButton,aiButton;
    Probe probe;
    Object lastRender;
    View original(String id){return ((View)getParent()).findViewById(getResources().getIdentifier(id,"id",getContext().getPackageName()));}
    void press(String id){
        View v=original(id);
        if(v!=null&&v.isEnabled()&&v.getVisibility()==VISIBLE)v.performClick();
        else msg("Recurso indisponível neste modo.");
    }
    void syncDock(ViewGroup root){
        if(dock==null){
            oldBar=original("control_bar_default");
            dock=box(0);dock.setPadding(dp(5),0,dp(5),0);dock.setBackground(bg(0xe509171e,16));
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(Math.min(root.getWidth()-dp(20),dp(516)),dp(48),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
            lp.topMargin=dp(10);root.addView(dock,lp);
            button(dock,"Sair",false,()->{stop();press("control_bar_back_button");});
            driveButton=button(dock,"Pilotar",false,()->{stop();press("control_bar_rocker");});
            button(dock,"Foto",false,()->press("control_bar_take_picture"));
            rec=button(dock,"Gravar",false,()->press("control_bar_record_video"));
            aiButton=button(dock,"IA",false,()->{page=4;menu();});
            button(dock,"Mais",false,()->{set("optLegacy",1);refresh();msg("Em Painel › Vídeo, volte à barra compacta.");});
            probe=new Probe(getContext(),null);probe.owner=this;
            probe.setVisibility(GONE);
            FrameLayout.LayoutParams log=new FrameLayout.LayoutParams(dp(148),dp(42),Gravity.BOTTOM|Gravity.RIGHT);
            log.bottomMargin=dp(12);log.rightMargin=dp(15);root.addView(probe,log);
        }
        boolean compact=val("optLegacy")==0;
        if(oldBar!=null){
            if(compact&&oldBar.getVisibility()==VISIBLE){oldBar.setVisibility(INVISIBLE);hiddenByUs=true;}
            else if(!compact&&hiddenByUs){oldBar.setVisibility(VISIBLE);hiddenByUs=false;}
        }
        dock.setVisibility(compact?VISIBLE:GONE);
        View record=original("control_bar_record_video");
        boolean recording=record instanceof ToggleButton&&((ToggleButton)record).isChecked();
        rec.setText(recording?"Parar":"Gravar");rec.setTextColor(recording?0xffff8279:white);
        driveButton.setTextColor(rocker!=null&&rocker.isShown()?mint:white);
        aiButton.setTextColor(val("optObjects")+val("optLine")+val("optObstacle")+val("optPark")>0?mint:white);
        probe.setVisibility(probe.running?VISIBLE:GONE);
    }
    boolean hiddenByUs;
    void optics(){
        try{
            Object rv=field(video,"mRenderView");
            if(rv==null)return;
            if(rv!=lastRender){lastRender=rv;filterOn=false;configured=false;}
            Class<?> v=video.getClass();
            v.getMethod("setMagnification",double.class,double.class).invoke(video,1d,1d);
            v.getMethod("setMagnificationXCoefficient",double.class).invoke(video,1d);
            v.getMethod("setMagnificationYCoefficient",double.class).invoke(video,1d);
        }catch(Exception ignored){}
    }
    void fullFrame(){
        set("zoom",100);set("width",100);set("height",100);set("curve",100);set("mode",0);
        optics();applyColor();refresh();
    }
    Object warp(Class<?> base)throws Exception{
        float correction=(val("curve")-100)/250f;
        float aspect=((View)getParent()).getWidth()/(float)Math.max(1,((View)getParent()).getHeight());
        float expand=val("mode")==3?Math.max(-.35f,Math.min(.46f,aspect/(4f/3)-1f)):0;
        String vert="attribute vec4 position; attribute vec4 inputTextureCoordinate; varying highp vec2 textureCoordinate; void main(){gl_Position=position;textureCoordinate=inputTextureCoordinate.xy;}";
        String frag="precision highp float; varying highp vec2 textureCoordinate; uniform sampler2D inputImageTexture; void main(){vec2 p=textureCoordinate*2.0-1.0;"+
            "p.x+=("+expand+")*p.x*(1.0-p.x*p.x);"+
            "p+=("+correction+")*p*(1.0-p*p)*vec2(p.y*p.y,p.x*p.x);"+
            "gl_FragColor=texture2D(inputImageTexture,clamp(0.5+0.5*p,0.0,1.0));}";
        return base.getConstructor(String.class,String.class).newInstance(vert,frag);
    }

    Vision vision;
    void aiRow(LinearLayout body,String key,String title,Runnable rebuild){
        LinearLayout row=box(0);body.addView(row);
        boolean on=val(key)==1;
        button(row,(on?"✓   ":"")+title,on,()->{set(key,on?0:1);refresh();rebuild.run();});
    }
    SharedPreferences prefs;
    View video,rocker;
    TextView hud;
    boolean configured,armed,enabled,filterOn;
    int device=-1;
    float ax,ay;
    InputManager input;
    String[] names={"Inteira","4:3","16:9","Pano"};
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    int val(String key){return prefs.getInt(key,key.equals("confidence")?50:key.equals("optDetail")?1:key.equals("gas")?45:key.equals("steer")?75:key.equals("dead")?15:key.equals("sharp")||key.equals("mode")||key.startsWith("opt")?0:100);}
    void set(String key,int x){prefs.edit().putInt(key,x).apply();}
    GradientDrawable bg(int color,int r){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;
    }
    public Lens(Context c,AttributeSet a){
        super(c,a);prefs=c.getSharedPreferences("lens",0);
        input=(InputManager)c.getSystemService(Context.INPUT_SERVICE);
        setTextColor(ink);setTextSize(12);setGravity(Gravity.CENTER);setBackground(bg(mint,20));
        setOnClickListener(v->menu());setOnLongClickListener(v->{stop();fullFrame();msg("Quadro completo • 1×");return true;});
        setFocusableInTouchMode(true);label();
    }
    void label(){setText(armed?"PARAR":enabled?"L1 • PAD":"Painel  •  "+names[val("mode")]);}
    Object field(Object o,String key)throws Exception{
        Class<?> type=o.getClass();
        while(type!=null){
            try{Field f=type.getDeclaredField(key);f.setAccessible(true);return f.get(o);}
            catch(NoSuchFieldException ignored){type=type.getSuperclass();}
        }
        throw new NoSuchFieldException(key);
    }
    Object call(Object o,String key)throws Exception{return o.getClass().getMethod(key).invoke(o);}
    void msg(String s){Toast.makeText(getContext(),s,Toast.LENGTH_SHORT).show();}
    protected void onAttachedToWindow(){
        super.onAttachedToWindow();input.registerInputDeviceListener(this,null);
        video=((ViewGroup)getParent()).getChildAt(0);
        try{video.getClass().getMethod("setFrameDrop",int.class).invoke(video,val("optFast")==1?5:2);}catch(Exception ignored){}
        post(this);
    }
    protected void onDetachedFromWindow(){
        if(probe!=null&&probe.running)probe.finish(true,false);if(vision!=null){vision.end();vision=null;}stop();enabled=false;input.unregisterInputDeviceListener(this);removeCallbacks(this);
        if(hud!=null&&hud.getParent() instanceof ViewGroup){
            ViewGroup parent=(ViewGroup)hud.getParent();View old=hud;parent.post(()->parent.removeView(old));hud=null;
        }
        super.onDetachedFromWindow();
    }
    public void run(){
        if(getParent()==null)return;
        ViewGroup root=(ViewGroup)getParent();
        try{
            if(rocker==null)rocker=(View)field(getContext(),"rockerControlPanel");
            if(rocker!=null){
                float size=val("size")/100f;
                rocker.setScaleX(size);rocker.setScaleY(size);rocker.setAlpha(val("alpha")/100f);
            }
        }catch(Exception ignored){}
        if(root.getWidth()>0)syncDock(root);
        optics();
        if(armed&&(!ready()||InputDevice.getDevice(device)==null||!isFocused()))stop();
        try{
            if(!configured){video.getClass().getMethod("setAspectRatio",int.class).invoke(video,3);configured=true;}
            int w=(Integer)call(video,"getmVideoWidth"),h=(Integer)call(video,"getmVideoHeight");
            int x=root.getWidth(),y=root.getHeight(),mode=val("mode"),zoom=val("zoom"),width=val("width");
            if(x>0&&y>0){
                int[] size=Scan.size(w,h,x,y,mode,zoom,width,val("height"));
                int a=size[0],b=size[1];
                ViewGroup.LayoutParams p=video.getLayoutParams();
                if(p.width!=a||p.height!=b){p.width=a;p.height=b;video.setLayoutParams(p);}
            }
            if(w>0&&h>0&&!filterOn&&hasColor())applyColor();
            if(val("optHud")==1){
                if(hud==null){
                    hud=text("",12,mint);hud.setPadding(dp(10),dp(4),dp(10),dp(4));hud.setBackground(bg(0xd00d1921,12));
                    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.LEFT);
                    lp.leftMargin=dp(12);lp.bottomMargin=dp(9);root.addView(hud,lp);
                }
                String info=w>0?w+" × "+h:"Aguardando vídeo";
                try{
                    Object player=field(video,"mMediaPlayer");
                    float fps=(Float)call(player,"getVideoOutputFramesPerSecond");
                    long ms=(Long)call(player,"getVideoCachedDuration");
                    if(fps>0)info+="   "+Math.round(fps)+" fps";
                    if(ms>=0)info+="   fila "+ms+" ms";
                }catch(Exception ignored){}
                hud.setText(info);hud.setVisibility(VISIBLE);
            }else if(hud!=null)hud.setVisibility(GONE);
        }catch(Exception e){if(!configured)setText("Ajustes");}
        if(vision==null&&(val("optObjects")+val("optObstacle")+val("optLine")+val("optPark")>0)){
            vision=new Vision(this);root.addView(vision,1,new FrameLayout.LayoutParams(-1,-1));
        }
        if(vision!=null)vision.update();
        postDelayed(this,500);
    }
    boolean hasColor(){return val("mode")==3||val("curve")!=100|| val("light")!=100||val("contrast")!=100||val("sat")!=100||val("sharp")!=0;}
    void applyColor(){
        filterOn=true;
        try{
            String prefix="jp.co.cyberagent.android.gpuimage.filter.GPUImage";
            Class<?> base=Class.forName(prefix+"Filter");
            ArrayList<Object> list=new ArrayList<>();
            if(val("mode")==3||val("curve")!=100)list.add(warp(base));
            String[] types={"Brightness","Contrast","Saturation","Sharpen"};
            float[] values={(val("light")-100)/100f,val("contrast")/100f,val("sat")/100f,val("sharp")/100f};
            for(int i=0;i<4;i++)if(values[i]!=(i==1||i==2?1:0)&&val("optFast")==0)
                list.add(Class.forName(prefix+types[i]+"Filter").getConstructor(float.class).newInstance(values[i]));
            Object fx=list.isEmpty()?base.getConstructor().newInstance():list.size()==1?list.get(0):Class.forName(prefix+"FilterGroup").getConstructor(List.class).newInstance(list);
            video.getClass().getMethod("setGPUFilter",base).invoke(video,fx);
        }catch(Exception e){msg("Filtro indisponível neste aparelho");}
    }
    boolean ready(){
        try{return enabled&&hasWindowFocus()&&rocker!=null&&rocker.isShown()&&(Boolean)call(video,"isPlaying")&&
            !((ToggleButton)field(getContext(),"mControlBarSensorControl")).isChecked();}
        catch(Exception e){return false;}
    }
    boolean drive(float gas,float steer){
        try{
            Object listener=field(getContext(),"controlListener");
            Class<?> l=Class.forName("com.guanxukeji.drone_rocker.ControlListener");
            l.getMethod("setAcceleratorRockerPercentageY",float.class).invoke(listener,gas);
            l.getMethod("setDirectionRockerPercentageX",float.class).invoke(listener,steer);
            l.getMethod("notifyCallBack").invoke(listener);
            return true;
        }catch(Exception e){return false;}
    }
    float axis(float a){
        float dead=val("dead")/100f;
        if(Float.isNaN(a)||Math.abs(a)<=dead)return 0;
        return Math.signum(a)*Math.min(1,(Math.abs(a)-dead)/(1-dead));
    }
    void stop(){
        if(armed){armed=false;drive(0,0);}
        device=-1;label();
    }
    public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(!focus)stop();else if(enabled)requestFocus();}
    protected void onFocusChanged(boolean gain,int d,android.graphics.Rect r){super.onFocusChanged(gain,d,r);if(!gain&&armed)stop();}
    public void onInputDeviceAdded(int id){}
    public void onInputDeviceRemoved(int id){if(id==device)stop();}
    public void onInputDeviceChanged(int id){if(id==device)stop();}
    public boolean onTouchEvent(MotionEvent e){if(armed){stop();return true;}return super.onTouchEvent(e);}
    public boolean onKeyDown(int key,KeyEvent e){
        if(enabled&&key==KeyEvent.KEYCODE_BUTTON_L1&&(e.getSource()&InputDevice.SOURCE_GAMEPAD)==InputDevice.SOURCE_GAMEPAD){
            if(e.getRepeatCount()==0&&!armed){
                if(!ready())msg("Ative os joysticks na tela e desligue o sensor de movimento.");
                else if(ax!=0||ay!=0)msg("Centralize o analógico esquerdo.");
                else if(drive(0,0)){armed=true;device=e.getDeviceId();label();}
                else msg("Comando indisponível");
            }
            return true;
        }
        if(armed){stop();return true;}
        return super.onKeyDown(key,e);
    }
    public boolean onKeyUp(int key,KeyEvent e){
        if(enabled&&key==KeyEvent.KEYCODE_BUTTON_L1){stop();return true;}
        return super.onKeyUp(key,e);
    }
    public boolean onGenericMotionEvent(MotionEvent e){
        if(enabled&&(e.getSource()&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK){
            if(armed&&device!=e.getDeviceId())return true;
            ax=axis(e.getAxisValue(MotionEvent.AXIS_X));ay=axis(-e.getAxisValue(MotionEvent.AXIS_Y));
            if(armed&&(!ready()||e.getActionMasked()==MotionEvent.ACTION_CANCEL||!drive(ay*val("gas"),ax*val("steer"))))stop();
            return true;
        }
        return super.onGenericMotionEvent(e);
    }
    TextView text(String s,int size,int color){TextView t=new TextView(getContext());t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    LinearLayout box(int orientation){LinearLayout b=new LinearLayout(getContext());b.setOrientation(orientation);return b;}
    TextView button(LinearLayout row,String s,boolean active,Runnable click){
        TextView t=text(s,13,active?ink:white);t.setGravity(Gravity.CENTER);t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);t.setBackground(bg(active?mint:slate,10));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(40),1);p.setMargins(dp(2),dp(4),dp(2),dp(4));row.addView(t,p);
        t.setOnClickListener(v->click.run());return t;
    }
    void slider(LinearLayout body,String key,String name,int min,int max,boolean color){
        TextView caption=text(name+"   "+val(key)+"%",13,white);body.addView(caption);
        SeekBar bar=new SeekBar(getContext());bar.getProgressDrawable().setColorFilter(mint,android.graphics.PorterDuff.Mode.SRC_IN);bar.setMax(max-min);bar.setProgress(val(key)-min);body.addView(bar,-1,dp(36));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){if(color)applyColor();}
            public void onProgressChanged(SeekBar b,int n,boolean user){
                if(user){set(key,n+min);caption.setText(name+"   "+(n+min)+"%");if(!color)refresh();}
            }
        });
    }
    void refresh(){label();removeCallbacks(this);run();}
    void reset(){stop();enabled=false;prefs.edit().clear().apply();applyColor();refresh();}
    int page;
    void menu(){
        stop();
        Dialog d=new Dialog(getContext(),android.R.style.Theme_Holo_NoActionBar);
        LinearLayout panel=box(1);panel.setPadding(dp(14),dp(10),dp(14),dp(8));panel.setBackgroundColor(ink);
        LinearLayout top=box(0);panel.addView(top);
        TextView logo=text("RC VISÃO   /   03",16,mint);logo.setGravity(Gravity.CENTER_VERTICAL);top.addView(logo,new LinearLayout.LayoutParams(0,dp(46),1));
        button(top,"Pronto",true,()->d.dismiss());
        LinearLayout tabs=box(0);panel.addView(tabs);
        ScrollView scroll=new ScrollView(getContext());panel.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout body=box(1);scroll.addView(body);
        Runnable render=new Runnable(){public void run(){
            body.removeAllViews();tabs.removeAllViews();scroll.scrollTo(0,0);
            String[] sections={"Lente","Cor","Pilotar","Vídeo","IA"};
            for(int i=0;i<sections.length;i++){final int j=i;button(tabs,sections[i],i==page,()->{page=j;run();});}
            LinearLayout row=box(0);body.addView(row);
            if(page==0){
                for(int i=0;i<4;i++){final int j=i;button(row,names[i],i==val("mode"),()->{set("mode",j);applyColor();refresh();run();});}
                LinearLayout restore=box(0);body.addView(restore);button(restore,"Quadro completo  •  1×",false,()->{fullFrame();run();});
                slider(body,"zoom","Zoom",60,200,false);slider(body,"width","Largura",50,180,false);
                slider(body,"height","Altura",50,180,false);slider(body,"curve","Curvatura • neutra em 100%",55,145,true);
                body.addView(text("Segure Painel para voltar a 1×. Inteira mantém a proporção do vídeo. Pano expande as laterais. Acima de 100%, largura, altura ou zoom podem cortar bordas.",13,mint));
            }else if(page==1){
                if(val("optFast")==1){body.addView(text("Desative o modo rápido na aba Vídeo para usar filtros.",14,mint));return;}
                button(row,"Natural",false,()->{set("light",100);set("contrast",100);set("sat",100);set("sharp",0);applyColor();run();});
                button(row,"Pouca luz",false,()->{set("light",118);set("contrast",108);set("sat",94);set("sharp",0);applyColor();run();});
                slider(body,"light","Brilho",65,135,true);slider(body,"contrast","Contraste",60,150,true);
                slider(body,"sat","Saturação",0,180,true);slider(body,"sharp","Nitidez",0,100,true);
            }else if(page==2){
                button(row,enabled?"Gamepad ligado":"Ativar gamepad",enabled,()->{enabled=!enabled;label();run();});
                body.addView(text("Ative os joysticks na tela. Segure L1 e mova o analógico esquerdo. Solte L1 para parar.",13,mint));
                slider(body,"gas","Aceleração do gamepad",10,100,false);slider(body,"steer","Direção do gamepad",10,100,false);
                slider(body,"dead","Zona morta",5,40,false);slider(body,"size","Tamanho dos controles na tela",65,110,false);
                slider(body,"alpha","Visibilidade dos controles",25,100,false);
            }else if(page==4){
                aiRow(body,"optObjects","Pessoas e objetos",this);
                aiRow(body,"optDetail","Detalhe no centro • modo normal",this);
                aiRow(body,"optObstacle","Alerta no centro",this);
                aiRow(body,"optPark","Guias de estacionamento",this);
                aiRow(body,"optLine","Seguir linha • orientação",this);
                if(val("optLine")==1)aiRow(body,"optLight",val("optLight")==1?"Faixa clara":"Faixa escura",this);
                slider(body,"confidence","Confiança mínima",35,90,false);
                body.addView(text("Somente orientação visual. Não freia, não dirige e não mede distância. Funciona após fechar o painel. O modo rápido reduz a frequência de análise.",13,mint));
            }else{
                button(row,"Dados ao vivo",val("optHud")==1,()->{set("optHud",1-val("optHud"));refresh();run();});
                button(row,"Modo rápido",val("optFast")==1,()->{set("optFast",1-val("optFast"));applyColor();refresh();run();});
                body.addView(text("Dados ao vivo mostra resolução, FPS e fila de vídeo quando disponíveis. A fila não mede o atraso total.\n\nModo rápido desativa filtros e permite descartar mais quadros atrasados. Reabra a tela de direção para aplicar o descarte.",14,white));
                LinearLayout nav=box(0);body.addView(nav);button(nav,val("optLegacy")==1?"Barra compacta":"Todas as funções",false,()->{set("optLegacy",1-val("optLegacy"));refresh();run();});
                button(nav,"Diagnóstico",false,()->{d.dismiss();if(probe!=null){probe.setVisibility(VISIBLE);probe.start();}});
                LinearLayout resetRow=box(0);body.addView(resetRow);button(resetRow,"Restaurar tudo",false,()->{reset();run();});
            }
        }};
        render.run();d.setContentView(panel);d.setOnDismissListener(v->{if(enabled)requestFocus();});
        d.show();Window w=d.getWindow();w.setGravity(Gravity.RIGHT);w.setDimAmount(.1f);
        w.setLayout(Math.min(dp(402),((View)getParent()).getWidth()),-1);
    }
}
