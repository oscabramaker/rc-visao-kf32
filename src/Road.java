package rc;

final class Road {
    static final int N=300;
    static int gray(byte[] rgb,int x,int y){
        int k=3*(y*N+x);
        return ((rgb[k]&255)+2*(rgb[k+1]&255)+(rgb[k+2]&255))/4;
    }
    static int row(int i){return 267-i*17;}
    static int[] line(byte[] rgb,boolean light){
        int[] pts=new int[8];
        int prev=150,count=0;
        for(int i=0;i<pts.length;i++){
            int y=row(i),best=-1,where=-1;
            for(int x=18;x<282;x+=2){
                int center=0,l=0,r=0;
                for(int j=-2;j<=2;j+=2){
                    center+=gray(rgb,x,y+j);
                    l+=gray(rgb,x-17,y+j);
                    r+=gray(rgb,x+17,y+j);
                }
                int contrast=(light?center-Math.max(l,r):Math.min(l,r)-center)/3;
                int dist=Math.abs(prev-x);
                if(contrast<40||count>0&&dist>39)continue;
                int score=contrast*3-dist;
                if(score>best){best=score;where=x;}
            }
            if(where>=0){prev=where;count++;}
            pts[i]=where;
        }
        return count>=5&& (pts[0]>=0||pts[1]>=0)?pts:null;
    }
    static int direction(int[] pts){
        if(pts==null)return 0;
        int sum=0,n=0;
        for(int i=2;i<pts.length;i++)if(pts[i]>=0){sum+=pts[i];n++;}
        return n==0?0:sum/n-150;
    }
    static int activity(byte[] rgb){
        int max=0;
        for(int sector=0;sector<3;sector++){
            int hits=0;
            for(int y=195;y<270;y+=3){
                for(int x=99+34*sector;x<133+34*sector;x+=2){
                    int v=gray(rgb,x,y);
                    if(Math.abs(v-gray(rgb,x+3,y))>50||Math.abs(v-gray(rgb,x,y+3))>50)hits++;
                }
            }
            max=Math.max(max,hits);
        }
        return max;
    }
    static boolean inPath(float[] b){
        return b[2]>.60f && b[0]<.94f && b[1]<.63f && b[3]>.37f;
    }
    static void convert(byte[] raw,byte[] rgb){
        for(int y=0;y<N;y++){
            int src=(N-1-y)*N*4,dst=y*N*3;
            for(int x=0;x<N;x++){
                rgb[dst++]=raw[src++];rgb[dst++]=raw[src++];rgb[dst++]=raw[src++];src++;
            }
        }
    }
}
