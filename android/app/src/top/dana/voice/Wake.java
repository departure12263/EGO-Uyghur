package top.dana.voice;
import java.io.*;
import java.util.*;

final class Wake {
    static final int N=512,B=26,C=13;
    static final double[] h=new double[400],bin=new double[257];
    static final double[][] cos=new double[C][B];
    static {
        for(int i=0;i<h.length;i++) h[i]=.54-.46*Math.cos(2*Math.PI*i/399);
        for(int i=0;i<bin.length;i++) bin[i]=(B+1)*Math.log((700+16000.*i/N)/800)/Math.log(7600./800);
        for(int i=0;i<C;i++) for(int j=0;j<B;j++) cos[i][j]=Math.cos(Math.PI*(i+1)*(j+.5)/B);
    }
    static void fft(double[] a,double[] b){
        for(int i=1,j=0;i<N;i++){
            int m=N/2;
            while((j&m)!=0){j^=m;m>>=1;}
            j^=m;
            if(i<j){double v=a[i];a[i]=a[j];a[j]=v;}
        }
        for(int d=1;d<N;d*=2){
            double r=Math.cos(Math.PI/d),s=-Math.sin(Math.PI/d);
            for(int i=0;i<N;i+=2*d){
                double u=1,v=0;
                for(int j=i;j<i+d;j++){
                    int k=j+d;
                    double x=a[k]*u-b[k]*v,y=a[k]*v+b[k]*u;
                    a[k]=a[j]-x;b[k]=b[j]-y;a[j]+=x;b[j]+=y;
                    double w=u*r-v*s; v=u*s+v*r;u=w;
                }
            }
        }
    }
    static double rms(short[] p,int i,int count){
        double q=0;
        for(int j=i;j<i+count;j++)q+=(double)p[j]*p[j];
        return Math.sqrt(q/count);
    }
    static float[][] features(short[] p){
        int n=p.length/160;
        double[] e=new double[n];
        double peak=0;
        for(int i=0;i<n;i++)peak=Math.max(peak,e[i]=rms(p,160*i,160));
        int l=0,r=n;
        while(l<r && e[l]<peak*.055)l++;
        while(l<r && e[r-1]<peak*.055)r--;
        if(r-l<34||r-l>290||peak<70)return null;
        int start=Math.max(0,l-3)*160;
        int len=(Math.min(n,r+3)*160-start-400)/240+1;
        double[] a=new double[N],b=new double[N],mel=new double[B],mean=new double[C];
        float[][] f=new float[len][C*2];
        for(int i=0;i<len;i++){
            Arrays.fill(a,0);Arrays.fill(b,0);Arrays.fill(mel,0);
            for(int j=0;j<400;j++){
                int k=start+240*i+j;
                a[j]=(p[k]-.97*p[Math.max(0,k-1)])*h[j];
            }
            fft(a,b);
            for(int j=4;j<=220;j++){
                int m=(int)bin[j];double w=bin[j]-m,pow=a[j]*a[j]+b[j]*b[j];
                if(m>=1&&m<=B)mel[m-1]+=pow*(1-w);
                if(m>=0&&m<B)mel[m]+=pow*w;
            }
            for(int j=0;j<B;j++)mel[j]=Math.log(mel[j]+peak*peak*.0008);
            for(int k=0;k<C;k++){
                double v=0;for(int j=0;j<B;j++)v+=cos[k][j]*mel[j];
                f[i][k]=(float)(v*Math.sqrt(k+1));mean[k]+=f[i][k]/len;
            }
        }
        for(float[] row:f)for(int k=0;k<C;k++)row[k]-=.85*mean[k];
        for(int i=0;i<len;i++){
            for(int k=0;k<C;k++)f[i][k+C]=(f[Math.min(i+2,len-1)][k]-f[Math.max(i-2,0)][k])*.42f;
        }
        for(float[] row:f){
            double norm=0;for(float v:row)norm+=v*v;
            for(int k=0;k<row.length;k++)row[k]/=Math.sqrt(norm+1);
        }
        return f;
    }
    static double distance(float[][] x,float[][] y){
        if(x==null||y==null)return 2;
        int m=x.length,n=y.length;
        if(Math.max(m,n)>2.0*Math.min(m,n))return 2;
        double[] prev=new double[n+1],cur=new double[n+1];
        Arrays.fill(prev,1e5);prev[0]=0;
        for(int i=1;i<=m;i++){
            Arrays.fill(cur,1e5);
            for(int j=1;j<=n;j++){
                if(Math.abs(i/(double)m-j/(double)n)>.28)continue;
                double d=1;
                for(int k=0;k<2*C;k++)d-=x[i-1][k]*y[j-1][k];
                cur[j]=Math.min(prev[j-1]+2*d,Math.min(prev[j],cur[j-1])+d+.085);
            }
            double[] temp=prev;prev=cur;cur=temp;
        }
        return prev[n]/(m+n)+.046*Math.abs(Math.log(m/(double)n));
    }
    static double score(float[][] x,List<float[][]> refs){
        double best=2,second=2;
        for(float[][] ref:refs){
            double d=distance(x,ref);
            if(d<best){second=best;best=d;}else if(d<second)second=d;
        }
        return .75*best+.25*second;
    }
    static void save(OutputStream os,List<float[][]> refs)throws IOException{
        try(DataOutputStream out=new DataOutputStream(os)){
            out.writeInt(refs.size());
            for(float[][] f:refs){
                out.writeInt(f.length);
                for(float[] row:f)for(float v:row)out.writeFloat(v);
            }
        }
    }
    static List<float[][]> read(InputStream is)throws IOException{
        try(DataInputStream in=new DataInputStream(is)){
            List<float[][]> list=new ArrayList<>();
            int n=in.readInt();if(n<3||n>8)throw new IOException();
            while(n-->0){
                int m=in.readInt();if(m<10||m>210)throw new IOException();
                float[][] f=new float[m][C*2];
                for(float[] row:f)for(int k=0;k<row.length;k++)row[k]=in.readFloat();
                list.add(f);
            }
            return list;
        }
    }
}
