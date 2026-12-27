from pathlib import Path
import zipfile as z, sys
out=Path(sys.argv[1])
with z.ZipFile(out/'stage.apk') as resources, z.ZipFile(out/'payload.apk','w') as apk:
 for item in resources.infolist():
    apk.writestr(item.filename,resources.read(item),compress_type=item.compress_type)
 for dex in (out/'dex').glob('*.dex'):apk.write(dex,dex.name,z.ZIP_DEFLATED)
 for so in Path('ort/jni').glob('*/*.so'):apk.write(so,'lib/'+so.parent.name+'/'+so.name,z.ZIP_DEFLATED)
 for f in Path('models').glob('*.onnx'):
    apk.write(f,'assets/'+f.name,z.ZIP_STORED)
 for name in ('listen','warm','clear'):
    assert apk.getinfo('assets/'+name+'.onnx').file_size>100000000
 for voice in ('clear','warm'):
    for message in ('network','unclear','account','funds','later','model','microphone','sample','preview'):
       assert apk.getinfo('assets/prompts/'+voice+'_'+message+'.raw').file_size>=20000
 for name in ('ego.bin','words.bin','warm.raw','clear.raw'):
    assert apk.getinfo('assets/'+name).file_size>16000
 for name in ('app.js','sheets.js','events.js','icons.js','index.html','lang.js','arabic.ttf','style.css','detail.css','notices.js','drop.svg'):
    assert apk.getinfo('assets/web/'+name).file_size>500
 assert len(apk.namelist())==len(set(apk.namelist()))
 assert apk.getinfo('resources.arsc').compress_type==0
