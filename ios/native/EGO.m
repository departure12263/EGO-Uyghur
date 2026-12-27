#ifdef EGO_CROSS
#import "Apple.h"
#else
#import <UIKit/UIKit.h>
#import <WebKit/WebKit.h>
#import <AVFoundation/AVFoundation.h>
#import <Security/Security.h>
#import <UserNotifications/UserNotifications.h>
#endif
#import "Voice.h"
#import "Wake.h"
#include <string.h>
#include <stdlib.h>
#include <math.h>

typedef void (^Reply)(id,NSString *);
static NSString *str(id x){return [x isKindOfClass:NSString.class]?x:@"";}
static BOOL matches(NSString *s,NSString *pattern){return [s rangeOfString:pattern options:NSRegularExpressionSearch].location!=NSNotFound;}
static void mainQ(dispatch_block_t block){dispatch_async(dispatch_get_main_queue(),block);}
static void later(double t,dispatch_block_t block){dispatch_after(dispatch_time(DISPATCH_TIME_NOW,(int64_t)(t*NSEC_PER_SEC)),dispatch_get_main_queue(),block);}
static NSDictionary *keyQuery(void){
    return @{(__bridge id)kSecClass:(__bridge id)kSecClassGenericPassword,(__bridge id)kSecAttrService:@"top.dana.voice.ios",(__bridge id)kSecAttrAccount:@"api"};
}
static NSString *readKey(void){
    NSMutableDictionary *q=[keyQuery() mutableCopy];
    q[(__bridge id)kSecReturnData]=@YES;
    CFTypeRef v=NULL;if(SecItemCopyMatching((__bridge CFDictionaryRef)q,&v))return nil;
    return [[NSString alloc]initWithData:CFBridgingRelease(v) encoding:NSUTF8StringEncoding];
}
static BOOL saveKey(NSString *key){
    NSMutableDictionary *q=[keyQuery() mutableCopy];
    if(!key){int s=SecItemDelete((__bridge CFDictionaryRef)q);return !s||s==errSecItemNotFound;}
    NSData *d=[key dataUsingEncoding:NSUTF8StringEncoding];
    int s=SecItemUpdate((__bridge CFDictionaryRef)q,(__bridge CFDictionaryRef)@{(__bridge id)kSecValueData:d});
    if(s!=errSecItemNotFound)return !s;
    q[(__bridge id)kSecValueData]=d;
    q[(__bridge id)kSecAttrAccessible]=(__bridge id)kSecAttrAccessibleWhenUnlockedThisDeviceOnly;
    return SecItemAdd((__bridge CFDictionaryRef)q,NULL)==0;
}
static NSString *models(void){return [NSBundle.mainBundle.resourcePath stringByAppendingPathComponent:@"models"];}

@interface EGO : UIViewController<WKNavigationDelegate,WKScriptMessageHandlerWithReply,AVAudioPlayerDelegate,AVSpeechSynthesizerDelegate,UNUserNotificationCenterDelegate>{
    WKWebView *web;
    NSURL *page,*storage,*clip;
    NSURLSession *http;
    NSURLSessionDataTask *inflight;
    dispatch_queue_t worker,disk;
    AVAudioPlayer *player;
    AVAudioRecorder *recorder;
    AVSpeechSynthesizer *synth;
    Reply audio;
    unsigned generation;
    double lastVoice,voiced,clockStart;
    BOOL listeningWake,quiet,shortcut,ready,paused;
    int sensitivity;
    UIView *shield;
}
-(void)background;
-(void)resume;
-(void)shortcut;
@end

@implementation EGO
-(void)viewDidLoad {
    [super viewDidLoad];
    self.view.backgroundColor=UIColor.systemBackgroundColor;
    worker=dispatch_queue_create("ego.speech",DISPATCH_QUEUE_SERIAL);
    disk=dispatch_queue_create("ego.files",DISPATCH_QUEUE_SERIAL);
    http=[NSURLSession sessionWithConfiguration:NSURLSessionConfiguration.ephemeralSessionConfiguration];
    NSFileManager *fm=NSFileManager.defaultManager;
    storage=[fm URLsForDirectory:NSApplicationSupportDirectory inDomains:NSUserDomainMask].firstObject;
    [fm createDirectoryAtURL:storage withIntermediateDirectories:YES attributes:@{NSFileProtectionKey:NSFileProtectionComplete} error:NULL];
    [storage setResourceValue:@YES forKey:NSURLIsExcludedFromBackupKey error:NULL];
    clip=[NSURL fileURLWithPath:[NSTemporaryDirectory() stringByAppendingPathComponent:@"EGO-capture.wav"]];
    [fm removeItemAtURL:clip error:NULL];
    UNUserNotificationCenter.currentNotificationCenter.delegate=self;
    WKWebViewConfiguration *cfg=[WKWebViewConfiguration new];
    [cfg.userContentController addScriptMessageHandlerWithReply:self contentWorld:WKContentWorld.pageWorld name:@"ego"];
    web=[[WKWebView alloc]initWithFrame:self.view.bounds configuration:cfg];
    web.navigationDelegate=self;
    [self.view addSubview:web];
    shield=[[UIView alloc]initWithFrame:self.view.bounds];shield.hidden=YES;
    shield.backgroundColor=UIColor.systemBackgroundColor;[self.view addSubview:shield];
    NSURL *folder=[NSBundle.mainBundle.resourceURL URLByAppendingPathComponent:@"web"];
    page=[folder URLByAppendingPathComponent:@"index.html"];
    [web loadFileURL:page allowingReadAccessToURL:folder];
}
-(void)viewDidLayoutSubviews{
    [super viewDidLayoutSubviews];
    CGRect b=self.view.bounds;UIEdgeInsets i=self.view.safeAreaInsets;
    web.frame=CGRectMake(i.left,i.top,b.size.width-i.left-i.right,b.size.height-i.top-i.bottom);
    shield.frame=b;
}
-(void)webView:(WKWebView*)v decidePolicyForNavigationAction:(WKNavigationAction*)a decisionHandler:(void(^)(WKNavigationActionPolicy))handler{
    handler([a.request.URL.path isEqualToString:page.path]&&a.request.URL.isFileURL?WKNavigationActionPolicyAllow:WKNavigationActionPolicyCancel);
}
-(void)webViewWebContentProcessDidTerminate:(WKWebView*)v{
    [self background];ready=NO;
    [v loadFileURL:page allowingReadAccessToURL:[NSBundle.mainBundle.resourceURL URLByAppendingPathComponent:@"web"]];
    if(UIApplication.sharedApplication.applicationState==0)[self resume];
}
-(void)background{
    paused=YES;shield.hidden=!quiet;
    [self stopAudio];[inflight cancel];inflight=nil;
    [web evaluateJavaScript:@"window.iosPause&&window.iosPause()" completionHandler:nil];
    dispatch_async(worker,^{ego_unload();});
}
-(void)resume{paused=NO;shield.hidden=YES;if(shortcut&&ready)[self shortcut];}
-(void)shortcut{
    if(!ready){shortcut=YES;return;}
    shortcut=NO;
    [web evaluateJavaScript:@"window.iosShortcut()" completionHandler:nil];
}
-(void)didReceiveMemoryWarning{[super didReceiveMemoryWarning];dispatch_async(worker,^{ego_unload();});}
-(void)store:(BOOL)write data:(NSDictionary*)d reply:(Reply)reply{
    NSString *key=str(d[@"key"]);
    if(!matches(key,@"^(prefs|index|ledger|account|family|chat[0-9a-f]{32})$")){reply(nil,@"storeError");return;}
    NSURL *url=[storage URLByAppendingPathComponent:key];
    dispatch_async(disk,^{@autoreleasepool{
        BOOL ok=YES;NSString *value=@"";
        if(write){
            NSString *v=str(d[@"value"]);
            if(v.length)ok=[[v dataUsingEncoding:NSUTF8StringEncoding] writeToURL:url options:NSDataWritingAtomic|NSDataWritingFileProtectionComplete error:NULL];
            else if([NSFileManager.defaultManager fileExistsAtPath:url.path])ok=[NSFileManager.defaultManager removeItemAtURL:url error:NULL];
        }else if([NSFileManager.defaultManager fileExistsAtPath:url.path]){
            NSData *bytes=[NSData dataWithContentsOfURL:url];
            value=bytes?[[NSString alloc]initWithData:bytes encoding:NSUTF8StringEncoding]:nil;
            ok=value!=nil;
        }
        mainQ(^{if(ok)reply(@{@"value":value?:@""},nil);else reply(nil,@"storeError");});
    }});
}
-(void)request:(NSString*)op data:(NSDictionary*)d key:(NSString*)candidate reply:(Reply)reply{
    BOOL chat=[op isEqualToString:@"chat"],weather=[op isEqualToString:@"weather"],probe=[op isEqualToString:@"probe"];
    if(chat&&inflight){reply(nil,@"busy");return;}
    NSString *address=weather?@"https://api.open-meteo.com/v1/forecast?latitude=41.76055&longitude=86.15231&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=Asia%2FShanghai&forecast_days=3":chat?@"https://api.deepseek.com/chat/completions":@"https://api.deepseek.com/user/balance";
    NSMutableURLRequest *req=[NSMutableURLRequest requestWithURL:[NSURL URLWithString:address]];
    req.timeoutInterval=chat?240:19;
    if(!weather&&!probe){
        NSString *key=candidate?:readKey();
        if(!key.length){reply(nil,@"needKey");return;}
        [req setValue:[@"Bearer " stringByAppendingString:key] forHTTPHeaderField:@"Authorization"];
    }
    if(chat){
        req.HTTPMethod=@"POST";
        [req setValue:@"application/json" forHTTPHeaderField:@"Content-Type"];
        req.HTTPBody=[NSJSONSerialization dataWithJSONObject:d options:0 error:NULL];
        if(!req.HTTPBody){reply(nil,@"request");return;}
    }
    __block __weak NSURLSessionDataTask *weakTask=nil;
    NSURLSessionDataTask *task=[http dataTaskWithRequest:req completionHandler:^(NSData *body,NSURLResponse *response,NSError *err){
        NSInteger code=[(NSHTTPURLResponse*)response statusCode];
        id object=body?[NSJSONSerialization JSONObjectWithData:body options:0 error:NULL]:nil;
        mainQ(^{
            if(chat&&inflight==weakTask)inflight=nil;
            if(probe){reply(@{@"ok":@(code==401||code==200)},nil);return;}
            if(err){reply(nil,@"network");return;}
            if(chat&&(code==400||code==422)&&[object isKindOfClass:NSDictionary.class]&&!object[@"usage"]){
                id details=object[@"error"];
                NSString *reason=[details isKindOfClass:NSDictionary.class]?str(details[@"message"]).lowercaseString:@"";
                if(matches(reason,@"context length|context window|too many tokens")){reply(nil,@"contextFull");return;}
                if(matches(reason,@"server_tool_calls|reasoning_content|tool history")){reply(nil,@"toolHistory");return;}
            }
            if(code!=200){reply(nil,code==401||code==403?@"badKey":code==402?@"noMoney":code==429?@"rate":code>=500?@"server":@"request");return;}
            if(![object isKindOfClass:NSDictionary.class]){reply(nil,@"badReply");return;}
            if(candidate&&(![object[@"balance_infos"] isKindOfClass:NSArray.class]||!saveKey(candidate))){reply(nil,@"keyStore");return;}
            reply(object,nil);
        });
    }];
    weakTask=task;if(chat)inflight=task;[task resume];
}
-(void)editKey:(NSDictionary*)data reply:(Reply)reply{
    BOOL ug=[str(data[@"lang"]) isEqualToString:@"ug"],en=[str(data[@"lang"]) isEqualToString:@"en"];
    UIAlertController *alert=[UIAlertController alertControllerWithTitle:@"DeepSeek API Key" message:ug?@"دەلىللەنگەندىن كېيىن بۇ iPhone دا ساقلىنىدۇ.":en?@"Verify with DeepSeek and save in this iPhone’s Keychain.":@"通过 DeepSeek 验证后，密钥将存入此 iPhone 的钥匙串。" preferredStyle:UIAlertControllerStyleAlert];
    [alert addTextFieldWithConfigurationHandler:^(UITextField *f){f.placeholder=@"sk-…";f.secureTextEntry=YES;f.autocapitalizationType=0;f.autocorrectionType=1;}];
    UITextField *field=alert.textFields.firstObject;
    [alert addAction:[UIAlertAction actionWithTitle:ug?@"بىكار قىلىش":en?@"Cancel":@"取消" style:UIAlertActionStyleCancel handler:^(UIAlertAction *a){reply(@{@"cancelled":@YES},nil);}]];
    [alert addAction:[UIAlertAction actionWithTitle:ug?@"ساقلاش":en?@"Save":@"验证并保存" style:UIAlertActionStyleDefault handler:^(UIAlertAction *a){
        NSString *k=field.text;field.text=@"";
        if(!matches(k,@"^[0-9a-zA-Z._-]{12,256}$")){reply(nil,@"badKey");return;}
        [self request:@"balance" data:[NSDictionary dictionary] key:k reply:reply];
    }]];
    [self presentViewController:alert animated:YES completion:nil];
}
-(void)userNotificationCenter:(UNUserNotificationCenter*)c willPresentNotification:(UNNotification*)n withCompletionHandler:(void(^)(UNNotificationPresentationOptions))done{
    done(UNNotificationPresentationOptionSound|UNNotificationPresentationOptionBanner);
}
-(void)notify:(NSDictionary*)d remove:(BOOL)remove reply:(Reply)reply{
    NSString *token=str(d[@"id"]);if(!token.length){reply(nil,@"alarmFailed");return;}
    UNUserNotificationCenter *c=UNUserNotificationCenter.currentNotificationCenter;
    if(remove){[c removePendingNotificationRequestsWithIdentifiers:@[token]];[c removeDeliveredNotificationsWithIdentifiers:@[token]];reply([NSDictionary dictionary],nil);return;}
    UNMutableNotificationContent *note=[UNMutableNotificationContent new];
    note.title=@"EGO";note.body=str(d[@"body"]);note.sound=UNNotificationSound.defaultSound;
    UNNotificationTrigger *trigger;
    if([d[@"daily"] boolValue]){
        NSDateComponents *t=[NSDateComponents new];t.hour=[d[@"hour"] intValue];t.minute=[d[@"minute"] intValue];t.second=0;
        t.timeZone=[NSTimeZone timeZoneWithName:str(d[@"zone"])];
        trigger=[UNCalendarNotificationTrigger triggerWithDateMatchingComponents:t repeats:YES];
    }else{
        double sec=[d[@"seconds"] doubleValue];if(sec<1){reply(nil,@"alarmFailed");return;}
        trigger=[UNTimeIntervalNotificationTrigger triggerWithTimeInterval:sec repeats:NO];
    }
    UNNotificationRequest *req=[UNNotificationRequest requestWithIdentifier:token content:note trigger:trigger];
    [c requestAuthorizationWithOptions:UNAuthorizationOptionAlert|UNAuthorizationOptionSound completionHandler:^(BOOL ok,NSError *e){
        if(!ok){mainQ(^{reply(nil,@"permission");});return;}
        [c addNotificationRequest:req withCompletionHandler:^(NSError *err){mainQ(^{reply(err?nil:[NSDictionary dictionary],err?@"alarmFailed":nil);});}];
    }];
}

static NSData *wave(const short *samples,int n){
    uint32_t size=2u*n;
    NSMutableData *data=[NSMutableData dataWithLength:44+size];
    uint8_t *b=data.mutableBytes;
    memcpy(b,"RIFF\0\0\0\0WAVEfmt \x10\0\0\0\x01\0\x01\0\x80\x3e\0\0\0\x7d\0\0\x02\0\x10\0data",40);
    uint32_t file=36+size;
    memcpy(b+4,&file,4);memcpy(b+40,&size,4);memcpy(b+44,samples,size);return data;
}
static const short *parseWav(NSData *data,int *n){
    const uint8_t *p=data.bytes;NSUInteger len=data.length;
    if(len<44||memcmp(p,"RIFF",4)||memcmp(p+8,"WAVE",4))return NULL;
    BOOL ok=NO;
    for(NSUInteger i=12;i+8<=len;){
        uint32_t size;memcpy(&size,p+i+4,4);
        if(i+8+size>len)return NULL;
        if(!memcmp(p+i,"fmt ",4)&&size>=16){
            uint32_t rate;memcpy(&rate,p+i+12,4);ok=p[i+10]==1&&rate==16000&&p[i+22]==16;
        }
        if(ok&&!memcmp(p+i,"data",4)){*n=size/2;return (const short*)(p+i+8);}
        i+=8+size+(size&1);
    }
    return NULL;
}
-(void)finish:(id)result error:(NSString*)error{
    Reply r=audio;audio=nil;generation++;
    if(recorder){[recorder stop];recorder=nil;[NSFileManager.defaultManager removeItemAtURL:clip error:NULL];}
    if(player){player.delegate=nil;[player stop];player=nil;}
    if(synth){synth.delegate=nil;[synth stopSpeakingAtBoundary:AVSpeechBoundaryImmediate];synth=nil;}
    if(r){
        [AVAudioSession.sharedInstance setActive:NO withOptions:AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation error:NULL];
        r(result,error);
    }
}
-(void)stopAudio{[self finish:nil error:@"interrupted"];}
-(void)audioPlayerDidFinishPlaying:(AVAudioPlayer*)p successfully:(BOOL)ok{
    if(p==player)[self finish:[NSDictionary dictionary] error:ok?nil:@"playError"];
}
-(void)audioPlayerDecodeErrorDidOccur:(AVAudioPlayer*)p error:(NSError*)e{
    if(p==player)[self finish:nil error:@"playError"];
}
-(void)speechSynthesizer:(AVSpeechSynthesizer*)s didFinishSpeechUtterance:(AVSpeechUtterance*)u{
    if(s==synth)[self finish:[NSDictionary dictionary] error:nil];
}
-(void)speechSynthesizer:(AVSpeechSynthesizer*)s didCancelSpeechUtterance:(AVSpeechUtterance*)u{
    if(s==synth)[self finish:nil error:@"interrupted"];
}
-(void)play:(NSData*)data{
    AVAudioSession *session=AVAudioSession.sharedInstance;
    if(!data||![session setCategory:AVAudioSessionCategoryPlayback withOptions:0 error:NULL]||![session setActive:YES error:NULL]){
        [self finish:nil error:@"playError"];return;
    }
    player=[[AVAudioPlayer alloc]initWithData:data error:NULL];player.delegate=self;
    if(![player play])[self finish:nil error:@"playError"];
}
-(void)speak:(NSDictionary*)d reply:(Reply)reply{
    [self stopAudio];audio=[reply copy];unsigned token=generation;
    NSString *text=str(d[@"text"]);int speed=[d[@"speed"] intValue];BOOL warm=[str(d[@"tone"]) isEqualToString:@"warm"];
    if(speed<80||speed>120)speed=100;
    if([d[@"beep"] boolValue]){
        short pcm[1800];for(int i=0;i<1800;i++)pcm[i]=(short)(3800*sin(i*.32)*sin(i*.001745));
        [self play:wave(pcm,1800)];return;
    }
    if(!text.length){[self finish:nil error:@"playError"];return;}
    if(!matches(text,@"[ء-ۿ]")){
        AVSpeechUtterance *u=[AVSpeechUtterance speechUtteranceWithString:text];
        u.voice=[AVSpeechSynthesisVoice voiceWithLanguage:matches(text,@"[一-鿿]")?@"zh-CN":@"en-US"];
        if(!u.voice){[self finish:nil error:@"noTts"];return;}
        [AVAudioSession.sharedInstance setCategory:AVAudioSessionCategoryPlayback withOptions:0 error:NULL];
        [AVAudioSession.sharedInstance setActive:YES error:NULL];
        u.rate=.005f*speed;synth=[AVSpeechSynthesizer new];synth.delegate=self;
        [synth speakUtterance:u];return;
    }
    dispatch_async(worker,^{@autoreleasepool{
        int n=0;short *pcm=ego_speak(models().UTF8String,text.UTF8String,warm,speed,&n);
        NSData *data=pcm&&n>0?wave(pcm,n):nil;free(pcm);
        mainQ(^{if(token==generation)[self play:data];});
    }});
}
-(void)processCapture:(unsigned)token{
    [recorder stop];recorder=nil;
    NSData *file=[NSData dataWithContentsOfURL:clip];
    [NSFileManager.defaultManager removeItemAtURL:clip error:NULL];
    [AVAudioSession.sharedInstance setActive:NO withOptions:AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation error:NULL];
    if(voiced<.26){[self finish:@{@"text":@"",@"matched":@NO} error:nil];return;}
    BOOL wake=listeningWake;int sens=sensitivity;
    [web evaluateJavaScript:@"window.iosTranscribing()" completionHandler:nil];
    dispatch_async(worker,^{@autoreleasepool{
        int n=0;const short *p=parseWav(file,&n);
        NSString *s=@"",*err=nil;BOOL match=NO;
        if(!p||n<1600)err=@"micError";
        else{
            int first=0,last=n;
            while(first+320<n){long sum=0;for(int i=0;i<320;i++)sum+=abs(p[first+i]);if(sum>320*90)break;first+=320;}
            while(last>first+320){long sum=0;for(int i=1;i<=320;i++)sum+=abs(p[last-i]);if(sum>320*90)break;last-=320;}
            if(first>=6400)first-=6400;else first=0;
            if(last+4000<n)last+=4000;else last=n;
            if(last-first>=4000){
                if(wake)match=ego_wake(p+first,last-first,[models() stringByAppendingPathComponent:@"ego.bin"].UTF8String,sens);
                else{
                    char *raw=ego_listen(models().UTF8String,p+first,last-first);
                    if(raw){s=[NSString stringWithUTF8String:raw];free(raw);}else err=@"modelError";
                }
            }
        }
        mainQ(^{if(token==generation)[self finish:@{@"text":s?:@"",@"matched":@(match)} error:err];});
    }});
}
-(void)tick:(unsigned)token{
    if(token!=generation||!recorder)return;
    if(!recorder.isRecording){[self finish:nil error:@"micError"];return;}
    [recorder updateMeters];double db=[recorder averagePowerForChannel:0];
    double elapsed=recorder.currentTime;
    if(db>-43){lastVoice=elapsed;voiced+=.08;}
    if(!listeningWake)[web evaluateJavaScript:[NSString stringWithFormat:@"window.egoReceive({type:'level',n:%.3f})",fmin(1,fmax(0,(db+55)/45))] completionHandler:nil];
    if((voiced>.17&&elapsed-lastVoice>(listeningWake?.52:1.4))||elapsed>(listeningWake?12:36)||
       (voiced<=.17&&elapsed>10)||NSDate.date.timeIntervalSince1970-clockStart>42){
        [self processCapture:token];return;
    }
    later(.08,^{[self tick:token];});
}
-(void)listen:(NSDictionary*)d reply:(Reply)reply{
    [self stopAudio];audio=[reply copy];unsigned token=generation;
    listeningWake=[d[@"wake"] boolValue];sensitivity=[d[@"sens"] intValue];
    AVAudioSession *session=AVAudioSession.sharedInstance;
    [session requestRecordPermission:^(BOOL allowed){
        mainQ(^{
            if(token!=generation)return;
            if(!allowed){[self finish:nil error:@"permission"];return;}
            if(![session setCategory:AVAudioSessionCategoryPlayAndRecord withOptions:AVAudioSessionCategoryOptionDefaultToSpeaker error:NULL]||![session setActive:YES error:NULL]){
                [self finish:nil error:@"micError"];return;
            }
            NSDictionary *settings=@{AVFormatIDKey:@(kAudioFormatLinearPCM),AVSampleRateKey:@16000,AVNumberOfChannelsKey:@1,AVLinearPCMBitDepthKey:@16,AVLinearPCMIsFloatKey:@NO,AVLinearPCMIsBigEndianKey:@NO};
            recorder=[[AVAudioRecorder alloc]initWithURL:clip settings:settings error:NULL];
            recorder.meteringEnabled=YES;lastVoice=voiced=0;clockStart=NSDate.date.timeIntervalSince1970;
            if(![recorder record]){[self finish:nil error:@"micError"];return;}
            [self tick:token];
        });
    }];
}
-(void)userContentController:(WKUserContentController*)c didReceiveScriptMessage:(WKScriptMessage*)message replyHandler:(Reply)reply{
    if(!message.frameInfo.isMainFrame||![web.URL.path isEqualToString:page.path]||!web.URL.isFileURL||![message.body isKindOfClass:NSDictionary.class]){
        reply(nil,@"unsupported");return;
    }
    NSString *op=str(message.body[@"op"]);NSDictionary *d=message.body[@"data"];
    if(![d isKindOfClass:NSDictionary.class]){reply(nil,@"request");return;}
#define OP(s) [op isEqualToString:@s]
    if(paused&&(OP("listen")||OP("speak")||OP("chat")||OP("dial"))){reply(nil,@"interrupted");return;}
    if(OP("get")||OP("set")){[self store:OP("set") data:d reply:reply];return;}
    if(OP("linked")){reply(@{@"linked":@(readKey().length>0)},nil);return;}
    if(OP("editKey")){[self editKey:d reply:reply];return;}
    if(OP("removeKey")){if(!saveKey(nil)){reply(nil,@"keyStore");return;}}
    else if(OP("probe")||OP("weather")||OP("balance")||OP("chat")){[self request:op data:d key:nil reply:reply];return;}
    else if(OP("cancel")){[inflight cancel];inflight=nil;}
    else if(OP("stopAudio"))[self stopAudio];
    else if(OP("speak")){[self speak:d reply:reply];return;}
    else if(OP("listen")){[self listen:d reply:reply];return;}
    else if(OP("haptic")){[[[UIImpactFeedbackGenerator alloc]initWithStyle:UIImpactFeedbackStyleLight] impactOccurred];}
    else if(OP("copy")){UIPasteboard.generalPasteboard.string=str(d[@"value"]);}
    else if(OP("share")){
        UIActivityViewController *sheet=[[UIActivityViewController alloc]initWithActivityItems:@[str(d[@"value"])] applicationActivities:nil];
        [self presentViewController:sheet animated:YES completion:nil];
    }
    else if(OP("open")||OP("settings")||OP("dial")){
        NSURL *u;
        if(OP("dial")){
            NSString *number=str(d[@"number"]);
            if(!matches(number,@"^(\\+?86)?1[3-9][0-9]{9}$")){reply(nil,@"badMember");return;}
            u=[NSURL URLWithString:[@"tel:" stringByAppendingString:number]];
        }else if(OP("settings"))u=[NSURL URLWithString:UIApplicationOpenSettingsURLString];
        else{
            u=[NSURL URLWithString:str(d[@"url"])];
            if(!u.host.length||u.user.length||!matches(u.scheme.lowercaseString,@"^https?$")){reply(nil,@"browserMissing");return;}
        }
        [UIApplication.sharedApplication openURL:u options:[NSDictionary dictionary] completionHandler:^(BOOL ok){reply(ok?[NSDictionary dictionary]:nil,ok?nil:@"unsupported");}];return;
    }
    else if(OP("schedule")||OP("unschedule")){[self notify:d remove:OP("unschedule") reply:reply];return;}
    else if(OP("quiet"))quiet=[d[@"value"] boolValue];
    else if(OP("ready")){ready=YES;if(shortcut)[self shortcut];}
    else{reply(nil,@"unsupported");return;}
#undef OP
    reply([NSDictionary dictionary],nil);
}
@end
@interface AppDelegate:UIResponder<UIApplicationDelegate>
@property(strong,nonatomic) UIWindow *window;
@property(strong,nonatomic) EGO *root;
@end
@implementation AppDelegate
-(BOOL)application:(UIApplication*)app didFinishLaunchingWithOptions:(NSDictionary*)options{
    self.window=[[UIWindow alloc]initWithFrame:UIScreen.mainScreen.bounds];
    self.root=[EGO new];self.window.rootViewController=self.root;[self.window makeKeyAndVisible];
    if(options[UIApplicationLaunchOptionsShortcutItemKey]){[self.root shortcut];return NO;}
    return YES;
}
-(void)applicationDidEnterBackground:(UIApplication*)app{[self.root background];}
-(void)applicationDidBecomeActive:(UIApplication*)app{[self.root resume];}
-(void)application:(UIApplication*)app performActionForShortcutItem:(UIApplicationShortcutItem*)item completionHandler:(void(^)(BOOL))completion{
    [self.root shortcut];completion(YES);
}
@end
int main(int argc,char **argv){@autoreleasepool{return UIApplicationMain(argc,argv,nil,NSStringFromClass(AppDelegate.class));}}
