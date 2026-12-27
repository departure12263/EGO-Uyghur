/* On a little-endian host, pass Android app/assets as the only argument.
   Uses the 18 bundled, synthesized little-endian PCM prompts. */
#include "../native/Wake.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static short src[96000],pcm[120000];
static int calls;
static void check(int ok,const char *name) {
    if (!ok) { fprintf(stderr,"Failed: %s\n",name); exit(1); }
    calls++;
}
int main(int argc,char **argv) {
    if (argc!=2) return 2;
    char path[1024],sound[1024];
    snprintf(path,sizeof path,"%s/ego.bin",argv[1]);
    check(!ego_wake(NULL,16000,path,1),"no buffer");
    check(!ego_wake(pcm,16000,path,1),"silence");
    check(!ego_wake(pcm,4,path,1),"short");
    const char *prompts[]={"sample","preview","network","unclear","account","funds","later","model","microphone"};
    unsigned random=67;
    for (int voice=0;voice<2;voice++) for (int p=0;p<9;p++) {
        snprintf(sound,sizeof sound,"%s/prompts/%s_%s.raw",argv[1],voice?"warm":"clear",prompts[p]);
        FILE *f=fopen(sound,"rb");
        if (!f) return 3;
        int n=(int)fread(src,sizeof(short),96000,f);
        fclose(f);
        check(ego_wake(src,n,path,1)==(p==0),sound);
        if (!p) {
            check(!ego_wake(src,n,NULL,1),"null template path");
            check(!ego_wake(src,n,"missing.bin",1),"missing template");
            check(!ego_wake(src,n,sound,1),"not a wake template");
            check(!ego_wake(src,n,path,3),"unsupported sensitivity");
        }
        for (int step=93;step<=107;step+=7) {
            /* Front and back padding, speed changes, gain and low noise.
               Crop longer negatives to 2 seconds to exercise the detector. */
            int m=(n*100)/step;
            if (m>32000) m=32000;
            memset(pcm,0,sizeof pcm);
            for (int j=0;j<m;j++) {
                random=1664525U*random+1013904223U;
                pcm[1600+j]=(short)(.66*src[j*step/100]+(int)(random%91)-45);
            }
            for (int sens=0;sens<3;sens++) check(ego_wake(pcm,m+3200,path,sens)==(p==0),sound);
        }
    }
    printf("Wake checks OK: %d\n",calls);
    return 0;
}
