package android.content;
import java.io.*;
public class Context {
    public static final int MODE_PRIVATE=0;
    public Context getApplicationContext(){return this;}
    public File getFilesDir(){return new File("checks-v2/host");}
    private final java.util.Map<String,SharedPreferences> stores=new java.util.HashMap<>();
    // Re-open the production Vault against simulated, memory-only Android preferences.
    public SharedPreferences getSharedPreferences(String name,int mode){
        return stores.computeIfAbsent(name,n->{
            java.util.Map<String,Object> values=new java.util.HashMap<>();
            return (SharedPreferences)java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(),new Class<?>[]{SharedPreferences.class,SharedPreferences.Editor.class},
                (p,m,args)->{
                    String op=m.getName();
                    if(op.equals("edit"))return p;
                    if(op.equals("apply"))return null;
                    if(op.equals("commit"))return true;
                    if(op.equals("getAll"))return new java.util.HashMap<>(values);
                    if(op.equals("remove")){values.remove(args[0]);return p;}
                    if(op.startsWith("get"))return values.getOrDefault(args[0],args[1]);
                    if(op.startsWith("put")){values.put((String)args[0],args[1]);return p;}
                    throw new AssertionError(op);
                });
        });
    }
    public File getFileStreamPath(String s){return new File("checks-v2/host/"+s);}
    public InputStream openFileInput(String s)throws Exception{throw new AssertionError("no voice files");}
    public OutputStream openFileOutput(String s,int m){throw new AssertionError("no voice files");}
    public Context getAssets(){return this;}
    public InputStream open(String path)throws IOException{return new FileInputStream("app/assets/"+path);}
}
