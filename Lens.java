package rc;
import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;

public class Lens extends TextView implements Runnable {
    SharedPreferences prefs;
    View video;
    int mode, zoom, width;
    String[] names={"Auto","4:3","16:9","Tela"};
    boolean configured;
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    public Lens(Context c, AttributeSet attrs){
        super(c,attrs);
        prefs=c.getSharedPreferences("lens",0);
        mode=prefs.getInt("mode",0);
        zoom=prefs.getInt("zoom",100);
        width=prefs.getInt("width",100);
        setTextColor(0xffa6ffe2);
        setTextSize(13);
        setGravity(Gravity.CENTER);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xe0102028);
        bg.setCornerRadius(dp(20));
        bg.setStroke(dp(1),0xff59d9b1);
        setBackground(bg);
        setOnClickListener(v->menu());
        setOnLongClickListener(v->{reset();return true;});
        label();
    }
    void label(){setText("Lente  "+names[mode]);}
    protected void onAttachedToWindow(){super.onAttachedToWindow();post(this);}
    protected void onDetachedFromWindow(){removeCallbacks(this);super.onDetachedFromWindow();}
    public void run(){
        if(getParent()==null)return;
        ViewGroup root=(ViewGroup)getParent();
        video=root.getChildAt(0);
        try{
            if(!configured){
                video.getClass().getMethod("setAspectRatio",int.class).invoke(video,3);
                configured=true;
            }
            int w=(Integer)video.getClass().getMethod("getmVideoWidth").invoke(video);
            int h=(Integer)video.getClass().getMethod("getmVideoHeight").invoke(video);
            int x=root.getWidth(),y=root.getHeight();
            if(x>0 && y>0){
                float screen=(float)x/y;
                float ratio=(mode==1?4f/3:mode==2?16f/9:mode==3||w<=0||h<=0?screen:(float)w/h)*width/100;
                int a=Math.round(Math.min(x,y*ratio)*zoom/100);
                int b=Math.round(Math.min(y,x/ratio)*zoom/100);
                ViewGroup.LayoutParams p=video.getLayoutParams();
                if(p.width!=a||p.height!=b){p.width=a;p.height=b;video.setLayoutParams(p);}
            }
        }catch(Exception e){setText("Sem ajuste");return;}
        postDelayed(this,750);
    }
    void save(){
        prefs.edit().putInt("mode",mode).putInt("zoom",zoom).putInt("width",width).apply();
        label();removeCallbacks(this);run();
    }
    void reset(){mode=0;zoom=width=100;save();}
    void menu(){
        Context c=getContext();
        LinearLayout box=new LinearLayout(c);
        box.setOrientation(1);
        box.setPadding(dp(16),dp(8),dp(16),dp(4));
        LinearLayout row=new LinearLayout(c);
        box.addView(row);
        for(int i=0;i<4;i++){
            final int index=i;
            Button button=new Button(c);
            button.setText(names[i]);button.setTextSize(13);
            button.setOnClickListener(v->{mode=index;save();});
            row.addView(button,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        slider(box,true);slider(box,false);
        ScrollView scroll=new ScrollView(c);scroll.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(c).setView(scroll)
            .setNeutralButton("Restaurar",(d,i)->reset()).setPositiveButton("Pronto",null).create();
        dialog.show();
        dialog.getWindow().setDimAmount(0.12f);
        dialog.getWindow().setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        dialog.getWindow().setLayout(Math.min(dp(365),((View)getParent()).getWidth()),-2);
    }
    void slider(LinearLayout box,boolean scale){
        TextView title=new TextView(getContext());box.addView(title);
        SeekBar bar=new SeekBar(getContext());box.addView(bar);
        int min=scale?60:50;
        bar.setMax((scale?200:180)-min);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
            public void onProgressChanged(SeekBar b,int value,boolean user){
                title.setText((scale?"Zoom   ":"Largura   ")+(min+value)+"%");
                if(user){if(scale)zoom=min+value;else width=min+value;save();}
            }
        });
        title.setText((scale?"Zoom   ":"Largura   ")+(scale?zoom:width)+"%");
        bar.setProgress((scale?zoom:width)-min);
    }
}

