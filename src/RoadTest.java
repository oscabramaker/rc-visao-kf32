package rc;
import java.util.Arrays;
public class RoadTest {
    static void check(boolean ok){if(!ok)throw new AssertionError();}
    public static void main(String[] args){
        byte[] frame=new byte[270000];
        check(Road.line(frame,true)==null && Road.activity(frame)==0);
        for(int x:new int[]{95,150,205})for(boolean light:new boolean[]{true,false}){
            Arrays.fill(frame,light?(byte)0:(byte)255);
            for(int y=0;y<300;y++) Arrays.fill(frame,3*(y*300+x-6),3*(y*300+x+7),light?(byte)255:(byte)0);
            int[] path=Road.line(frame,light);
            check(path!=null&&Math.abs(Road.direction(path)-(x-150))<9);
            check(Road.line(frame,!light)==null);
        }
        check(Road.inPath(new float[]{.2f,.3f,.8f,.6f}));
        check(!Road.inPath(new float[]{.2f,.1f,.9f,.2f}));
        byte[] raw=new byte[360000];raw[299*300*4]=77;Road.convert(raw,frame);check(frame[0]==77);
        System.out.println("OK: contraste, 6 trajetorias, area central e orientacao.");
    }
}
