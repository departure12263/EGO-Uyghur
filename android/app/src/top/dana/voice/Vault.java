package top.dana.voice;
import android.content.*;
import android.security.keystore.*;
import android.util.AtomicFile;
import android.util.Base64;
import java.io.*;
import java.util.*;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.json.*;
import static top.dana.voice.J.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Vault {
    final Context context;
    final SharedPreferences p,totals;
    final File folder;
    final LinkedHashMap<String,JSONObject> index=new LinkedHashMap<>();
    static final String KEY="DanaLocalApiKey";
    Vault(Context c){
        context=c.getApplicationContext();
        p=c.getSharedPreferences("dana",0);totals=c.getSharedPreferences("dana-meter",0);
        folder=new File(c.getFilesDir(),"conversations");folder.mkdirs();
    }
    boolean linked(){return !p.getString("wrapped","").isEmpty();}
    static synchronized SecretKey secret(String alias)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(alias)){
            KeyGenerator gen=KeyGenerator.getInstance("AES","AndroidKeyStore");
            gen.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
              .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            gen.generateKey();
        }
        return (SecretKey)ks.getKey(alias,null);
    }
    static byte[] seal(String alias,byte[] data)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,secret(alias));
        byte[] iv=c.getIV(),out=c.doFinal(data);
        if(iv.length!=12)throw new IOException();
        byte[] cipher=Arrays.copyOf(iv,out.length+iv.length);
        System.arraycopy(out,0,cipher,iv.length,out.length);return cipher;
    }
    static byte[] unseal(String alias,byte[] data)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,secret(alias),new GCMParameterSpec(128,data,0,12));
        return c.doFinal(data,12,data.length-12);
    }
    String key()throws Deep.Fail{
        String stored=p.getString("wrapped","");if(stored.isEmpty())throw new Deep.Fail("needKey");
        try{
            String[] pair=stored.split("\\.");
            byte[] b=Base64.decode(pair[0],2),v=Base64.decode(pair[1],2),both=Arrays.copyOf(b,b.length+v.length);
            System.arraycopy(v,0,both,b.length,v.length);
            return new String(unseal(KEY,both),UTF_8);
        }catch(Exception e){throw new Deep.Fail("keyStore");}
    }
    void saveKey(String key)throws Exception{
        if(key.isEmpty()){p.edit().remove("wrapped").remove("balance").commit();return;}
        byte[] b=seal(KEY,key.getBytes(UTF_8));
        String value=Base64.encodeToString(b,0,12,2)+"."+Base64.encodeToString(b,12,b.length-12,2);
        if(!p.edit().putString("wrapped",value).remove("balance").commit())throw new IOException();
    }
    JSONObject settings(){
        JSONObject obj=read(p.getString("v4","{}"));
        String sys=Locale.getDefault().getLanguage();
        if(!obj.has("lang"))put(obj,"lang",sys.equals("ug")?"ug":"zh");
        for(String def:new String[]{"theme:auto","tone:clear","style:balanced","model:flash","custom:"}){
            int sep=def.indexOf(':');String k=def.substring(0,sep);
            if(!obj.has(k))put(obj,k,def.substring(sep+1));
        }
        for(String k:new String[]{"web","history","haptic","motion","confirm","think","follow","private","read","quiet","ugReply","simpleHome"}){
            if(!obj.has(k))put(obj,k,k.equals("web")||k.equals("history")||k.equals("haptic")||k.equals("motion")||(k.equals("follow")&&p.getBoolean("follow",false)));
        }
        // Upgrade once. The old default was off. Subsequent user choices are authoritative.
        if(!obj.has("familyV2")){
            put(obj,"follow",true);put(obj,"familyV2",true);
            p.edit().putString("v4",obj.toString()).apply();
        }
        put(obj,"font",clamp(obj.optInt("font",17),14,27));put(obj,"speed",clamp(obj.optInt("speed",100),80,120));
        put(obj,"sens",clamp(obj.optInt("sens",p.getInt("sensitivity",1)),0,2));
        return obj;
    }
    JSONObject change(String name,Object v){
        JSONObject a=settings();String s=String.valueOf(v);
        switch(name){
            case "lang":if(s.matches("zh|ug|en"))put(a,name,s);break;
            case "theme":if(s.matches("auto|light|dark"))put(a,name,s);break;
            case "tone":if(s.matches("warm|clear"))put(a,name,s);break;
            case "style":if(s.matches("short|balanced|detail"))put(a,name,s);break;
            case "model":if(s.matches("flash|pro")){put(a,name,s);if(s.equals("pro"))put(a,"web",false);}break;
            case "custom":put(a,name,ell(s.trim(),1400));break;
            case "speed":case "font":case "sens":if(v instanceof Number)put(a,name,v);break;
            case "web":if(Boolean.TRUE.equals(v))put(a,"model","flash");
            case "history":case "haptic":case "motion":case "think":case "follow":case "private":case "read":case "quiet":case "confirm":case "ugReply":case "simpleHome":
                if(v instanceof Boolean)put(a,name,v);break;
            default:return a;
        }
        p.edit().putString("v4",a.toString()).apply();
        return settings();
    }
    private static final String STORE="DanaConversations4";
    static String valid(String id)throws IOException{
        if(id==null||!id.matches("[a-f0-9]{32}"))throw new IOException();return id;
    }
    synchronized void loadIndex()throws Exception{
        if(!index.isEmpty())return;
        String data=p.getString("threads","");
        if(data.isEmpty())return;
        JSONArray arr=new JSONArray(new String(unseal(STORE,Base64.decode(data,2)),UTF_8));
        for(int i=0;i<arr.length();i++){
            JSONObject row=arr.getJSONObject(i);String id=valid(str(row,"id"));
            if(new File(folder,id).isFile()||new File(folder,id+".bak").isFile())index.put(id,row);
        }
    }
    synchronized JSONArray rows(){
        ArrayList<JSONObject> list=new ArrayList<>(index.values());
        Collections.sort(list,(a,b)->{
            if(a.optBoolean("pin")!=b.optBoolean("pin"))return a.optBoolean("pin")?-1:1;
            return Long.compare(b.optLong("when"),a.optLong("when"));
        });
        return new JSONArray(list);
    }
    private void persist()throws Exception{
        String data=Base64.encodeToString(seal(STORE,rows().toString().getBytes(UTF_8)),2);
        if(!p.edit().putString("threads",data).commit())throw new IOException();
    }
    synchronized void store(String id,JSONArray turns)throws Exception{
        if(turns.length()==0)return;
        loadIndex();
        AtomicFile f=new AtomicFile(new File(folder,valid(id)));
        FileOutputStream stream=null;
        try{
            stream=f.startWrite();
            stream.write(seal(STORE,turns.toString().getBytes(UTF_8)));f.finishWrite(stream);
        }catch(Exception e){if(stream!=null)f.failWrite(stream);throw e;}
        JSONObject item=index.get(id);
        if(item==null)item=o("id",id,"title",ell(str(turns.optJSONObject(0),"q").replaceAll("\\s+"," "),52),"pin",false);
        put(item,"when",System.currentTimeMillis());put(item,"count",turns.length());index.put(id,item);persist();
    }
    synchronized JSONArray load(String id)throws Exception{
        byte[] bytes=new AtomicFile(new File(folder,valid(id))).readFully();
        return new JSONArray(new String(unseal(STORE,bytes),UTF_8));
    }
    synchronized void modify(String op,String id,String name)throws Exception{
        loadIndex();
        if(op.equals("clear")){
            File[] all=folder.listFiles();if(all!=null)for(File file:all)if(file.isFile()&&!file.delete())throw new IOException();
            index.clear();p.edit().remove("threads").commit();return;
        }
        JSONObject entry=index.get(valid(id));if(entry==null)return;
        if(op.equals("delete")){new AtomicFile(new File(folder,id)).delete();index.remove(id);}
        else if(op.equals("pin"))put(entry,"pin",!entry.optBoolean("pin"));
        else if(op.equals("rename")&&!name.trim().isEmpty())put(entry,"title",ell(name.trim(),64));
        persist();
    }
    // Only the serialized inference worker writes the ledger. Snapshot reads never
    // wait for conversation encryption or a large atomic file replacement.
    void record(JSONObject cost){
        String day=Costs.day(cost.optLong("date"));
        JSONObject all=read(totals.getString("daily","{}")),sum=obj(all,day);Costs.add(sum,cost);put(all,day,sum);
        JSONArray latest=new JSONArray().put(cost),prev=arr(read(totals.getString("log","{}")),"r");
        for(int i=0;i<Math.min(19,prev.length());i++)latest.put(prev.optJSONObject(i));
        totals.edit().putString("daily",all.toString()).putString("log",o("r",latest).toString()).commit();
    }
    JSONObject usage(){
        Map<String,?> now=totals.getAll();
        return Costs.summarize(read(now.containsKey("daily")?(String)now.get("daily"):"{}"),
            arr(read(now.containsKey("log")?(String)now.get("log"):"{}"),"r"),ServiceClock.now());
    }
}
