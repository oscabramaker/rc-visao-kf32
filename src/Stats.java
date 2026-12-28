package rc;
import java.util.Locale;
final class Stats {
    int n;
    double low=Double.POSITIVE_INFINITY,high=Double.NEGATIVE_INFINITY,sum;
    void add(double x){
        if(Double.isNaN(x)||Double.isInfinite(x))return;
        low=Math.min(low,x);high=Math.max(high,x);sum+=x;n++;
    }
    String line(String title,String unit){
        return title+": "+(n==0?"indisponível":String.format(Locale.US,"%.1f / %.1f / %.1f %s (%d)",low,sum/n,high,unit,n))+"\n";
    }
    static String gateway(int raw){
        int a=raw&255,b=(raw>>>8)&255,c=(raw>>>16)&255,d=raw>>>24;
        if(a==192&&b==168||a==10||a==172&&b>=16&&b<=31)return a+"."+b+"."+c+"."+d;
        return "indisponível";
    }
    static String network(String s){
        if(s==null||s.length()==0||s.contains("<unknown")||s.equals("0x"))return "oculto pelo Android";
        return s.replace("\"","").toLowerCase(Locale.US).startsWith("rccar_")?"rccar_…":"outro Wi-Fi";
    }
}
