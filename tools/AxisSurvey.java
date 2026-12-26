import dev.deepwell.world.Landform;
import java.util.HashSet;

/** Standalone terrain comparison. Compile against either v2.2.0-beta.3
 * or the single-shaft generator, using Noise, Stratum and Landform. */
public class AxisSurvey {
    public static void main(String[] args) {
        int probes=0, offCentre=0, open=0, min=50, max=0, missing=0;
        for(int seed=-128;seed<128;seed++){
            Landform land=new Landform(seed);
            var axes=new HashSet<Landform.Axis>();
            var centre=land.axis(0,0);
            axes.add(centre);
            if(!shaft(land,centre))missing++;
            for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++){
                if(i==0 && j==0)continue;
                probes++;
                var axis=land.axis(176*i,176*j);
                axes.add(axis);
                if(Math.hypot(centre.x()-axis.x(),centre.z()-axis.z())>80){
                    offCentre++;
                    if(shaft(land,axis))open++;
                }
            }
            min=Math.min(min,axes.size());max=Math.max(max,axes.size());
        }
        System.out.printf("{\"seeds\":256,\"probes\":%d,\"otherAxes\":%d,\"openOtherAxes\":%d,"
            +"\"axesPerSeedMin\":%d,\"axesPerSeedMax\":%d,\"missingPrimary\":%d}%n",
            probes,offCentre,open,min,max,missing);
    }
    private static boolean shaft(Landform land,Landform.Axis axis){
        var c=land.column(axis.x(),axis.z());
        if(c.radius>=2)return false;
        for(int y:new int[]{227,161,76,-60,-151,-236,-333})
            if(c.rock(y) || c.wet(y))return false;
        return true;
    }
}
