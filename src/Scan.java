package rc;
final class Scan {
    // Each frame is 400 x 300 ARGB. The central crop is 240 x 180.
    static void convert(int[] pixels,byte[] dst,boolean center){
        int k=0;
        for(int y=0;y<300;y++){
            int row=(center?60+y*180/300:y)*400;
            for(int x=0;x<300;x++){
                int color=pixels[row+(center?80+x*240/300:x*400/300)];
                dst[k++]=(byte)(color>>16);dst[k++]=(byte)(color>>8);dst[k++]=(byte)color;
            }
        }
    }
    static void restore(float[] box){for(int k=0;k<4;k++)box[k]=.2f+box[k]*.6f;}
    static float overlap(float[] a,float[] b){
        float area=Math.max(0,Math.min(a[2],b[2])-Math.max(a[0],b[0]))*
                   Math.max(0,Math.min(a[3],b[3])-Math.max(a[1],b[1]));
        return area/Math.max(.00001f,(a[2]-a[0])*(a[3]-a[1])+(b[2]-b[0])*(b[3]-b[1])-area);
    }
    static int[] size(int w,int h,int x,int y,int mode,int zoom,int width,int height){
        float ratio=mode==1?4f/3:mode==2?16f/9:mode==3?(float)x/y:w>0&&h>0?(float)w/h:4f/3;
        return new int[]{Math.round(Math.min(x,y*ratio)*zoom*width/10000f),Math.round(Math.min(y,x/ratio)*zoom*height/10000f)};
    }
}
