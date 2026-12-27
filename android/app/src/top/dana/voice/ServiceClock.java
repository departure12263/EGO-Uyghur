package top.dana.voice;
import java.net.HttpURLConnection;

/**
 * A stopped emulator may resume several hours behind. Never modify the system
 * clock or accept an old forecast solely on the authority of its own server.
 */
final class ServiceClock {
    static final ServiceClock LIVE=new ServiceClock();
    static final long MIN_SHIFT=300000L, MAX_SHIFT=172800000L, TTL=900000L, AGREEMENT=120000L;
    static final class Sample {
        final long server,device,elapsed;
        Sample(long utc,long local,long when){server=utc;device=local;elapsed=when;}
        boolean usable(long time,long mono){
            long spent=mono-elapsed;
            return spent>=0&&spent<=TTL&&Math.abs(time-device-spent)<30000L;
        }
        long lookUp(long mono){return server+(mono-elapsed);}
    }
    Sample api,forecast;
    static long mono(){return System.nanoTime()/1000000L;}
    static long now(){return LIVE.authoritative(System.currentTimeMillis(),mono());}
    static boolean adjusted(){return Math.abs(now()-System.currentTimeMillis())>=MIN_SHIFT;}
    static void observe(HttpURLConnection c){
        if(!"https".equals(c.getURL().getProtocol()))return;
        String name=c.getURL().getHost();
        if(!"api.deepseek.com".equals(name)&&!"api.open-meteo.com".equals(name))return;
        long time=c.getDate();
        int age=c.getHeaderFieldInt("Age",0);
        if(age<0||age>90||time<=0)return;
        LIVE.record("api.deepseek.com".equals(name),time+age*1000L,System.currentTimeMillis(),mono());
    }
    synchronized void record(boolean balance,long server,long device,long elapsed){
        if(server<=0||Math.abs(server-device)>MAX_SHIFT)return;
        Sample sample=new Sample(server,device,elapsed);
        if(balance)api=sample;else forecast=sample;
    }
    synchronized boolean needSecondSource(long wall,long t){
        return forecast!=null&&forecast.usable(wall,t)&&Math.abs(forecast.lookUp(t)-wall)>=MIN_SHIFT
            &&(api==null||!api.usable(wall,t));
    }
    synchronized long authoritative(long wall,long t){
        if(api==null||forecast==null||!api.usable(wall,t)||!forecast.usable(wall,t))return wall;
        long a=api.lookUp(t),b=forecast.lookUp(t);
        if(Math.abs(a-b)>AGREEMENT||Math.abs(a-wall)<MIN_SHIFT)return wall;
        return a;
    }
}
