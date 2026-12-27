'use strict';
const words={};
`hello|今天想聊什么？|قانداق ياردەم بېرەي؟|What’s on your mind?
holdAccept|长按确认|بېسىپ تۇرۇپ جەزملەڭ|Hold to confirm
holdDial|长按打开拨号盘|بېسىپ تۇرۇپ نومۇرنى ئېچىڭ|Hold to open dialer
replay|再听一遍|قايتا ئاڭلاش|Play again
replaying|正在重播|قايتا قويۇۋاتىدۇ|Playing again
retryInfo|将重新发送这个问题，可能产生费用。要继续吗？|بۇ سوئال قايتا يوللىنىدۇ، ھەق كېتىشى مۇمكىن. داۋاملاشتۇرامسىز؟|Resending this question may incur charges. Continue?
homeMode|首页模式|باش بەت شەكلى|Home layout
standardMode|标准对话|ئادەتتىكى سۆھبەت|Standard chat
simpleMode|简洁防误触|ئاددىي ۋە بىخەتەر|Simple with touch protection
standardHint|可以打字、说话、查看对话记录和设置。|خەت يازالايسىز، سۆزلىشەلەيسىز، تارىخ ۋە تەڭشەكلەرنى كۆرەلەيسىز.|Type, speak and access chat history and settings.
simpleHint|大按钮语音对话。长按右上角设置键两秒可切换回来。|چوڭ كۇنۇپكا بىلەن سۆزلىشىڭ. قايتىش ئۈچۈن ئۈستىدىكى تەڭشەك كۇنۇپكىسىنى ئىككى سېكۇنت بېسىپ تۇرۇڭ.|Large voice controls. Hold the settings button for two seconds to switch back.
dailyGroup|家人与日常|ئائىلە ۋە كۈندىلىك ئىشلار|Family and routines
entryGroup|语音与唤醒|ئاۋاز ۋە ئويغىتىش|Voice and wake word
moreGroup|更多设置|باشقا تەڭشەكلەر|More settings
easyBack|返回语音首页|ئاۋاز بېتىگە قايتىش|Back to voice home
holdFamily|长按两秒打开家属设置|ئائىلە تەڭشىكى ئۈچۈن ئىككى سېكۇنت بېسىپ تۇرۇڭ|Hold for 2 seconds for family settings
tapMic|点一下，说给我听|بېسىپ سۆزلەڭ|Tap to talk
easyHint|听到提示音后，用维语说话|سىگنالدىن كېيىن ئۇيغۇرچە سۆزلەڭ|Speak Uyghur after the tone
listenHint|我在听|ئاڭلاۋاتىمەن|I’m listening
stopOnce|停止本次|بۇ قېتىم توختىتىش|Stop this alert
laterFive|5 分钟后再提醒|5 مىنۇتتىن كېيىن ئەسكەرتىش|Remind in 5 minutes
alarmFailed|未能安排，请检查闹钟和通知权限|تەڭشەلمىدى، قوڭغۇراق ۋە ئۇقتۇرۇش ھوقۇقىنى تەكشۈرۈڭ|Not scheduled. Check alarms and notifications.
familyTitle|家属设置|ئائىلە تەڭشىكى|Family settings
familyGuide|先试听维语并确认时间，再设置家人和提醒。联网账号可以稍后配置。|ئاۋاز ۋە ۋاقىتنى تەكشۈرۈپ، ئائىلە ۋە ئەسكەرتىشنى تەڭشەڭ. ھېساباتنى كېيىن قوشسىڭىز بولىدۇ.|Check speech and time, then set up family and reminders. Online access is optional.
voiceCheck|试听维语|ئۇيغۇرچە ئاۋازنى ئاڭلاش|Preview Uyghur
timeBasis|家里用哪套时间|ئۆيدىكى ۋاقىت|Family clock
phoneClock|跟随手机|تېلېفون ۋاقتى|Device time
bjClock|北京时间|بېيجىڭ ۋاقتى|Beijing time
homeClock|家里习惯的时间|ئۆيدىكى ۋاقىت|Home time
nextExample|下次早上 8 点|كېيىنكى ئەتىگەن سائەت 8|Next 8 am
chooseClock|请先选择时间。修改只影响新建的任务。|ۋاقىتنى تاللاڭ. يېڭى ۋەزىپىگىلا تەسىر قىلىدۇ.|Choose the clock for new reminders.
members|家人电话|ئائىلە نومۇرلىرى|Family calls
addMember|添加家人|ئائىلە ئەزاسى قوشۇش|Add family member
aliases|称呼与别名，用逗号分隔|ئىسمى ۋە ئاتىلىشى، پەش بىلەن ئايرىڭ|Name and aliases, comma separated
mobile|中国大陆手机号码|جۇڭگو يانفون نومۇرى|Mainland China mobile number
badMember|请检查号码和称呼。第一项称呼须唯一。|نومۇر ۋە ئىسىمنى تەكشۈرۈڭ. بىرىنچى ئىسىم تەكرارلانمىسۇن.|Check number and aliases. First name must be unique.
memberHint|语音呼叫时需用维文填写第一个称呼。别名可重复，重名时会追问。|بىرىنچى ئىسىم ئۇيغۇرچە بولسۇن. نام تەكرارلانسا قايتا سورايدۇ.|Put the spoken Uyghur name first. Shared aliases trigger a follow-up.
removeMember|移除此家人|ئۆچۈرۈش|Remove contact
practice|练习模式（不会拨号）|سىناق ھالىتى، تېلېفون قىلمايدۇ|Practice only, no calls
direct|语音确认后直接拨号|جەزملەشتۈرگەندىن كېيىن تېلېفون قىلىش|Direct call after voice confirmation
directInfo|仅在已解锁且 EGO 位于前台时生效。旁人也可能确认。多卡手机使用拨号盘。|قۇلۇپ ئېچىق ۋە ئېگو ئالدىدا بولۇشى كېرەك. باشقىلارمۇ جەزملەشتۈرۈۋېتىشى مۇمكىن. كۆپ كارتىدا نومۇر تېرىش بېتى ئېچىلىدۇ.|Only while unlocked in EGO. Others could confirm. Multi-SIM phones open the dialer.
reminders|闹钟与提醒|قوڭغۇراق ۋە ئەسكەرتىش|Alarms and reminders
notifications|通知与响铃|ئۇقتۇرۇش ۋە قوڭغۇراق|Notifications and sound
accurate|精确闹钟权限|توغرا ۋاقىت ھوقۇقى|Exact alarm permission
testTimer|设置 2 分钟测试倒计时|ئىككى مىنۇتلۇق سىناق|Start a 2-minute test
clockFallback|用系统时钟设置（在时钟里取消）|سىستېما سائىتىدە تەڭشەش ۋە بىكار قىلىش|Use system Clock. Cancel there.
noTasks|还没有提醒|ئەسكەرتىش يوق|No reminders
cancelTask|确认取消这项提醒？|بۇ ئەسكەرتىشنى بىكار قىلامسىز؟|Cancel this reminder?
cancelSeries|永久取消每天的提醒？|ھەر كۈنى ئەسكەرتىشنى بىكار قىلامسىز؟|Cancel all future occurrences?
alarmNote|请实际锁屏试听，核对勿扰和省电设置。验证前保留原有闹钟。|ئېكراننى قۇلۇپلاپ سىناڭ، ئاۋاز ۋە توك تەڭشىكىنى تەكشۈرۈڭ. ئەسلىدىكى قوڭغۇراقنى ساقلاڭ.|Test while locked. Check Do Not Disturb and battery settings. Keep existing alarms during testing.
widget|添加桌面语音按钮|ئاساسىي ئېكرانغا قوشۇش|Add home screen button
assistant|系统默认助手|سىستېما ياردەمچىسى|Default assistant
appInfo|应用权限和省电设置|ھوقۇق ۋە توك تەڭشىكى|App permissions and battery
deviceCheck|本机自检|ئۈسكۈنىنى تەكشۈرۈش|Device checks
report|保存脱敏报告|شەخسىي ئۇچۇرسىز دوكلاتنى ساقلاش|Save redacted report
notSet|待设置|تەڭشەلمىدى|Set up
deviceTest|需真机验证|ئۈسكۈنىدە سىناڭ|Test on device
unsupported|当前设备不支持，请尝试手动设置|قوللىمايدۇ، قولدا تەڭشەڭ|Unavailable. Try device settings.
advanced|完整对话、账号与高级设置|تولۇق سۆھبەت، ھېسابات ۋە تەڭشەك|Full chat, account and settings
advancedHint|完整界面可输入中文、管理记录、调整字号和音色。左上角菜单中有设置和网络自检。|تولۇق بەتتە خەنزۇچە يېزىش، سۆھبەت باشقۇرۇش، خەت ۋە ئاۋاز تەڭشەش بار. تىزىملىكتىن تورنى تەكشۈرۈڭ.|Type Chinese, manage history, text size and voice in full chat. Open the menu for settings and network checks.
chats|对话记录|سۆھبەت خاتىرىسى|Chats
new|新对话|يېڭى سۆھبەت|New chat
model|选择模型|مودېل تاللاش|Choose a model
think|深度思考|چوڭقۇر ئويلاش|Deep think
web|联网搜索|توردىن ئىزدەش|Search
thinkShort|思考|ئويلاش|Think
searchShort|搜索|ئىزدەش|Search
wake|免提唤醒|ئاۋاز بىلەن ئويغىتىش|Hands-free
search|搜索对话标题|سۆھبەت نامىنى ئىزدەش|Search chats
voice|语音对话|ئاۋازلىق سۆھبەت|Voice chat
talk|用维语和 EGO 对话|EGO بىلەن ئۇيغۇرچە پاراڭلىشىش|Talk in Uyghur
mic|维语听写|ئۇيغۇرچە ئاۋازنى يېزىققا ئايلاندۇرۇش|Dictate in Uyghur
send|发送|يوللاش|Send
latest|回到底部|ئاخىرىغا چۈشۈش|Jump to latest
add|添加与工具|قوشۇش ۋە قوراللار|Add & tools
message|给 EGO 发消息|EGO غا ئۇچۇر يېزىڭ|Message EGO
hint|重要信息请核实|مۇھىم ئۇچۇرلارنى تەكشۈرۈپ بېقىڭ|Check important information
setup|连接 DeepSeek|DeepSeek قا ئۇلىنىش|Connect DeepSeek
starter1|今日金价|ئالتۇن باھاسى|Gold price
starter2|查天气|ھاۋا رايى|Weather
starter3|查车票|بېلەت باھاسى|Tickets
seed1|今天国内黄金每克多少钱？请标明价格类型和时间。|بۈگۈن دۆلىتىمىزدە بىر گىرام ئالتۇن قانچە يۈەن؟ باھانىڭ تۈرى ۋە ۋاقتىنى ئېيتىپ بېرىڭ.|How much is a gram of gold in China today? Include the time and type of quote.
seed2|库尔勒今天的天气怎么样？|بۈگۈن كورلىدا ھاۋا قانداق؟|What is the weather in Korla today?
seed3|帮我查一下明天从库尔勒到乌鲁木齐的火车票价。|ئەتە كورلىدىن ئۈرۈمچىگە بارىدىغان پويىز بېلىتى قانچە پۇل؟|How much is a train ticket from Korla to Urumqi tomorrow?
home|首页|باش بەت|Home
settings|设置|تەڭشەك|Settings
cancel|取消|بىكار قىلىش|Cancel
ok|确定|جەزملەش|Confirm
close|关闭|تاقاش|Close
back|返回|قايتىش|Back
save|保存|ساقلاش|Save
edit|编辑问题|سوئالنى تەھرىرلەش|Edit prompt
editNote|修改后会替换这轮及之后的对话|ئۆزگەرتسىڭىز بۇ يەردىن كېيىنكى سۆھبەت يېڭىلىنىدۇ|Replaces this turn and all replies after it
retry|重新回答|قايتا جاۋاب بېرىش|Regenerate
copied|已复制|كۆچۈرۈلدى|Copied
copy|复制回答|جاۋابنى كۆچۈرۈش|Copy answer
readAloud|朗读|ئوقۇپ بېرىش|Read aloud
share|分享回答|جاۋابنى ھەمبەھرىلەش|Share answer
citations|引用来源|نەقىل مەنبەلىرى|Citations
results|搜索结果|ئىزدەش نەتىجىسى|Search results
sourceNote|点按可在浏览器中查看网页。日期可能是文章发布时间。|چېكىپ توركۆرگۈچتە كۆرۈڭ. چېسلا ماقالىنىڭ ئېلان قىلىنغان ۋاقتى بولۇشى مۇمكىن.|Tap to open in a browser. Dates may reflect publication time.
unverified|未返回网页来源，实时信息请再核实|تور مەنبەسى يوق. يېڭى ئۇچۇرلارنى قايتا تەكشۈرۈڭ.|No web sources returned. Verify current facts.
truncated|已达本轮输出上限，可发送“继续”|جاۋاب ئۇزۇنلۇق چېكىگە يەتتى. «داۋاملاشتۇرۇڭ» دېسىڭىز بولىدۇ.|Reply limit reached. Ask EGO to continue.
trimmed|接近上下文上限，最早部分未发送|مەزمۇن چېكىگە يەتتى، ئەڭ دەسلەپكى قىسمى يوللانمىدى|Oldest turns omitted near the context limit
older|加载更早的对话|ئىلگىرىكى مەزمۇننى كۆرۈش|Load earlier messages
more|更多操作|تېخىمۇ كۆپ|More actions
noChats|在这里找回以前的对话|بۇرۇنقى سۆھبەتلەرنى بۇ يەردىن تاپالايسىز|Your saved chats will appear here
noResults|没有匹配的对话|ماس سۆھبەت تېپىلمىدى|No matching chats
pin|置顶|ئۈستىگە قويۇش|Pin
unpin|取消置顶|ئۈستىدىن ئېلىش|Unpin
rename|重命名|نامىنى ئۆزگەرتىش|Rename
delete|删除对话|سۆھبەتنى ئۆچۈرۈش|Delete chat
deleteInfo|此对话将从本机永久删除。|بۇ سۆھبەت بۇ ئۈسكۈنىدىن مەڭگۈلۈك ئۆچۈرۈلىدۇ.|Permanently delete this chat from this device?
clearChats|清空全部对话|بارلىق سۆھبەتلەرنى تازىلاش|Clear all chats
clearInfo|删除本机的全部对话记录。密钥、设置和用量统计会保留。|بۇ ئۈسكۈنىدىكى سۆھبەتلەر ئۆچۈرۈلىدۇ. ئاچقۇچ، تەڭشەك ۋە ئىشلىتىش خاتىرىسى ساقلىنىدۇ.|Permanently delete all local chats? Your key, settings and usage records will remain.
temp|临时对话|ۋاقىتلىق سۆھبەت|Temporary chat
tempNote|切换后开始新对话。临时内容不会保存到本机历史。|ئالماشتۇرغاندا يېڭى سۆھبەت باشلىنىدۇ. ۋاقىتلىق سۆھبەت ساقلانمايدۇ.|Starts a new chat. Temporary chats won’t be saved locally.
history|保存对话记录|سۆھبەت خاتىرىسىنى ساقلاش|Save chat history
historyInfo|记录加密保存在本机。清掉后台后，下次默认进入新对话。手动打开旧对话才会继续发送其上下文。更改此项将开启新对话。|سۆھبەت بۇ ئۈسكۈنىدە شىفىرلىنىپ ساقلىنىدۇ. ئارقا سۇپىدىن ياپقاندىن كېيىن يېڭى سۆھبەت ئېچىلىدۇ. پەقەت ئۆزىڭىز ئاچقان كونا سۆھبەتنىڭ مەزمۇنى يوللىنىدۇ. بۇ تەڭشەكنى ئۆزگەرتسىڭىز يېڭى سۆھبەت باشلىنىدۇ.|Chats are encrypted on this device. Clearing the app starts a new chat next time. Only a chat you reopen sends its history. Changing this setting starts a new chat.
attachment|附加内容|قوشۇمچە مەزمۇن|Attach
picture|选择图片|رەسىم تاللاش|Choose image
pictureInfo|用 Flash 看图，发送前压缩|رەسىم كىچىكلىتىلىپ Flash قا يوللىنىدۇ|Compressed before sending to Flash
document|选择文本文件|تېكىست ھۆججىتىنى تاللاش|Choose text file
documentInfo|UTF-8 文本 · 最大 400 KB|UTF-8 تېكىست · 400 KB غىچە|UTF-8 text · Up to 400 KB
attachNote|附加内容随问题发送至 DeepSeek。图片只用于本轮，本机不保存原图。不要上传证件或敏感信息。|قوشۇمچە مەزمۇن سوئال بىلەن DeepSeek قا يوللىنىدۇ. رەسىم پەقەت مۇشۇ قېتىم ئىشلىتىلىدۇ، ئەسلى رەسىم ساقلانمايدۇ. مەخپىي ئۇچۇر يوللىماڭ.|Attachments go to DeepSeek with your question. Images are used for one turn and the original is not saved. Avoid sensitive content.
describe|请解释这份内容。|بۇ مەزمۇننى چۈشەندۈرۈپ بېرىڭ.|Please explain this attachment.
remove|移除|ئېلىۋېتىش|Remove
flash|日常对话、看图和联网搜索|كۈندىلىك سۆھبەت، رەسىم ۋە توردىن ئىزدەش|Everyday chat, images and web search
pro|适合复杂问题，切换后关闭搜索|مۇرەككەپ سوئاللارغا ماس. ئىزدەش ئېتىلىدۇ|For complex questions. Turns search off.
modelInfo|两款模型均支持 1M 上下文。开启联网时使用 Flash，是否搜索由模型判断。|ھەر ئىككىسى 1M توكېنغىچە قوللايدۇ. توردىن ئىزدەشتە Flash ئىشلىتىلىدۇ، ئىزدەشنى مودېل بەلگىلەيدۇ.|Both models support 1M context. Search uses Flash, which decides when to look things up.
thinkInfo|复杂问题会花更多时间和 Token|مۇرەككەپ سوئالغا تېخىمۇ كۆپ ۋاقىت ۋە توكېن كېتىدۇ|Can use more time and tokens
webInfo|按需查询公开网页，阅读消息中的公开链接并显示来源|زۆرۈر بولغاندا توردىن ئىزدەپ، ئۇچۇردىكى ئاممىۋى ئۇلانمىلارنى ئوقۇيدۇ ۋە مەنبەنى كۆرسىتىدۇ|Search public pages, read public links in messages and show sources
diagnose|检查网络连接|تور ئۇلىنىشىنى تەكشۈرۈش|Check connection
connectionOK|连接正常|ئۇلىنىش نورمال|Connected
connectionNoKey|网络正常，尚未连接密钥|تور نورمال، ئاچقۇچ ئۇلانمىدى|Reachable. No key linked.
dns|无法解析域名。请检查手机或模拟器的 DNS 设置。|تور نامىنى تاپالمىدى. DNS تەڭشىكىنى تەكشۈرۈڭ.|Could not resolve the host. Check DNS on your device or emulator.
timeout|连接超时。请换个网络重试。|ئۇلىنىش ۋاقتى ئۆتۈپ كەتتى. باشقا توردا سىناڭ.|Connection timed out. Try another network.
route|无法连接到服务器。请检查联网权限和当前网络。|مۇلازىمېتىرغا ئۇلىنالمىدى. تورنى ۋە تور ئىجازىتىنى تەكشۈرۈڭ.|Server unreachable. Check network access and permissions.
tls|无法建立安全连接。请检查自动日期和时间，或换个网络。|بىخەتەر ئۇلىنالمىدى. ئاپتوماتىك ۋاقىتنى تەكشۈرۈڭ ياكى باشقا توردا سىناڭ.|Secure connection failed. Check automatic date and time, or try another network.
stale|天气时间与设备不符。请检查手机时间，稍后再试。|ھاۋا رايى ئۇچۇرىنىڭ ۋاقتى ماس كەلمىدى. سائەتنى تەكشۈرۈپ قايتا سىناڭ.|Forecast time differs from the device clock. Check the time and try again.
korla|库尔勒|كورلا|Korla
weatherPreview|试听维语天气|ھاۋا رايىنى ئۇيغۇرچە ئاڭلاش|Hear the weather in Uyghur
recheck|正在刷新天气，请更新后再点试听|ھاۋا رايى يېڭىلانغاندىن كېيىن قايتا بېسىڭ|Refreshing the weather. Tap to listen again when ready.
timeCorrected|设备时间有偏差。EGO 已临时采用两项服务核对过的时间，请开启系统自动日期和时间。|ئۈسكۈنىنىڭ سائىتى توغرا ئەمەس. EGO ئىككى مۇلازىمەت ئارقىلىق ۋاقىتنى تەكشۈردى. ئاپتوماتىك ۋاقىتنى ئېچىڭ.|The device clock differs from two online services. EGO is temporarily using their time. Enable automatic date and time.
weatherUnavailable|天气数据不可用，请检查网络和手机时间|ھاۋا رايى ئۇچۇرىنى ئالغىلى بولمىدى، تور ۋە سائەتنى تەكشۈرۈڭ|Weather data unavailable. Check your network and clock.
diagnosticNote|检查 DeepSeek 接口和库尔勒天气。已连接时会查询余额。不会发送聊天内容、录音或设备定位，也不调用模型。|DeepSeek ۋە كورلا ھاۋا رايى مۇلازىمىتىنى تەكشۈرىدۇ. ئاچقۇچ ئۇلانغان بولسا قالدۇقنى تەكشۈرىدۇ. سۆھبەت، ئاۋاز ۋە ئورۇن يوللانمايدۇ، مودېل چاقىرىلمايدۇ.|Check DeepSeek and Korla weather. A linked key is used to check your balance. No chat content, voice or device location is sent. No model call is made.
testNow|开始检查|تەكشۈرۈشنى باشلاش|Run checks
testAgain|重新检查|قايتا تەكشۈرۈش|Run again
webFlash|已切换至支持搜索的 Flash|ئىزدەشنى قوللايدىغان Flash قا ئالماشتۇرۇلدى|Switched to Flash for web search
context|上下文窗口|سۆھبەت سىغىمى|Context window
contextInfo|上限 1,048,576 Token，包含输入、搜索资料、思考和输出。读数取自最近一次 API 用量，下一轮会预留回答空间。只有当前对话会带入。|كىرگۈزۈش، ئىزدەش، ئويلاش ۋە جاۋاب جەمئىي 1,048,576 توكېنغىچە. سان ئاخىرقى API خاتىرىسىدىن ئېلىنىدۇ. كېيىنكى جاۋابقا ئورۇن قالدۇرۇلىدۇ. پەقەت ھازىرقى سۆھبەت يوللىنىدۇ.|Up to 1,048,576 tokens including input, search, reasoning and output. The meter uses the last API response. Space is reserved for a reply. Only this chat is sent.
account|DeepSeek 账号|DeepSeek ھېساباتى|DeepSeek account
openPlatform|登录 DeepSeek 开放平台|DeepSeek ئوچۇق سۇپىسىغا كىرىش|Sign in to DeepSeek Platform
manageKeys|前往官方密钥页|رەسمىي ئاچقۇچ بېتى|Manage API keys
browser|在浏览器中打开|توركۆرگۈچتە ئېچىش|Open in browser
portalInfo|官方网页用于登录、查看全账号账单和创建密钥。网页登录与 API 授权分开。首次使用请将密钥粘贴到下方，验证后会加密保存在本机。|رەسمىي تور بەتتە ھېساباتقا كىرىپ، چىقىمنى كۆرەلەيسىز ۋە ئاچقۇچ قۇرالايسىز. API ئۈچۈن ئاچقۇچنى بىر قېتىم چاپلاڭ. دەلىللەنگەندىن كېيىن ئۈسكۈنىدە شىفىرلىنىپ ساقلىنىدۇ.|Sign in on the official site for bills and API keys. Website sign-in and API access are separate. Paste a key once to verify and store it encrypted on this device.
addKey|粘贴并验证 API Key|API ئاچقۇچىنى چاپلاپ دەلىللەش|Paste & verify API key
replaceKey|更换 API Key|API ئاچقۇچىنى ئالماشتۇرۇش|Replace API key
unlink|移除本机密钥|ئۈسكۈنىدىكى ئاچقۇچنى ئۆچۈرۈش|Remove local key
unlinkInfo|此设备将停止使用这个密钥。不会删除平台账户或撤销云端密钥。|بۇ ئۈسكۈنە ئاچقۇچنى ئىشلەتمەيدۇ. سۇپىدىكى ھېسابات ۋە ئاچقۇچ ئۆچۈرۈلمەيدۇ.|Stops using this key on this device. Does not revoke it or delete your account.
checking|正在验证…|دەلىللىنىۋاتىدۇ…|Checking…
linked|密钥已连接|ئاچقۇچ ئۇلاندى|Key connected
removedKey|已移除本机密钥|ئاچقۇچ ئۆچۈرۈلدى|Local key removed
updated|已更新|يېڭىلاندى|Updated
balance|可用余额|قالدۇق پۇل|Available balance
refresh|刷新|يېڭىلاش|Refresh
usage|用量与费用|ئىشلىتىش ۋە چىقىم|Usage & costs
day|今天|بۈگۈن|Today
month|本月|بۇ ئاي|Month
all|累计|جەمئىي|All time
inTok|输入 Token|كىرگۈزۈلگەن توكېن|Input tokens
outTok|输出 Token|چىقىرىلغان توكېن|Output tokens
cached|缓存命中|غەملەكتىن ئوقۇلغان|Cached tokens
requests|调用次数|چاقىرىش سانى|API calls
estimate|预估费用|مۆلچەر چىقىم|Estimated cost
webCount|搜索次数|ئىزدەش قېتىم سانى|Searches
week|近 7 天 · Token|يېقىنقى 7 كۈن · توكېن|Last 7 days · Tokens
recent|最近调用|يېقىنقى چاقىرىشلار|Recent calls
price|查看官方价格|رەسمىي باھا جەدۋىلى|Official pricing
bill|查看官方账单|رەسمىي چىقىم خاتىرىسى|Official billing
costInfo|余额来自 DeepSeek。统计只含本版 EGO 在本机收到用量的请求，包括不同密钥。按 2026-12-26 人民币标价、缓存命中及北京时间工作日高峰估算，未扣赠金或节假日优惠。中途取消可能漏计，实际以平台账单为准。|قالدۇق پۇل DeepSeek دىن ئېلىنىدۇ. بۇ نەشرىدە مۇشۇ ئۈسكۈنىدە قايتقان بارلىق ئاچقۇچلارنىڭ ئىشلىتىش سانىلا ھېسابلىنىدۇ. 2026-12-26 دىكى يۈەن باھاسى ۋە بېيجىڭ ۋاقتى بويىچە مۆلچەرلىنىدۇ. سوۋغات پۇل ۋە بايرام ئېتىبارى چىقىرىلمىدى. ئەمەلدىن قالدۇرۇلغان تەلەپلەر كەم ھېسابلىنىشى مۇمكىن. رەسمىي ھېسابنى ئاساس قىلىڭ.|Balance comes from DeepSeek. Local totals include all keys and only requests reporting usage in this version. Estimated at Dec 26, 2026 CNY rates with caching and Beijing weekday peak hours. Holidays, credits and interrupted streams can affect totals. Check the official bill.
noUsage|还没有用量记录|ئىشلىتىش خاتىرىسى يوق|No usage yet
appearance|外观与字号|كۆرۈنۈش ۋە خەت چوڭلۇقى|Appearance & text
lang|语言|تىل|Language
auto|跟随系统|سىستېما|System
light|明亮|يورۇق|Light
dark|黑夜|قاراڭغۇ|Dark
theme|主题|ئۇسلۇب|Theme
font|字号|خەت چوڭلۇقى|Text size
preview|示例|ئۈلگە|Preview
previewText|早上好！今天有什么想问的？|خەيرلىك ئەتىگەن! بۈگۈن نېمىنى سورىماقچى؟|Good morning! What would you like to ask?
haptic|触感反馈|تەۋرىنىش ئىنكاسى|Haptic feedback
motion|动态效果|ھەرىكەت ئۈنۈمى|Motion effects
sound|维语语音与唤醒|ئۇيغۇرچە ئاۋاز ۋە ئويغىتىش|Uyghur voice & wake word
tone|朗读音色|ئوقۇش ئاۋازى|Voice
renderer|渲染方式|كۆرسىتىش ئۇسۇلى|Renderer
rendererInfo|原生模式适合模拟器和网页组件不稳定的设备。|ئەسلى شەكىل تەقلىدلىگۈچ ۋە تور بەت زاپچاسلىرى مۇقىم بولمىغان ئۈسكۈنىلەرگە ماس كېلىدۇ.|Native mode is useful on emulators or devices with an unstable WebView.
rendererChange|切换会重新加载界面，未发送的文字将清空。设置和已保存的对话会保留。|كۆرۈنۈش قايتا يۈكلىنىدۇ. يوللانمىغان تېكىست ئۆچۈرۈلىدۇ. تەڭشەك ۋە ساقلانغان سۆھبەت ساقلىنىدۇ.|Switching reloads the interface and clears unsent text. Your settings and saved chats stay on this device.
native|原生|ئەسلى|Native
glass|玻璃|ئەينەك|Glass
switchWeb|使用玻璃界面|ئەينەك شەكلىگە ئالماشتۇرۇش|Switch to Glass
switchNative|使用原生界面|ئەسلى شەكىلگە ئالماشتۇرۇش|Switch to Native
clear|清晰|راۋان|Clear
warm|温和|مۇلايىم|Warm
speed|语速|ئوقۇش سۈرئىتى|Speed
playTest|试听音色|ئاۋازنى سىناش|Preview voice
autoRead|自动朗读文字回复|يېزىقچە جاۋابنى ئاپتوماتىك ئوقۇش|Read text replies aloud
autoReadInfo|维语由本机模型朗读，中英文使用系统语音|ئۇيغۇرچە يەرلىك مودېلدا، خەنزۇچە ۋە ئىنگلىزچە سىستېما ئاۋازىدا ئوقۇلىدۇ|On-device Uyghur voice, system voices for Chinese and English
follow|连续语音对话|ئۈزلۈكسىز سۆھبەت|Continuous conversation
followInfo|回答后听到提示音就可继续问。安静 10 秒后结束本轮。|جاۋابتىن كېيىن سىگنالنى ئاڭلاپ داۋاملىق سوراڭ. 10 سېكۇنت جىم تۇرسا توختايدۇ.|Ask again after the tone. Ends after 10 seconds of silence.
wakeWord|唤醒词|ئويغىتىش سۆزى|Wake word
yourWord|已录入个人唤醒词|شەخسىي سۆز ساقلانغان|Personal wake phrase
sample|听默认唤醒词|ئويغىتىش سۆزىنى ئاڭلاش|Hear default phrase
enroll|录入自己的唤醒词|ئويغىتىش سۆزىنى خاتىرىلەش|Record a wake phrase
trainInfo|选一句 0.5–2.5 秒的短语。听到提示音后说一遍，重复三次。在本机保存声音特征，不保存原录音。|0.5 دىن 2.5 سېكۇنتقىچە قىسقا بىر سۆزنى تاللاڭ. ھەر بىر سىگنالدىن كېيىن بىر قېتىم، جەمئىي ئۈچ قېتىم ئېيتىڭ. پەقەت ئاۋاز ئالاھىدىلىكى ئۈسكۈنىدە ساقلىنىدۇ.|Choose a short phrase lasting 0.5–2.5 seconds. Say it once after each tone, three times. Only local voice features are kept.
phraseName|显示名称（选填）|كۆرسىتىش نامى (ئىختىيارىي)|Display name (optional)
startTrain|开始录入|باشلاش|Start recording
resetWake|恢复默认唤醒词|ئەسلى سۆزنى ئىشلىتىش|Restore default
resetInfo|将删除本机的个人唤醒模板。|بۇ ئۈسكۈنىدىكى شەخسىي ئويغىتىش سۆزى ئۆچۈرۈلىدۇ.|Deletes your personal wake template from this device.
trainOK|录入成功|خاتىرىلەندى|Phrase saved
sens|唤醒灵敏度|ئويغىتىش سەزگۈرلۈكى|Sensitivity
low|低|تۆۋەن|Low
medium|标准|نورمال|Normal
high|高|يۇقىرى|High
wakeInfo|开启后说出唤醒词，稍停，听到 EGO 回应再用维语提问。麦克风会持续在本机检测，可能误触发并耗电。可随时从应用或通知停止。清后台、重启或系统中止后需重新开启。|ئاچقاندىن كېيىن ئويغىتىش سۆزىنى ئېيتىپ سەل كۈتۈڭ. EGO جاۋاب بەرگەندە ئۇيغۇرچە سوراڭ. مىكروفون يەرلىكتە توختىماي ئىشلەيدۇ، خاتا ئويغىنىشى ۋە توك سەرپ قىلىشى مۇمكىن. ئەپ ياكى ئۇقتۇرۇشتىن توختىتىڭ. ئەپ يېپىلسا قايتا ئېچىڭ.|Say the phrase, pause, then ask in Uyghur after EGO responds. Local microphone monitoring uses battery and can trigger by mistake. Stop here or in the notification. Re-enable after task removal, restart or system shutdown.
startWake|开启免提唤醒|ئاۋاز بىلەن ئويغىتىشنى ئېچىش|Enable hands-free
endWake|停止免提唤醒|ئاۋاز بىلەن ئويغىتىشنى توختىتىش|Turn off hands-free
voicePrivacy|维语识别和朗读在本机进行。计时和家人电话等指令由本机处理。联网问答会发送转写文字和当前上下文，可能产生费用。请先征得使用者同意。|ئۇيغۇرچە ئاۋاز تونۇش ۋە ئوقۇش ئۈسكۈنىدە بولىدۇ. ئائىلە بۇيرۇقلىرى ئۈسكۈنىدە بىر تەرەپ قىلىنىدۇ. توردا سوئال ۋە سۆھبەت مەزمۇنى DeepSeek قا يوللىنىدۇ. ئىزدەش چىقىمنى ئاشۇرۇشى مۇمكىن. ئىشلەتكۈچىنىڭ رازىلىقىنى ئېلىڭ.|Uyghur recognition and speech run locally. Home commands stay local. Online questions send text and chat context to DeepSeek. Search can increase costs. Get the speaker’s consent.
speakNow|开始说话|سۆزلەشنى باشلاش|Start speaking
prefs|回答偏好|جاۋاب مايىللىقى|Response preferences
style|回答详细程度|جاۋاب تەپسىلاتى|Response style
short|简短|قىسقا|Brief
balanced|适中|مۇۋاپىق|Balanced
detail|详细|تەپسىلىي|Detailed
custom|自定义指令|خاس كۆرسەتمە|Custom instructions
customHint|例如，先说结论，用简单的话解释。|مەسىلەن، ئاۋۋال نەتىجىنى ئېيتىپ، ئاسان چۈشەندۈرۈڭ.|Example: Start with the answer and explain in simple words.
customNote|这段文字会随每次问答发送，不要填写敏感信息。|بۇ يېزىق ھەر بىر سوئال بىلەن يوللىنىدۇ. مەخپىي ئۇچۇر يازماڭ.|Sent with each question. Keep sensitive details out.
privacy|数据与隐私|سانلىق مەلۇمات ۋە مەخپىيەتلىك|Data & privacy
quiet|隐藏屏幕预览|ئېكران كۆرۈنۈشىنى يوشۇرۇش|Hide previews
quietInfo|限制截图和最近任务缩略图|ئېكران تۇتۇش ۋە يېقىنقى كۆرۈنۈشنى چەكلەش|Block screenshots and recent-app thumbnails
about|关于 EGO|EGO ھەققىدە|About EGO
offline|维语语音在本机运行，无需额外的语音服务密钥。声音为合成语音，可能有误读。问答和搜索由 DeepSeek 提供，库尔勒天气优先使用 Open-Meteo 市区坐标，不读取定位。|ئۇيغۇرچە ئاۋاز ئۈسكۈنىدە ئىشلەيدۇ، باشقا ئاچقۇچ كېرەك ئەمەس. بىرىكتۈرۈلگەن ئاۋاز خاتا ئوقۇشى مۇمكىن. جاۋاب ۋە ئىزدەشنى DeepSeek تەمىنلەيدۇ. كورلا ھاۋا رايى ئۈچۈن Open-Meteo شەھەر كوئوردىناتىنى ئىشلىتىدۇ، ئورنىڭىز ئوقۇلمايدۇ.|Uyghur speech runs locally without a separate service key. The synthetic voices can mispronounce words. Answers and searches use DeepSeek. Local weather uses Korla city coordinates via Open-Meteo, never device location.
license|开放许可与致谢|ئىجازەتنامە ۋە تەشەككۈر|Licenses & credits
personal|仅限个人非商业使用|پەقەت شەخسىي، سودا بولمىغان ئىشلىتىش|Personal, noncommercial use
stop|停止|توختىتىش|Stop
prepare|正在准备|تەييارلىنىۋاتىدۇ|Getting ready
armed|等待唤醒|ئويغىتىشنى كۈتۈۋاتىدۇ|Waiting for wake word
training|听提示音后说话|سىگنالدىن كېيىن سۆزلەڭ|Speak after the tone
ready|我在听|ئاڭلاۋاتىمەن|I’m here
listen|请用维语说话|ئۇيغۇرچە سۆزلەڭ|Speak in Uyghur
transcribe|正在本机识别|ئۈسكۈنىدە تونۇۋاتىدۇ|Transcribing locally
fetch|正在回答|جاۋاب تەييارلىنىۋاتىدۇ|Preparing answer
thinking|正在思考|ئويلىنىۋاتىدۇ|Thinking
searching|正在搜索网页|توردىن ئىزدەۋاتىدۇ|Searching the web
weather|查询库尔勒天气|كورلا ھاۋا رايىنى ئىزدەۋاتىدۇ|Checking Korla weather
synth|正在准备朗读|ئوقۇشقا تەييارلىنىۋاتىدۇ|Preparing voice
speak|正在朗读|ئوقۇۋاتىدۇ|Speaking
listeningHint|停顿后自动识别|توختىغاندا ئاپتوماتىك تونۇيدۇ|Pause when you’re done
local|本机处理|ئۈسكۈنىدە بىر تەرەپ قىلىش|On device
error|未能完成|تاماملانمىدى|Could not finish
needKey|请先连接 DeepSeek API Key|ئاۋۋال DeepSeek ئاچقۇچىنى ئۇلاڭ|Connect a DeepSeek API key first
badKey|密钥不可用，请验证或更换|ئاچقۇچنى تەكشۈرۈڭ ياكى ئالماشتۇرۇڭ|Verify or replace your API key
noMoney|DeepSeek 可用余额不足|DeepSeek قالدۇقى يېتەرلىك ئەمەس|Insufficient DeepSeek balance
rate|请求较多，请稍后再试|تەلەپ كۆپ، سەل تۇرۇپ قايتا سىناڭ|Rate limit reached. Try again shortly.
network|连接失败或超时，请检查网络|ئۇلىنىش مەغلۇپ بولدى. تورنى تەكشۈرۈڭ|Connection failed or timed out. Check your network.
server|服务暂时不可用，请稍后再试|مۇلازىمەت ۋاقتىنچە يوق، سەل تۇرۇپ قايتا سىناڭ|Service unavailable. Try again shortly.
keyStore|无法打开安全存储，请重新连接密钥|بىخەتەر ساقلاشنى ئاچقىلى بولمىدى، ئاچقۇچنى قايتا ئۇلاڭ|Could not access secure storage. Reconnect your key.
storeError|本机记录读取或保存失败|خاتىرىنى ئوقۇش ياكى ساقلاش مەغلۇپ بولدى|Could not read or save local data
noSpace|本机空间不足，请预留至少 1 GB|بوشلۇق يېتىشمىدى، كەم دېگەندە 1 GB بوشىتىڭ|Free at least 1 GB of space
permission|请允许麦克风权限|مىكروفونغا ئىجازەت بېرىڭ|Allow microphone access
micError|请检查麦克风权限及其他应用占用|مىكروفون ئىجازىتىنى تەكشۈرۈڭ|Check microphone access and other recording apps
playError|播放失败，请检查媒体输出|ئاۋاز چىقىرىشنى تەكشۈرۈڭ|Check audio output
onlyUg|这段内容没有可朗读的维文|ئوقۇغىلى بولىدىغان ئۇيغۇرچە تېكىست يوق|No readable Uyghur text
noTts|请检查系统朗读设置，安装对应语言的离线语音|سىستېما تەڭشىكىدىن تورسىز ئاۋازنى قاچىلاڭ|Check speech settings and install an offline voice for this language
emptyMic|没有听清，请靠近麦克风重试|ئېنىق ئاڭلىيالمىدىم، قايتا سۆزلەڭ|No clear speech. Move closer and retry.
trainFail|录音太短或差异较大，请在安静处重录|ئاۋاز قىسقا ياكى پەرق چوڭ، تىنچ جايدا قايتا سىناڭ|Phrases too short or too different. Try a quiet room.
stopFirst|请先停止当前任务|ئاۋۋال ھازىرقى ۋەزىپىنى توختىتىڭ|Stop the current task first
busy|正在处理上一条请求|ئالدىنقى تەلەپ بىر تەرەپ قىلىنىۋاتىدۇ|Still processing the last request
memory|内存不足，请关闭其他应用|ئىچكى ساقلىغۇچ يېتىشمىدى|Not enough memory. Close other apps.
modelError|本机语音模型无法运行，请检查空间和设备兼容性|ئاۋاز مودېلى ئىشلىمىدى، بوشلۇق ۋە ئۈسكۈنىنى تەكشۈرۈڭ|Cannot run the voice model. Check storage and device compatibility.
empty|没有收到完整回答|تولۇق جاۋاب كەلمىدى|No complete answer received
limit|回答超过上限，请缩短问题再试|جاۋاب چەكتىن ئاشتى، سوئالنى قىسقارتىڭ|Reply exceeded the limit. Shorten your question.
contextFull|上下文过长，请新建对话|مەزمۇن بەك ئۇزۇن، يېڭى سۆھبەت ئېچىڭ|Context is full. Start a new chat.
toolHistory|无法继续工具上下文，请开新对话|يېڭى سۆھبەت ئېچىڭ|Please start a new chat
unsupportedWeb|接口暂不支持本次搜索，请查看模型设置|ئىزدەشنى قوللىمىدى، مودېلنى تەكشۈرۈڭ|Search unavailable. Check your model settings.
request|请求未被接受，请检查模型与输入|تەلەپ قوبۇل قىلىنمىدى، مودېل ۋە سوئالنى تەكشۈرۈڭ|Request rejected. Check model and input.
restricted|服务未能提供这条回答|مۇلازىمەت بۇ سوئالغا جاۋاب بەرمىدى|The service could not provide this answer
interrupted|连接中断，请重试|ئۇلىنىش ئۈزۈلدى، قايتا سىناڭ|Disconnected. Try again.
badReply|服务返回的数据不完整|قايتقان سانلىق مەلۇمات تولۇق ئەمەس|Incomplete API response
generalError|本次操作未完成，请重试|تاماملانمىدى، قايتا سىناڭ|Could not finish. Please retry.
fileError|无法读取文件，请换一份试试|ھۆججەتنى ئوقۇيالمىدى، ئالماشتۇرۇپ بېقىڭ|Cannot read this file. Try another one.
tooLarge|内容太大，请分段发送|مەزمۇن بەك چوڭ، بۆلۈپ يوللاڭ|Content too large. Send smaller parts.
browserMissing|未找到浏览器|توركۆرگۈچ تېپىلمىدى|No web browser installed
networkNotice|问答需要联网，语音识别和朗读在本机运行。|جاۋاب ئېلىش ئۈچۈن تور كېرەك. ئاۋازنى تونۇش ۋە ئوقۇش ئۈسكۈنىدە ئىجرا بولىدۇ.|Answers require internet. Voice input and read-aloud run on this device.
firstUse|第一次使用语音|تۇنجى قېتىم ئاۋاز ئىشلىتىش|Before you talk
linkedShort|已连接|ئۇلاندى|Connected
cachedAt|余额更新于|قالدۇق يېڭىلانغان ۋاقىت|Balance updated
stopInfo|先停止当前任务，再开始新对话。|يېڭى سۆھبەت باشلاشتىن بۇرۇن ھازىرقى ئىشنى توختىتىڭ.|Stop the current task to start a new chat.
tempOff|退出临时对话|ۋاقىتلىق سۆھبەتتىن چېكىنىش|Leave temporary chat
costUnit|人民币|خەلق پۇلى|CNY
noSource|网页来源|تور مەنبەسى|Web sources
wordsUsed|最近一轮用量|ئاخىرقى قېتىملىق ئىشلىتىش|Latest request
filePending|正在准备文件…|ھۆججەت تەييارلىنىۋاتىدۇ…|Preparing file…
chooseLang|界面语言|كۆرۈنۈش تىلى|App language
ugReply|用维语回答并朗读|ئۇيغۇرچە جاۋاب بېرىپ ئوقۇپ بېرىش|Answer aloud in Uyghur
ugReplyInfo|输入中文或英文，也会用维语回答并自动播放。语音对话始终用维语。|خەنزۇچە ياكى ئىنگلىزچە يازسىڭىزمۇ ئۇيغۇرچە جاۋاب بېرىپ ئوقۇپ بېرىدۇ. ئاۋازلىق سۆھبەت دائىم ئۇيغۇرچە بولىدۇ.|Even if you type in Chinese or English, EGO replies in Uyghur and reads it aloud. Voice chats always use Uyghur.
voiceHelp|点蓝色声波开始对话，或点麦克风先听写再发送。|كۆك ئاۋاز دولقۇنىنى بېسىپ سۆھبەت باشلاڭ ياكى مىكروفوننى بېسىپ ئاۋۋال ئاۋازنى خەتكە ئايلاندۇرۇڭ.|Tap the blue sound wave to talk, or the mic to dictate before sending.
newVersion|版本|نەشرى|Version
textWelcome|输入问题，或用维语和我说话。|سوئالىڭىزنى يېزىڭ ياكى ماڭا ئۇيغۇرچە سۆزلەڭ.|Type a question or speak to me in Uyghur.
terms|隐私与数据处理|مەخپىيەتلىك ۋە سانلىق مەلۇمات|How your data is used
dataNote|发送时，问题、附件和当前对话的上下文会交给 DeepSeek 处理。搜索结果和回答可能有误。原始录音不上传也不保留。保存的对话和密钥仅加密存放在本机。移除密钥不会退出官方网页，退出账号请在官方页面操作。|سوئال، قوشۇمچە ھۆججەت ۋە ھازىرقى سۆھبەتنىڭ مەزمۇنى DeepSeek كە يوللىنىدۇ. ئىزدەش نەتىجىسى ۋە جاۋاب خاتا بولۇشى مۇمكىن. ئەسلى ئاۋاز يوللانمايدۇ ۋە ساقلانمايدۇ. سۆھبەت خاتىرىسى ۋە ئاچقۇچ مەخپىيلەشتۈرۈلۈپ ئۈسكۈنىدىلا ساقلىنىدۇ. ئاچقۇچنى ئۆچۈرسىڭىز رەسمىي تور بەتتىن چېكىنمەيسىز. ھېسابتىن تور بەتتە چېكىنىڭ.|Your question, attachments and current conversation context go to DeepSeek. Search results and replies may be wrong. Raw voice recordings are neither uploaded nor saved. Saved chats and keys are encrypted on this device. Removing a key leaves the official website session intact. Sign out on the official page.
keep|保留|ساقلاپ قېلىش|Keep
settingSaved|已保存|ساقلاندى|Saved
readWarn|识别和朗读可能出错。金额、日期、出行和重要安排请核对来源。|تونۇش ۋە ئوقۇشتا خاتالىق بولۇشى مۇمكىن. پۇل، ۋاقىت ۋە مۇھىم پىلانلارنى مەنبە بىلەن سېلىشتۇرۇڭ.|Speech can make mistakes. Check prices, dates and travel details at the source.
copyCode|复制代码|كودنى كۆچۈرۈش|Copy code
thinkingOff|关闭深度思考|چوڭقۇر ئويلاشنى تاقاش|Turn off deep thinking
enable|开启|ئېچىش|On
disable|关闭|تاقاش|Off
`.trim().split('\n').forEach(line=>{const [k,...s]=line.split('|');words[k]=s;});
