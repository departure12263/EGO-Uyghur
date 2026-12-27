/* EGO's Uyghur ASR and speech engine. Same input normalization and CTC
   vocabulary as Speech.java. Only one inference session lives at a time. */
#include "Voice.h"
#include "onnxruntime_c_api.h"
#include <math.h>
#include <stdlib.h>
#include <stdint.h>
#include <string.h>
#include <stdio.h>

enum { ASR=1, CLEAR, WARM };
static const OrtApi *api;
static OrtEnv *env;
static OrtSession *session;
static OrtMemoryInfo *cpu;
static OrtAllocator *allocator;
static char *output;
static int active;
static uint32_t *offsets, *edges;
static int states, startNode;

static int failed(OrtStatus *s) {
    if (!s) return 0;
    api->ReleaseStatus(s);
    return 1;
}
static void releaseModel(void) {
    if (output) failed(api->AllocatorFree(allocator,output));
    if (session) api->ReleaseSession(session);
    output=NULL; session=NULL; active=0;
}
void ego_unload(void) {
    releaseModel();
    if (cpu) api->ReleaseMemoryInfo(cpu);
    if (env) api->ReleaseEnv(env);
    cpu=NULL; env=NULL; allocator=NULL; api=NULL;
    free(offsets); free(edges); offsets=edges=NULL; states=0;
}
static int openModel(const char *root, int which) {
    if (!root || !*root) return 0;
    if (which==active) return 1;
    releaseModel();
    char path[4096];
    const char *name=which==ASR?"listen":which==WARM?"warm":"clear";
    int len=snprintf(path,sizeof path,"%s/%s.onnx",root,name);
    if (len<=0 || (size_t)len>=sizeof path) return 0;
#ifdef _WIN32
    wchar_t loc[4096];
    if (mbstowcs(loc,path,4096)==(size_t)-1) return 0;
#else
    const char *loc=path;
#endif
    if (!api) api=OrtGetApiBase()->GetApi(ORT_API_VERSION);
    if (!api) return 0;
    OrtSessionOptions *opts=NULL;
    if ((!env && failed(api->CreateEnv(ORT_LOGGING_LEVEL_ERROR,"EGO",&env))) ||
        (!cpu && failed(api->CreateCpuMemoryInfo(OrtDeviceAllocator,OrtMemTypeDefault,&cpu))) ||
        (!allocator && failed(api->GetAllocatorWithDefaultOptions(&allocator))) ||
        failed(api->CreateSessionOptions(&opts)) ||
        failed(api->SetIntraOpNumThreads(opts,3)) ||
        failed(api->SetInterOpNumThreads(opts,1)) ||
        failed(api->DisableMemPattern(opts)) ||
        failed(api->DisableCpuMemArena(opts)) ||
        failed(api->SetSessionGraphOptimizationLevel(opts,ORT_ENABLE_BASIC)) ||
        failed(api->AddSessionConfigEntry(opts,"session.intra_op.allow_spinning","0")) ||
        failed(api->AddSessionConfigEntry(opts,"session.inter_op.allow_spinning","0")) ||
        failed(api->CreateSession(env,loc,opts,&session)) ||
        failed(api->SessionGetOutputName(session,0,allocator,&output))) {
        if (opts) api->ReleaseSessionOptions(opts);
        ego_unload(); return 0;
    }
    api->ReleaseSessionOptions(opts);
    active=which;
    return 1;
}
typedef struct {
    OrtValue *value;
    float *data;
    int64_t dims[3];
    size_t rank,count;
} Result;
static int run(const char **keys, OrtValue **input, int n, Result *r) {
    const char *outName=output;
    OrtTensorTypeAndShapeInfo *shape=NULL;
    ONNXTensorElementDataType type;
    int success=1;
    for (int i=0;i<n;i++) if (!input[i]) success=0;
    if (success) success=
        !failed(api->Run(session,NULL,keys,(const OrtValue *const*)input,n,&outName,1,&r->value)) &&
        !failed(api->GetTensorTypeAndShape(r->value,&shape)) &&
        !failed(api->GetTensorElementType(shape,&type)) &&
        type==ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT &&
        !failed(api->GetDimensionsCount(shape,&r->rank)) &&
        r->rank<=3 &&
        !failed(api->GetDimensions(shape,r->dims,r->rank)) &&
        !failed(api->GetTensorShapeElementCount(shape,&r->count)) &&
        !failed(api->GetTensorMutableData(r->value,(void **)&r->data));
    if (shape) api->ReleaseTensorTypeAndShapeInfo(shape);
    for (int i=0;i<n;i++) if (input[i]) api->ReleaseValue(input[i]);
    if (!success && r->value) api->ReleaseValue(r->value);
    return success;
}
static OrtValue *tensor(void *ptr,size_t bytes,int64_t *shape,int rank,ONNXTensorElementDataType type) {
    OrtValue *v=NULL;
    if (failed(api->CreateTensorWithDataAsOrtValue(cpu,ptr,bytes,shape,rank,type,&v))) return NULL;
    return v;
}

/* Big-endian lexicon used by the Android app. Unknown words remain legal.
   Ignore missing or malformed dictionaries and fall back to greedy CTC. */
static int read32(FILE *f,uint32_t *dest,int count) {
    unsigned char block[4096];
    while (count>0) {
        int n=count>1024?1024:count;
        if (fread(block,4,n,f)!=(size_t)n) return 0;
        for (int j=0;j<n;j++) {
            unsigned char *p=block+4*j;
            *dest++=((uint32_t)p[0]<<24)|((uint32_t)p[1]<<16)|(p[2]<<8)|p[3];
        }
        count-=n;
    }
    return 1;
}
static void loadWords(const char *root) {
    if (states) return;
    states=-1;
    char path[4096];
    int len=snprintf(path,sizeof path,"%s/words.bin",root);
    if (len<=0 || (size_t)len>=sizeof path) return;
    FILE *f=fopen(path,"rb");
    if (!f) return;
    uint32_t h[4], *a=NULL, *b=NULL;
    if (!read32(f,h,4) || h[0]!=0x45474f31 || h[2]<2 || h[2]>600000 ||
        h[1]>=h[2]-1 || !h[3] || h[3]>900000) goto end;
    a=malloc(h[2]*4); b=malloc(h[3]*4);
    if (!a || !b || !read32(f,a,h[2]) || !read32(f,b,h[3]) ||
        (a[h[2]-1]>>1)!=h[3]) goto end;
    for (uint32_t i=1;i<h[2];i++) if ((a[i]>>1)<(a[i-1]>>1)) goto end;
    for (uint32_t i=0;i<h[3];i++) if ((b[i]>>6)>=h[2]-1) goto end;
    states=(int)h[2]; startNode=(int)h[1];
    offsets=a; edges=b; a=b=NULL;
end:
    free(a); free(b); fclose(f);
}
static int nextNode(int node,int token) {
    if (node<0) return -1;
    int lo=offsets[node]>>1,hi=offsets[node+1]>>1;
    while (lo<hi) {
        int mid=(lo+hi)/2,k=edges[mid]&63;
        if (k==token) return edges[mid]>>6;
        if (k<token) lo=mid+1; else hi=mid;
    }
    return -1;
}

enum { WIDTH=18, FRAME_MAX=600 };
#define NEG (-1e100)
typedef struct {
    double blank,letter,language,score;
    int length,word,node;
    unsigned char tokens[FRAME_MAX];
} Prefix;
static double logadd(double a,double b) {
    if (a<b) { double tmp=a; a=b; b=tmp; }
    return a-b>18?a:a+log1p(exp(b-a));
}
static int terminal(const Prefix *p) { return p->node>=0 && (offsets[p->node]&1); }
static double bonus(const Prefix *p) {
    if (p->word<2) return 0;
    if (!terminal(p)) return -2.7*.24;
    return p->word>=4?2.7:.9*(p->word-1);
}
static double score(const Prefix *p,int final) {
    double sum=logadd(p->blank,p->letter)+p->language;
    if (final) return sum+bonus(p);
    return sum+(p->node<0?-2.7*.23:terminal(p)?2.7*.24:0);
}
/* A prefix's immediate ancestor is unique. Only unchanged hypotheses can
   coincide with extensions. Seed the pool with those before extending. */
static int decode(float *logits,int frames,int stride,unsigned char *tokens) {
    Prefix *pool=NULL;
    if (states>0) pool=calloc(WIDTH*36,sizeof *pool);
    if (!pool) {
        int n=0,last=-1;
        for (int t=0;t<frames;t++) {
            const float *x=logits+stride*t;
            int best=0;
            for (int j=1;j<stride;j++) if (x[j]>x[best]) best=j;
            if (best!=last && best<34) tokens[n++]=(unsigned char)best;
            last=best;
        }
        return n;
    }
    Prefix beam[WIDTH]={0};
    int size=1;
    beam[0].node=startNode; beam[0].letter=NEG;
    for (int t=0;t<frames;t++) {
        const float *x=logits+stride*t;
        float peak=x[0];
        for (int j=1;j<stride;j++) if (x[j]>peak) peak=x[j];
        double blank=logadd(x[34],x[35])-peak;
        int total=size;
        for (int j=0;j<size;j++) {
            pool[j]=beam[j];
            pool[j].blank=logadd(beam[j].blank,beam[j].letter)+blank;
            pool[j].letter=NEG;
        }
        for (int j=0;j<size;j++) {
            const Prefix *p=beam+j;
            int last=p->length?p->tokens[p->length-1]:-1;
            double all=logadd(p->blank,p->letter);
            for (int tok=0;tok<34;tok++) {
                double weight=x[tok]-peak;
                if (weight< -8) continue;
                if (last==tok) pool[j].letter=logadd(pool[j].letter,p->letter+weight);
                double from=last==tok?p->blank:all;
                if (from<NEG/2 || (!tok && !last)) continue;
                int k=0;
                for (;k<size;k++) {
                    if (pool[k].length==p->length+1 && pool[k].tokens[p->length]==tok &&
                        !memcmp(pool[k].tokens,p->tokens,p->length)) break;
                }
                if (k==size) {
                    k=total++;
                    Prefix *q=pool+k;
                    *q=*p;
                    q->tokens[q->length++]=(unsigned char)tok;
                    q->blank=q->letter=NEG;
                    if (!tok) {
                        q->language+=bonus(p);
                        q->word=0; q->node=startNode;
                    } else {
                        q->node=nextNode(p->node,tok);
                        q->word++;
                    }
                }
                pool[k].letter=logadd(pool[k].letter,from+weight);
            }
        }
        for (int j=0;j<total;j++) pool[j].score=score(pool+j,0);
        size=total<WIDTH?total:WIDTH;
        for (int j=0;j<size;j++) {
            int best=j;
            for (int k=j+1;k<total;k++) if (pool[k].score>pool[best].score) best=k;
            beam[j]=pool[best]; if (best!=j) pool[best]=pool[j];
        }
    }
    free(pool);
    int best=0;
    for (int k=1;k<size;k++) if (score(beam+k,1)>score(beam+best,1)) best=k;
    memcpy(tokens,beam[best].tokens,beam[best].length);
    return beam[best].length;
}

static int splitAt(const short *pcm,int n) {
    if (n<=176000) return n;
    double low=1e100;
    int cut=176000;
    for (int k=128000;k<174400;k+=480) {
        double energy=0;
        for (int j=0;j<1600;j++) {
            double v=pcm[k+j];
            energy+=v*v;
        }
        if (energy<low) { low=energy; cut=k+800; }
    }
    return cut;
}
char *ego_listen(const char *root,const short *pcm,int n) {
    static const char *alphabet="ئابتجخدرزسشغفقكلمنوىيپچژڭگھۆۇۈۋېە";
    if (!root || !pcm || n<0 || n>16000*120) return NULL;
    if (n<3200) return calloc(1,1);
    if (!openModel(root,ASR)) return NULL;
    loadWords(root);
    /* Each nonfinal chunk consumes >=128000 samples. At most 600 tokens
       are emitted per chunk. Spaces occupy at most one byte per token. */
    char *text=malloc((size_t)(n/128000+1)*(2*FRAME_MAX+1)+1);
    int count=0;
    if (!text) return NULL;
    while (n>=3200) {
        int size=splitAt(pcm,n);
        double mean=0,energy=0;
        for (int j=0;j<size;j++) {
            double x=pcm[j]/32768.;
            mean+=x; energy+=x*x;
        }
        mean/=size;
        double variance=energy/size-mean*mean;
        if (variance<1.e-8) { pcm+=size; n-=size; continue; }
        double scale=1/sqrt(variance+1.e-7);
        float *audio=malloc(size*sizeof(float));
        if (!audio) { free(text); return NULL; }
        for (int j=0;j<size;j++) audio[j]=(float)((pcm[j]/32768.-mean)*scale);
        int64_t dims[]={1,size};
        const char *key="input_values";
        OrtValue *input=tensor(audio,size*sizeof(float),dims,2,ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT);
        Result r={0};
        int ok=run(&key,&input,1,&r);
        free(audio);
        if (!ok) { free(text); return NULL; }
        /* The bundled CTC export has 38 outputs. Only the first 34 are
           letters. Classes 34/35 are blanks; never emit reserved symbols. */
        if (r.rank!=3 || r.dims[0]!=1 || r.dims[2]<36 || r.dims[2]>38 ||
            r.dims[1]<0 || r.dims[1]>FRAME_MAX) {
            api->ReleaseValue(r.value); free(text); return NULL;
        }
        unsigned char decoded[FRAME_MAX];
        int length=decode(r.data,(int)r.dims[1],(int)r.dims[2],decoded);
        api->ReleaseValue(r.value);
        if (count && text[count-1]!=' ') text[count++]=' ';
        for (int j=0;j<length;j++) {
            int token=decoded[j];
            if (!token) { if (count && text[count-1]!=' ') text[count++]=' '; }
            else {
                text[count++]=alphabet[(token-1)*2];
                text[count++]=alphabet[(token-1)*2+1];
            }
        }
        n-=size; pcm+=size;
    }
    if (count && text[count-1]==' ') count--;
    text[count]=0;
    return text;
}


/* Normalize into the model's token vocabulary, keeping phrase boundaries
   separate. Never transform the visible answer or save generated audio. */
enum { SPACE=40, BREAK=255, MAX_IDS=12000 };
typedef struct { unsigned char ids[MAX_IDS]; int n, overflow; } Utterance;
static void emit(Utterance *u,int id) {
    if (id==SPACE || id==BREAK) {
        if (!u->n || u->ids[u->n-1]==BREAK) return;
        if (u->ids[u->n-1]==SPACE) { u->ids[u->n-1]=(unsigned char)id; return; }
    }
    if (u->n>=MAX_IDS) u->overflow=1;
    else u->ids[u->n++]=(unsigned char)id;
}
static int rune(const char **text) {
    const unsigned char *p=(const unsigned char*)*text;
    unsigned v=*p++;
    int n=v<128?0:v>=194 && v<224?1:v>=224 && v<240?2:v>=240 && v<=244?3:-1;
    if (n<0) v=' ';
    if (n>0) v&=(1U<<(6-n))-1;
    for (int i=0;i<n;i++) {
        if ((*p&192)!=128) { v=' '; break; }
        v=(v<<6)|(*p++&63);
    }
    *text=(const char*)p;
    if (v>=0x660 && v<=0x669) return '0'+(int)v-0x660;
    if (v>=0x6f0 && v<=0x6f9) return '0'+(int)v-0x6f0;
    if (v>=0xff10 && v<=0xff19) return '0'+(int)v-0xff10;
    return (int)v;
}
static void token(Utterance *u,int c) {
    static const unsigned short vocab[]={0x649,0x7c,0x627,0x6d5,0x644,0x646,0x631,0x6c7,0x62f,0x626,0x62a,0x642,0x645,0x64a,0x628,0x633,0x643,0x634,0x6ad,0x63a,0x67e,0x6d0,0x632,0x6c8,0x648,0x6be,0x686,0x6af,0x62e,0x6cb,0x6c6,0x2d,0x62c,0x641,0x30,0x31,0x32,0x36,0x35,0x34,0x20};
    if (c==0x6a9) c=0x643; /* ک */
    if (c==0x6cc) c=0x64a; /* ی */
    if (c==0x647 || c==0x6c1) c=0x6be;
    if (c==0x698) c=0x62c;
    if (c==0x640 || (c>=0x64b && c<=0x65f) || (c>=0x200b && c<=0x200f)) return;
    if (c=='.' || c=='?' || c=='!' || c==';' || c=='\n' || c==0x61f ||
        c==0x61b || c==0x3002 || c==0xff01 || c==0xff1f) { emit(u,BREAK); return; }
    if (c>=0x621 && c<=0x6ff) {
        for (int i=0;i<34;i++) if (c==vocab[i]) { emit(u,i); return; }
    }
    emit(u,SPACE);
}
static void word(Utterance *u,const char *s) {
    emit(u,SPACE);
    while (*s) token(u,rune(&s));
}
static const char *ones[]={"نۆل","بىر","ئىككى","ئۈچ","تۆت","بەش","ئالتە","يەتتە","سەككىز","توققۇز"};
static void number(Utterance *u,const int *digits,int n) {
    static const char *tens[]={"","ئون","يىگىرمە","ئوتتۇز","قىرىق","ئەللىك","ئاتمىش","يەتمىش","سەكسەن","توقسان"};
    static const char *units[]={"","مىڭ","مىليون","مىليارد"};
    if (!n) return;
    if (n>12 || digits[0]=='0' || (n==11 && digits[0]=='1' && digits[1]>='3')) {
        for (int j=0;j<n;j++) word(u,ones[digits[j]-'0']);
        return;
    }
    int i=0;
    while (i<n) {
        int k=(n-i-1)%3+1,v=0;
        while (k--) v=v*10+digits[i++]-'0';
        if (!v) continue;
        int group=(n-i)/3;
        if (v>=200) word(u,ones[v/100]);
        if (v>=100) word(u,"يۈز");
        if (v/10%10) word(u,tens[v/10%10]);
        if (v%10 && !(v==1 && group==1)) word(u,ones[v%10]);
        if (group) word(u,units[group]);
    }
}
static int digit(int c) { return c>='0' && c<='9'; }
static int ascii(const int *data,const char *text) {
    for (;*text;data++,text++) {
        int c=*data;
        if (c>='A' && c<='Z') c+=32;
        if (c!=*text) return 0;
    }
    return 1;
}
static int normalize(Utterance *u,const char *text) {
    size_t bytes=strlen(text);
    if (!bytes || bytes>65536) return 0;
    int *v=calloc(bytes+12,sizeof(int));
    if (!v) return 0;
    int n=0;
    while (*text) v[n++]=rune(&text);
    for (int i=0;i<n && !u->overflow;) {
        if (ascii(v+i,"https://") || ascii(v+i,"http://") || ascii(v+i,"www.")) {
            while (i<n && v[i]>32) i++;
            emit(u,SPACE); continue;
        }
        if (ascii(v+i,"ego")) { word(u,"ئېگو"); emit(u,SPACE); i+=3; continue; }
        if (ascii(v+i,"deepseek")) { word(u,"دىپسىك"); emit(u,SPACE); i+=8; continue; }
        int prefix=v[i],neg=(prefix=='-' || prefix==0x2212);
        int currency=(prefix==0xa5 || prefix==0xffe5)?1:prefix=='$'?2:0;
        if ((neg || currency) && digit(v[i+1])) i++;
        if (!digit(v[i])) { token(u,v[i++]); continue; }
        int first=i;
        while (digit(v[i])) i++;
        int whole=i-first;
        if (whole<=2 && v[i]==':' && digit(v[i+1]) && v[i+1]<'6' && digit(v[i+2]) && !digit(v[i+3])) {
            int h=(whole==2?10*(v[first]-'0'):0)+v[i-1]-'0';
            if (h<24) {
                word(u,"سائەت");
                if (whole==2 && v[first]=='0') first++;
                number(u,v+first,i-first);
                int m=10*(v[i+1]-'0')+v[i+2]-'0';
                if (m==30) word(u,"يېرىم");
                else if (m) {
                    int last=u->ids[u->n-1];
                    /* پ ت ك ق خ ش س چ ف */
                    word(u,last==20 || last==10 || last==16 || last==11 || last==28 ||
                         last==17 || last==15 || last==26 || last==33?"تىن":"دىن");
                    number(u,v+i+(m<10?2:1),m<10?1:2); word(u,"مىنۇت ئۆتتى");
                }
                i+=3; emit(u,SPACE); continue;
            }
        }
        int fraction=0;
        if ((v[i]=='.' || v[i]==0x66b) && digit(v[i+1])) {
            fraction=++i;
            while (digit(v[i])) i++;
        }
        int end=i;
        while (v[i]==' ') i++;
        int degrees=v[i]==0xb0 || v[i]==0x2103;
        if (neg) word(u,degrees?"نۆلدىن تۆۋەن":"مىنۇس");
        if (v[i]=='%' || v[i]==0x66a) { word(u,"يۈزدىن"); i++; }
        number(u,v+first,whole);
        if (fraction) {
            int k=end-fraction;
            if (k>3) {
                word(u,"چېكىت");
                for (int j=fraction;j<end;j++) word(u,ones[v[j]-'0']);
            } else {
                word(u,"پۈتۈن");
                word(u,k==1?"ئوندىن":k==2?"يۈزدىن":"مىڭدىن");
                while (fraction<end-1 && v[fraction]=='0') fraction++;
                number(u,v+fraction,end-fraction);
            }
        }
        if (degrees) {
            i++; word(u,"گىرادۇس");
            if (ascii(v+i,"f")) { word(u,"فارېنھېيت"); i++; }
            else if (ascii(v+i,"c")) i++;
        }
        if (currency) word(u,currency==1?"يۈەن":"دوللار");
        if ((v[i]=='-' || v[i]==0x2013 || v[i]=='~') && digit(v[i+1])) { word(u,"دىن"); i++; }
        emit(u,SPACE);
    }
    free(v);
    return !u->overflow && u->n>0;
}
typedef struct { short *data; int n,cap; } PCM;
static int appendAudio(PCM *p,const float *x,int n) {
    float peak=.02f;
    for (int i=0;i<n;i++) {
        float a=x[i]<0?-x[i]:x[i];
        if (!(a<1.e6f)) return 0;
        if (a>peak) peak=a;
    }
    int a=0,b=n;
    while (a<b && x[a]<peak*.025 && x[a]>-peak*.025) a++;
    while (b>a && x[b-1]<peak*.025 && x[b-1]>-peak*.025) b--;
    if (a==b) return 0;
    a=a>960?a-960:0;
    b=b<n-1600?b+1600:n;
    int pad=p->n?2080:0;
    int needed=p->n+b-a+pad;
    if (needed>16000*600) return 0;
    if (needed>p->cap) {
        int cap=needed+needed/2;
        short *q=realloc(p->data,cap*sizeof(short));
        if (!q) return 0;
        p->data=q; p->cap=cap;
    }
    if (pad) { memset(p->data+p->n,0,pad*sizeof(short)); p->n+=pad; }
    double gain=.88/peak;
    if (gain>6) gain=6;
    int quiet=0;
    for (int i=a;i<b;i++) {
        if (x[i]<peak*.013 && x[i]>-peak*.013) quiet++; else quiet=0;
        if (quiet>3400) continue;
        int edge=i-a<b-i?i-a:b-i;
        double v=x[i]*gain*(edge<180?edge/180.:1);
        p->data[p->n++]=(short)(32766*(v< -1?-1:v>1?1:v));
    }
    return 1;
}
static int synth(PCM *audio,const unsigned char *tokens,int length,int percent) {
    int64_t data[150]={0},n=1;
    for (int i=0;i<length;i++,n+=2) data[n]=tokens[i];
    while (n<7) { data[n]=SPACE; n+=2; }
    int64_t shape[]={1,n},one=1;
    float speed=percent<78?.78f:percent>125?1.25f:percent*.01f;
    float variance=.31f,noise=.54f;
    const char *names[]={"ids","speed","variance","noise"};
    OrtValue *inputs[]={
        tensor(data,n*sizeof(int64_t),shape,2,ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64),
        tensor(&speed,sizeof(float),&one,1,ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT),
        tensor(&variance,sizeof(float),&one,1,ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT),
        tensor(&noise,sizeof(float),&one,1,ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT)
    };
    Result r={0};
    if (!run(names,inputs,4,&r)) return 0;
    int ok=r.count>0 && r.count<=16000*60 && appendAudio(audio,r.data,(int)r.count);
    api->ReleaseValue(r.value);
    return ok;
}
short *ego_speak(const char *root,const char *text,int warm,int percent,int *samples) {
    if (!samples) return NULL;
    *samples=0;
    Utterance u={0};
    if (!root || !text || !normalize(&u,text) || !openModel(root,warm?WARM:CLEAR)) return NULL;
    PCM pcm={0};
    for (int i=0;i<u.n;) {
        while (i<u.n && (u.ids[i]==SPACE || u.ids[i]==BREAK)) i++;
        if (i==u.n) break;
        int j=i,last=i;
        while (j<u.n && u.ids[j]!=BREAK && j-i<72) {
            if (u.ids[j]==SPACE) last=j;
            j++;
        }
        if (j<u.n && u.ids[j]!=BREAK && u.ids[j]!=SPACE && last>i) j=last;
        int end=j;
        while (end>i && u.ids[end-1]==SPACE) end--;
        if (!synth(&pcm,u.ids+i,end-i,percent)) { free(pcm.data); return NULL; }
        i=j;
    }
    *samples=pcm.n;
    return pcm.data;
}
