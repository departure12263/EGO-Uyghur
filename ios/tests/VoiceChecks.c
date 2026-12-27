/* Offline host round trip. Use only bundled models and generated PCM.
   Compile using C11 and link to ONNX Runtime, then pass the model directory. */
#include "../native/Voice.h"
#include <stdio.h>
#include <string.h>
#include <stdlib.h>

int main(int argc, char **argv) {
    if (argc!=2) return 1;
    int count=-1;
    const char *root=argv[1];
    if (ego_speak(root,"",0,100,&count) || count) return 2;
    if (ego_speak(root,"https://example.test/123",0,100,&count) || count) return 3;
    const short silent[32000]={0};
    char *blank=ego_listen(root,silent,32000);
    if (!blank || blank[0]) return 4;
    free(blank);
    const char *test[]={"سالام ئېگو. سىزگە قانداق ياردەم قىلاي؟","ئەتە 08:30 دە مېنى ئويغات. ھاۋا ٢٥°C."};
    for (int i=0;i<2;i++) {
        short *pcm=ego_speak(root,test[i],i,100,&count);
        if (!pcm || count<3200) return 5;
        int peak=0;
        for (int k=0;k<count;k++) if (abs(pcm[k])>peak) peak=abs(pcm[k]);
        if (peak<1200 || peak>30000) return 6;
        char *text=ego_listen(root,pcm,count);
        if (!text || !text[0]) return 7;
        printf("%s PCM samples=%d peak=%d ASR=%s\n",i?"warm":"clear",count,peak,text);
        free(text); free(pcm);
    }
    ego_unload();
    ego_unload();
    return 0;
}
