"""Checks the actual Android build against the voice and UI source files."""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile,ZIP_STORED
from struct import unpack
import re,sys

root=Path(__file__).resolve().parents[1]
apk=Path(sys.argv[1]) if len(sys.argv)>1 else root/'build/EGO-unsigned.apk'
assert sys.flags.optimize==0
def digest(f):
    with f as inp:
        h=sha256()
        for chunk in iter(lambda: inp.read(1048576),b''):h.update(chunk)
        return h.hexdigest()
with ZipFile(apk) as z:
    items=set(z.namelist())
    assert len(items)==len(z.infolist())
    assert all('..' not in entry.split('/') for entry in items)
    assert not any(n.lower().endswith(('.pass','.jks','.p12','.java','.py','.pem','.log','.mp3','.zip','.env','.keystore','.key','.bak','.txt')) for n in items)
    sounds={'res/raw/'+tone+'_alarm'+str(n)+'.wav' for tone in ('warm','clear') for n in range(4)}
    assert {x for x in items if x.endswith('.wav')}==sounds
    for n in sounds:assert digest(z.open(n))==digest((root/'app'/n).open('rb'))
    local={str(p.relative_to(root/'app')).replace('\\','/'):p for p in (root/'app/assets').rglob('*') if p.is_file()}
    for model in (root/'models').glob('*.onnx'):
        name='assets/'+model.name
        local[name]=model
        info=z.getinfo(name)
        assert info.compress_type==ZIP_STORED
        with apk.open('rb') as fp:
            fp.seek(info.header_offset+26)
            name_length,extra_length=unpack('<HH',fp.read(4))
        assert (info.header_offset+30+name_length+extra_length)%4==0
    for abi in ['arm64-v8a','x86_64','armeabi-v7a','x86']:
        for so in ['libonnxruntime.so','libonnxruntime4j_jni.so']:
            local['lib/'+abi+'/'+so]=root/'ort/jni'/abi/so
    for entry,source in local.items():
        assert digest(z.open(entry))==digest(source.open('rb')),entry
    assert not {n for n in items if n.startswith(('assets/','lib/'))}-local.keys()
    for entry in items-local.keys():z.read(entry)
    data=b'\n'.join(z.read(n) for n in items if n.endswith(('.dex','.js','.html','.css')))
    assert not any(k in data for k in [b'http://127.0.0.1:',b'simulated-unit-test',b'DeviceChecks',b'EngineChecks',b'LayoutChecks',b'FamilyChecks',b'PlanChecks',b'FamilyVoice',b'Android QA fixture',b'fakeCfg('])
    assert all(k in data for k in [b'https://api.deepseek.com',b'deepseek_web_search',b'deepseek_read_url',b'https://platform.deepseek.com/',b'https://api.open-meteo.com',b'AndroidKeyStore',b'top/dana/voice/NativeApp;',b'top/dana/voice/SimpleHome;',b'top/dana/voice/Liquid;',b'simpleHome',b'chooseLayout',b'replayLast',b'playOffline',b'canReplayTurn',b'homeMode',b'top/dana/voice/Family;',b'top/dana/voice/Alerts;',b'top/dana/voice/Planner;',b'top/dana/voice/TalkWidget;'])
    assert all(key in items for key in ('res/drawable/i_replay.xml','res/layout/talk_widget.xml','res/xml/talk_widget.xml','classes.dex'))
    assert not {entry for entry in items if entry.endswith('.raw') and not re.fullmatch(r'assets/(prompts/(warm|clear)_(account|funds|later|microphone|model|network|preview|sample|unclear)|(warm|clear))\.raw',entry)}
    assert not re.search(rb'\bsk-[a-zA-Z0-9]{20,}',data)
    catalog=(root/'app/assets/web/lang.js').read_text('utf8').split(chr(96))[1].strip().splitlines()
    keys=set()
    for line in catalog:
        fields=line.split('|')
        assert len(fields)==4 and all(s.strip() for s in fields) and fields[0] not in keys,fields
        keys.add(fields[0])
    alljava=' '.join(p.read_text('utf8') for p in (root/'app/src').rglob('*.java'))
    need=set(re.findall(r'\b(?:t|note|section|toast|notice|Fail|open)\("([a-zA-Z0-9]+)"\s*[,)]',alljava))
    need.update(prefix+str(k) for prefix in ('starter','seed') for k in range(1,4))
    assert not (need-keys-{'refs','train','turnCost','manage','daily','confirm'}),sorted(need-keys)
    print('CRC and sources OK. Entries:',len(items),'Model, runtime and UI files:',len(local),'Three-language labels:',len(keys))
print('Size',apk.stat().st_size,'SHA-256',digest(apk.open('rb')))
