package rc;
public class FrameTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        int[] full=Scan.size(640,480,2608,1220,0,100,100,100);
        check(full[0]==1627&&full[1]==1220);
        int[] wide=Scan.size(640,480,2608,1220,3,100,100,100);
        check(wide[0]==2608&&wide[1]==1220);
        int[] custom=Scan.size(640,480,2608,1220,0,100,80,120);
        check(custom[0]==1301&&custom[1]==1464);
        int[] p=new int[400*300];p[0]=0xff112233;p[60*400+80]=0xffabcdef;
        byte[] out=new byte[270000];Scan.convert(p,out,false);
        check(out[0]==17&&out[1]==34&&out[2]==51);
        Scan.convert(p,out,true);check((out[0]&255)==171&&(out[2]&255)==239);
        float[] box={0,0,1,1};Scan.restore(box);
        check(Scan.overlap(box,new float[]{.2f,.2f,.8f,.8f})>.99f);
        check(Scan.overlap(box,new float[]{0,0,.1f,.1f})==0);
        System.out.println("OK: full frame, panorama, independent axes, RGB, crop, overlap");
    }
}
