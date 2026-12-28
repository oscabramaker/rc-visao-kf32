package rc;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;

public final class Home extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int mint=0xff82f3c9,night=0xff09171e,snow=0xffedfaf7;
    public Home(Context c, AttributeSet attrs){super(c,attrs);}
    void shape(Canvas c,int color,float... points){
        Path path=new Path();path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);
        path.close();p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(path,p);
    }
    void type(Canvas c,String label,float x,float y,float size,int color,boolean strong){
        p.setStyle(Paint.Style.FILL);p.setColor(color);
        p.setTypeface(Typeface.create(strong?"sans-serif-black":"sans-serif",strong?1:0));
        p.setTextSize(size);c.drawText(label,x,y,p);
    }
    void wheel(Canvas c,int x,int y){
        p.setColor(night);c.drawCircle(x,y,47,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6);p.setColor(0xff3e6269);c.drawCircle(x,y,36,p);
        p.setColor(mint);p.setStrokeWidth(3);c.drawCircle(x,y,22,p);
        for(int i=0;i<8;i++){c.save();c.rotate(i*45,x,y);c.drawLine(x+7,y,x+19,y,p);c.restore();}
        p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,6,p);
    }
    protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();
        c.drawColor(night);
        float s=Math.min(w/800f,h/370f);
        c.save();c.translate(w*.735f,h*.43f);c.scale(s,s);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.4f);
        for(int i=0;i<12;i++){p.setColor(0xff18343b);c.drawCircle(0,0,90+17*i,p);}
        p.setColor(0xff428174);p.setStrokeWidth(2);c.drawLine(-200,0,200,0,p);c.drawLine(0,-144,0,145,p);
        c.rotate(-7);
        shape(c,0xff28515a,-167,35,-148,-11,-76,-13,-67,-58,62,-58,93,-10,148,1,166,48,119,57,-139,57);
        shape(c,mint,-160,15,-148,-18,-75,-18,-65,-64,58,-64,90,-17,152,-5,163,30,99,24,68,44,-62,44,-94,12);
        shape(c,night,-54,-54,-10,-54,-10,-19,-59,-19);
        shape(c,night,0,-54,51,-54,73,-18,0,-18);
        shape(c,0xff407c74,-53,5,68,5,57,11,-53,11);
        shape(c,0xffffb96f,134,1,154,4,157,15,134,13);
        shape(c,0xff579d91,-43,-81,27,-81,27,-64,-43,-64);
        shape(c,snow,24,-83,39,-83,39,-65,24,-65);
        wheel(c,-106,51);wheel(c,106,51);c.restore();
        c.save();c.translate(w*.065f,h*.16f);c.scale(s,s);
        type(c,"KF32     /     FPV      •      03",0,0,14,mint,true);
        type(c,"RC VISÃO",-3,73,57,snow,true);
        type(c,"Conecte o celular ao Wi-Fi do carrinho.",0,114,16,snow,false);
        type(c,"Mantenha a conexão mesmo sem internet.",0,139,15,0xffa2bec3,false);
        c.restore();
    }
}
