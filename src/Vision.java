package rc;
import android.graphics.*;
import android.view.*;
import android.os.SystemClock;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;


final class Vision extends View {
    static class Result{
        final float[][][] boxes=new float[1][10][4];
        final float[][] classes=new float[1][10],scores=new float[1][10];
        final float[] count=new float[1];
        int[] line;
        int edges;
        long time;
        boolean failed; String error;
    }
    final Lens owner;
    private TextureView texture(View view){
        if(view instanceof TextureView)return (TextureView)view;
        if(view instanceof ViewGroup){
            ViewGroup g=(ViewGroup)view;
            for(int i=0;i<g.getChildCount();i++){
                TextureView t=texture(g.getChildAt(i));if(t!=null)return t;
            }
        }
        return null;
    }
    private Bitmap frame;
    private final int[] pixels=new int[400*300];
    private final byte[] rgb=new byte[270000],detail=new byte[270000];
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final ExecutorService work=Executors.newSingleThreadExecutor();
    final AtomicBoolean busy=new AtomicBoolean();
    volatile int flags;
    volatile boolean closed;
    int streak,tick,frames; long processingMs;

    Detector detector;
    Result result;
    String state="Aguardando vídeo";
    final int turquoise=0xff60ffcb,amber=0xffffcb67,red=0xffff6960;
    Vision(Lens lens){super(lens.getContext());owner=lens;setWillNotDraw(false);}
    void end(){
        closed=true;flags=0;removeCallbacks(pump);
        work.execute(()->{if(detector!=null)detector.close();});work.shutdown();
    }
    final Runnable pump=new Runnable(){
        public void run(){
            if(closed||(flags&7)==0)return;
            postDelayed(this,owner.val("optFast")==1?380:220);
            if(!isShown()||!owner.hasWindowFocus()||busy.get())return;
            try{
                TextureView target=texture(owner.video);
                if(target==null||!target.isAvailable()){state="Sem prévia disponível";result=null;invalidate();return;}
                if(!Boolean.TRUE.equals(owner.call(owner.video,"isPlaying"))){state="Aguardando vídeo";result=null;invalidate();return;}
                if(frame==null)frame=Bitmap.createBitmap(400,300,Bitmap.Config.ARGB_8888);
                if(target.getBitmap(frame)==null){state="Sem quadro";invalidate();return;}
                frame.getPixels(pixels,0,400,0,0,400,300);
                final long now=SystemClock.elapsedRealtime();
                final int mode=flags;
                final boolean center=owner.val("optFast")==0&&owner.val("optDetail")==1&&++tick%3==0;
                busy.set(true);
                work.execute(()->analyze(mode,now,center));
            }catch(Exception e){busy.set(false);state="Falha de captura • "+e.getClass().getSimpleName();invalidate();}
        }
    };
    void analyze(int mode,long now,boolean center){
        try{
            Result r=new Result();r.time=now;
            Scan.convert(pixels,rgb,false);
            if((mode&4)!=0)r.line=Road.line(rgb,(mode&16)!=0);
            if((mode&2)!=0)r.edges=Road.activity(rgb);
            if((mode&3)!=0){
                try{
                    if(detector==null)detector=new Detector(getContext().getApplicationContext());
                    detector.find(rgb,r);
                    if(center){
                        Scan.convert(pixels,detail,true);
                        Result crop=new Result();detector.find(detail,crop);
                        for(int i=0;i<Math.min(10,(int)crop.count[0]);i++){
                            float score=crop.scores[0][i];
                            if(score<.42f)continue;
                            float[] b=crop.boxes[0][i];
                            Scan.restore(b);
                            int j=0,total=Math.min(10,(int)r.count[0]);
                            for(;j<total;j++)if(Scan.overlap(b,r.boxes[0][j])>.32f)break;
                            if(j==total){
                                if(total<10)r.count[0]=total+1;
                                else{j=0;for(int k=1;k<10;k++)if(r.scores[0][k]<r.scores[0][j])j=k;}
                            }
                            if(score>r.scores[0][j]){
                                r.boxes[0][j]=b;r.classes[0][j]=crop.classes[0][i];r.scores[0][j]=score;
                            }
                        }
                    }
                }catch(Exception|LinkageError e){r.failed=true;r.error=e.getClass().getSimpleName();}
            }
            post(()->{
                if(closed||mode!=flags)return;
                if(result!=null&&now-result.time<600){
                    for(int i=0;i<10;i++){
                        if(r.scores[0][i]<.3f)continue;
                        for(int j=0;j<10;j++){
                            if(r.classes[0][i]!=result.classes[0][j]||Scan.overlap(r.boxes[0][i],result.boxes[0][j])<.48f)continue;
                            for(int k=0;k<4;k++)r.boxes[0][i][k]=.72f*r.boxes[0][i][k]+.28f*result.boxes[0][j][k];
                            r.scores[0][i]=Math.max(r.scores[0][i],result.scores[0][j]*.86f);break;
                        }
                    }
                }
                frames++;processingMs=SystemClock.elapsedRealtime()-r.time;result=r;state="Aguardando quadro";streak=r.edges>52?Math.min(4,streak+1):0;invalidate();
            });
        }finally{busy.set(false);}
    }
    String summary(){
        if((flags&7)==0)return "IA desligada";
        return "Análises "+frames+" • última "+processingMs+" ms • "+(result==null?state:result.failed?result.error:"modelo ativo");
    }
    void update(){
        int mask=owner.val("optObjects")+2*owner.val("optObstacle")+4*owner.val("optLine")+8*owner.val("optPark")+16*owner.val("optLight");
        if(mask!=flags){
            flags=mask;result=null;streak=0;removeCallbacks(pump);
            if((mask&7)!=0)post(pump);
        }
        invalidate();
    }
    int dp(int i){return owner.dp(i);}
    void stroke(Canvas c,float x,float y,float u,float v,int color){
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(color);c.drawLine(x,y,u,v,paint);
    }
    void tag(Canvas c,String text,float x,float y,int color){
        paint.setTextSize(dp(12));paint.setTypeface(Typeface.DEFAULT_BOLD);paint.setStyle(Paint.Style.FILL);
        float w=paint.measureText(text)+dp(16);
        x=Math.max(0,Math.min(x,getWidth()-w));y=Math.max(dp(23),Math.min(y,getHeight()-dp(2)));
        paint.setColor(0xdf09161e);c.drawRoundRect(new RectF(x,y-dp(23),x+w,y),dp(7),dp(7),paint);
        paint.setColor(color);c.drawText(text,x+dp(8),y-dp(7),paint);
    }
    protected void onDraw(Canvas c){
        View v=owner.video;if(v==null)return;
        TextureView tv=texture(v);float x=v.getX(),y=v.getY(),w=v.getWidth(),h=v.getHeight();if(tv!=null){int[] a=new int[2],b=new int[2];tv.getLocationInWindow(a);getLocationInWindow(b);x=a[0]-b[0];y=a[1]-b[1];w=tv.getWidth();h=tv.getHeight();}
        if(w<1||h<1)return;
        if((flags&8)!=0){
            int[] colors={turquoise,amber,red};
            for(int i=0;i<3;i++){
                float a=.14f+.068f*i,b=a+.068f,p=.54f+.128f*i,q=p+.128f;
                for(int side:new int[]{-1,1}){
                    stroke(c,x+w*(.5f+side*a),y+h*p,x+w*(.5f+side*b),y+h*q,colors[i]);
                    stroke(c,x+w*(.5f+side*b),y+h*q,x+w*(.5f+side*(b-.047f)),y+h*q,colors[i]);
                }
            }
        }
        if((flags&7)==0)return;
        Result r=result;
        float center=getWidth()/2f,top=dp(78);
        if(r==null||SystemClock.elapsedRealtime()-r.time>1200){
            tag(c,"IA • "+state,center-dp(82),top,amber);return;
        }
        boolean obstacle=false;int shown=0;
        for(int i=0;i<Math.min(10,(int)r.count[0]);i++){
            float score=r.scores[0][i];if(score<owner.val("confidence")/100f)continue;
            float[] b=r.boxes[0][i];int k=(int)r.classes[0][i];
            if(k<0||k>=Detector.names.length||"?".equals(Detector.names[k]))continue;
            boolean path=(flags&2)!=0&&Road.inPath(b);obstacle|=path;
            if((flags&1)==0&&!path||shown>=5)continue;
            shown++;
            float l=x+b[1]*w,t=y+b[0]*h;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(2));paint.setColor(path?red:turquoise);
            c.drawRect(l,t,x+b[3]*w,y+b[2]*h,paint);
            String name=k>=0&&k<Detector.names.length?Detector.names[k]:"Objeto";
            tag(c,name+" "+Math.round(score*100)+"%",l,t,path?red:turquoise);
        }
        String status=r.failed?"IA • "+r.error:obstacle?"Objeto no centro":(flags&2)!=0&&streak>=3?"Confira o piso":"IA  •  "+shown+"    "+processingMs+" ms";
        if((flags&4)!=0){
            int dir=Road.direction(r.line);
            status+="   /   "+(r.line==null?"Sem linha":dir < -16?"← Esquerda":dir>16?"Direita →":"Em frente");
            if(r.line!=null){
                int prev=-1;
                for(int i=0;i<r.line.length;i++)if(r.line[i]>=0){
                    if(prev>=0)stroke(c,x+w*r.line[prev]/300f,y+h*Road.row(prev)/300f,x+w*r.line[i]/300f,y+h*Road.row(i)/300f,0xff59dfff);
                    prev=i;
                }
            }
        }
        paint.setTextSize(dp(12));paint.setTypeface(Typeface.DEFAULT_BOLD);
        tag(c,status,center-paint.measureText(status)/2-dp(8),top,obstacle?red:r.failed||streak>=3?amber:turquoise);
    }
}
