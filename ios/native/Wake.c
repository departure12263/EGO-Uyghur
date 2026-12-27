/* Portable version of Android Wake.java's local phrase detector. */
#include "Wake.h"
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

enum { N=512, B=26, C=13, MAX_FRAME=210, MAX_BLOCK=1200 };
static const double pi=3.14159265358979323846;
typedef float Frame[2*C];

static void fft(double *a,double *b) {
    /* Reverse the indices on the real-valued input. b starts at zero. */
    for (int i=1,j=0;i<N;i++) {
        int m=N/2;
        while (j&m) { j^=m; m>>=1; }
        j^=m;
        if (i<j) { double t=a[i]; a[i]=a[j]; a[j]=t; }
    }
    for (int d=1;d<N;d*=2) {
        double r=cos(pi/d),s=-sin(pi/d);
        for (int i=0;i<N;i+=2*d) {
            double u=1,v=0;
            for (int j=i;j<i+d;j++) {
                int k=j+d;
                double x=a[k]*u-b[k]*v,y=a[k]*v+b[k]*u;
                a[k]=a[j]-x; b[k]=b[j]-y; a[j]+=x; b[j]+=y;
                double w=u*r-v*s; v=u*s+v*r; u=w;
            }
        }
    }
}
static int features(const short *pcm,int size,Frame *f) {
    int n=size/160;
    if (n<34 || n>MAX_BLOCK) return 0;
    double e[MAX_BLOCK],peak=0;
    for (int i=0;i<n;i++) {
        double sum=0;
        for (int j=0;j<160;j++) {
            double x=pcm[160*i+j]; sum+=x*x;
        }
        e[i]=sqrt(sum/160);
        if (e[i]>peak) peak=e[i];
    }
    int l=0,r=n;
    while (l<r && e[l]<peak*.055) l++;
    while (l<r && e[r-1]<peak*.055) r--;
    if (r-l<34 || r-l>290 || peak<70) return 0;
    int start=(l>3?l-3:0)*160;
    int len=((r+3<n?r+3:n)*160-start-400)/240+1;
    if (len<=0 || len>MAX_FRAME) return 0;
    double h[400],bin[221],weight[C][B],mean[C]={0};
    for (int i=0;i<400;i++) h[i]=.54-.46*cos(2*pi*i/399);
    for (int i=4;i<=220;i++) bin[i]=(B+1)*log((700+16000.*i/N)/800)/log(7600./800);
    for (int k=0;k<C;k++) {
        for (int j=0;j<B;j++) weight[k][j]=cos(pi*(k+1)*(j+.5)/B);
    }
    for (int i=0;i<len;i++) {
        double a[N]={0},b[N]={0},mel[B]={0};
        for (int j=0;j<400;j++) {
            int k=start+240*i+j;
            a[j]=(pcm[k]-.97*pcm[k?k-1:0])*h[j];
        }
        fft(a,b);
        for (int j=4;j<=220;j++) {
            int m=(int)bin[j];
            double w=bin[j]-m,power=a[j]*a[j]+b[j]*b[j];
            if (m>=1 && m<=B) mel[m-1]+=power*(1-w);
            if (m>=0 && m<B) mel[m]+=power*w;
        }
        for (int j=0;j<B;j++) mel[j]=log(mel[j]+peak*peak*.0008);
        for (int k=0;k<C;k++) {
            double v=0;
            for (int j=0;j<B;j++) v+=weight[k][j]*mel[j];
            f[i][k]=(float)(v*sqrt(k+1)); mean[k]+=f[i][k]/len;
        }
    }
    for (int i=0;i<len;i++) for (int k=0;k<C;k++) f[i][k]-=.85*mean[k];
    for (int i=0;i<len;i++) {
        for (int k=0;k<C;k++) f[i][k+C]=(f[i+2<len?i+2:len-1][k]-f[i>=2?i-2:0][k])*.42f;
    }
    for (int i=0;i<len;i++) {
        double norm=0;
        for (int k=0;k<2*C;k++) norm+=f[i][k]*f[i][k];
        double scale=sqrt(norm+1);
        for (int k=0;k<2*C;k++) f[i][k]/=scale;
    }
    return len;
}

static double distance(Frame *x,int m,Frame *y,int n) {
    if (m>2*n || n>2*m) return 2;
    double row[2][MAX_FRAME+1];
    for (int j=0;j<=n;j++) row[0][j]=j?1e5:0;
    for (int i=1;i<=m;i++) {
        double *prev=row[(i-1)&1],*cur=row[i&1];
        cur[0]=1e5;
        for (int j=1;j<=n;j++) {
            double delta=(double)i/m-(double)j/n;
            if (delta<-.28 || delta>.28) { cur[j]=1e5; continue; }
            double d=1;
            for (int k=0;k<2*C;k++) d-=x[i-1][k]*y[j-1][k];
            double diag=prev[j-1]+2*d;
            double other=(prev[j]<cur[j-1]?prev[j]:cur[j-1])+d+.085;
            cur[j]=diag<other?diag:other;
        }
    }
    double rate=log((double)m/n);
    return row[m&1][n]/(m+n)+.046*(rate<0?-rate:rate);
}
static uint32_t be32(const unsigned char *p) {
    return ((uint32_t)p[0]<<24)|((uint32_t)p[1]<<16)|(p[2]<<8)|p[3];
}
static int readLength(FILE *fp,int max) {
    unsigned char data[4];
    if (fread(data,1,4,fp)!=4) return 0;
    uint32_t n=be32(data);
    return n<=(uint32_t)max?(int)n:0;
}
static int compare(FILE *fp,Frame *f,int len,int sens) {
    int refs=readLength(fp,8);
    if (refs<3) return 0;
    double best=2,second=2;
    for (int i=0;i<refs;i++) {
        int n=readLength(fp,MAX_FRAME);
        if (n<10) return 0;
        Frame ref[MAX_FRAME];
        for (int j=0;j<n;j++) {
            unsigned char row[2*C*4];
            if (fread(row,1,sizeof row,fp)!=sizeof row) return 0;
            double norm=0;
            for (int k=0;k<2*C;k++) {
                uint32_t bits=be32(row+4*k);
                memcpy(&ref[j][k],&bits,4);
                norm+=ref[j][k]*ref[j][k];
            }
            if (!(norm>=0 && norm<1.01)) return 0;
        }
        double d=distance(f,len,ref,n);
        if (d<best) { second=best; best=d; }
        else if (d<second) second=d;
    }
    return .75*best+.25*second<=.53+(sens-1)*.053;
}
int ego_wake(const short *pcm,int n,const char *path,int sensitivity) {
    if (!pcm || n<=0 || !path || sensitivity<0 || sensitivity>2) return 0;
    Frame f[MAX_FRAME];
    int len=features(pcm,n,f);
    if (!len) return 0;
    FILE *fp=fopen(path,"rb");
    if (!fp) return 0;
    int match=compare(fp,f,len,sensitivity);
    fclose(fp);
    return match;
}
