package io.github.zilinhero.zilinx;

import android.util.Log;
import io.github.libxposed.api.XposedModule;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

public final class ModuleMain extends XposedModule {
    private static final String TAG = "ZilinX";
    private static final String PACKAGE = "com.twitter.android";
    
    private boolean installed;
    private volatile boolean dynamicReady;

    @Override
    public synchronized void onPackageReady(PackageReadyParam param) {
        if (!PACKAGE.equals(param.getPackageName()) || installed) return;
        installed = true;
        ClassLoader cl = param.getClassLoader();
        int selectedPercent = SpeedSettings.DEFAULT;
        String rescanToken = "";
        try {
            android.content.SharedPreferences remote = getRemotePreferences(SpeedSettings.GROUP);
            selectedPercent = SpeedSettings.read(remote);
            rescanToken = remote.getString(SpeedSettings.RESCAN, "");
        } catch (Throwable error) {
            Log.w(TAG, "SETTINGS_READ_FAILED fallback=2.0", error);
        }
        final int percent = selectedPercent;
        final float speed = percent / 100f;
        Log.i(TAG, "SPEED_CONFIG percent=" + percent);
        if (!PACKAGE.equals(android.app.Application.getProcessName())) return;
        android.content.pm.ApplicationInfo info=param.getApplicationInfo();
        ArrayList<String> paths=new ArrayList<>(); paths.add(info.sourceDir);
        if(info.splitSourceDirs!=null) Collections.addAll(paths,info.splitSourceDirs);
        java.io.File cache=new java.io.File(info.dataDir,"code_cache/zilinx/profile-v1.bin");
        String key=null;
        DexProbe.Result result=null;
        boolean cached=false;
        try {
            long started=System.nanoTime();
            try {
                key=ProfileCache.withRescanToken(ProfileCache.fingerprint(paths.toArray(new String[0])),rescanToken);
                result=ProfileCache.read(cache,key);
                if(result!=null){validateCached(result,cl,percent);cached=true;Log.i(TAG,"CACHE_HIT fingerprint="+key+" elapsedMs="+((System.nanoTime()-started)/1000000));}
                else Log.i(TAG,"CACHE_MISS fingerprint="+key);
            } catch(Exception|LinkageError e){result=null;cache.delete();Log.w(TAG,"CACHE_INVALID rescan",e);}
            if(result==null){
                Log.i(TAG,"SCAN_BEGIN version=3.0.0 mode=verified-cache apkCount="+paths.size());
                result=DexProbe.scan(paths.toArray(new String[0]),msg->{if(msg.startsWith("SCAN_DONE")||msg.startsWith("VERIFIED_"))Log.i(TAG,msg);});
            }
            if(result.config.size()==1 && result.viewer.size()==1 && result.persistent.size()==1 && result.enums.size()==1){
                DexProbe.Target config=result.config.get(0), viewer=result.viewer.get(0), persistent=result.persistent.get(0);
                Set<String> repos=result.repositories.get(persistent.owner+Arrays.toString(persistent.args));
                if(result.enums.contains(viewer.enumType)&&viewer.enumType.equals(persistent.enumType)&&repos!=null&&repos.size()==1){
                    List<DexProbe.TraceTarget> traces=new ArrayList<>();
                    for(DexProbe.TraceTarget t:result.traces)if(t.configType.equals(config.owner))traces.add(t);
                    DexProbe.TraceTarget trace=traces.size()==1?traces.get(0):null;
                    installDynamic(cl,config,viewer,persistent,repos.iterator().next(),percent,speed);
                    if(!cached&&key!=null&&dynamicReady){try{ProfileCache.write(cache,key,config,viewer,persistent,repos.iterator().next(),trace);Log.i(TAG,"CACHE_SAVED fingerprint="+key);}catch(Exception e){Log.w(TAG,"CACHE_WRITE_FAILED",e);}}
                    return;
                }
            }
            Log.w(TAG,"DYNAMIC_SKIP verified config="+result.config.size()+" viewer="+result.viewer.size()+" persistent="+result.persistent.size()+" enum="+result.enums.size());
        } catch(Throwable error){if(cached){cache.delete();Log.w(TAG,"CACHE_EVICTED next startup will rescan");}Log.e(TAG,"DYNAMIC_FAILED",error);}
        Log.w(TAG,"NO_VERIFIED_DYNAMIC_PROFILE; native behavior retained");
    }

    private static void validateCached(DexProbe.Result r,ClassLoader cl,int percent)throws ReflectiveOperationException{
        DexProbe.Target c=r.config.get(0),v=r.viewer.get(0),p=r.persistent.get(0);
        if(c.args.length!=19||c.bit!=8||p.args.length!=8||p.bit!=32||v.args.length!=2||v.bit!=0||v.enumType==null||!v.enumType.equals(p.enumType)||!r.enums.contains(v.enumType))throw new IllegalStateException("cache shape mismatch");
        Constructor<?> cc=resolve(c,cl),vc=resolve(v,cl),pc=resolve(p,cl);
        Class<?> en=resolveType(v.enumType,cl);
        if(!en.isEnum()||cc.getParameterTypes()[3]!=float.class||cc.getParameterTypes()[18]!=int.class||pc.getParameterTypes()[4]!=en||pc.getParameterTypes()[5]!=en||pc.getParameterTypes()[7]!=int.class)throw new IllegalStateException("cache types mismatch");
        for(int x:new int[]{100,125,150,200})en.getField(SpeedSettings.enumName(x));
        Field state=vc.getDeclaringClass().getDeclaredField(v.field);state.getType().getMethod("setValue",Object.class);state.getType().getMethod("getValue");
        resolveType(r.repositories.get(p.owner+Arrays.toString(p.args)).iterator().next(),cl);
    }

    private static Class<?> resolveType(String d,ClassLoader cl) throws ClassNotFoundException {
        return switch(d){case "Z"->boolean.class;case "I"->int.class;case "J"->long.class;case "F"->float.class;case "B"->byte.class;case "S"->short.class;case "C"->char.class;case "D"->double.class;default->Class.forName(d.startsWith("L")?d.substring(1,d.length()-1).replace('/','.') : d.replace('/','.'),false,cl);};
    }
    private static Constructor<?> resolve(DexProbe.Target t,ClassLoader cl) throws ReflectiveOperationException {
        Class<?>[] args=new Class<?>[t.args.length];for(int i=0;i<args.length;i++)args[i]=resolveType(t.args[i],cl);
        Constructor<?> ctor=resolveType(t.owner,cl).getDeclaredConstructor(args);ctor.setAccessible(true);return ctor;
    }
    private void installDynamic(ClassLoader cl,DexProbe.Target config,DexProbe.Target viewer,DexProbe.Target persistent,String repo,int percent,float speed) throws Throwable {
        // Resolve all targets before installing any hook. Reflection is the final type check.
        Constructor<?> cc=resolve(config,cl), vc=resolve(viewer,cl), pc=resolve(persistent,cl);
        Class<?> en=resolveType(viewer.enumType,cl);if(!en.isEnum())throw new IllegalStateException("not enum");
        Object chosen=en.getField(SpeedSettings.enumName(percent)).get(null), nativeDefault=en.getField("X1").get(null);
        Field state=vc.getDeclaringClass().getDeclaredField(viewer.field);state.setAccessible(true);
        Method set=state.getType().getMethod("setValue",Object.class), get=state.getType().getMethod("getValue");
        String repoName=resolveType(repo,cl).getName();
        if(cc.getParameterTypes()[3]!=float.class||pc.getParameterTypes()[4]!=en||pc.getParameterTypes()[5]!=en)throw new IllegalStateException("type mismatch");
        hook(cc).intercept(chain->{
            int last=cc.getParameterCount()-1,mask=(Integer)chain.getArg(last);
            if(!dynamicReady)return chain.proceed();
            String exclusion = (mask&config.bit)==0 ? "explicit-speed" : PlaybackContext.exclusion(Thread.currentThread().getStackTrace());
            if(exclusion!=null){
                return chain.proceed();
            }
            Object[] args=new Object[last+1];for(int i=0;i<args.length;i++)args[i]=chain.getArg(i);
            args[3]=speed;args[last]=mask&~config.bit;
            return chain.proceed(args);
        });
        Log.i(TAG,"DYNAMIC_CONFIG_HOOK_OK "+config.owner);
        hook(vc).intercept(chain->{Object result=chain.proceed();if(!dynamicReady)return result;try{Object obj=state.get(chain.getThisObject());if(obj!=null&&get.invoke(obj)==nativeDefault){set.invoke(obj,chosen);}}catch(Throwable e){Log.w(TAG,"DYNAMIC_VIEWER_FAILED",e);}return result;});
        Log.i(TAG,"DYNAMIC_VIEWER_HOOK_OK "+viewer.owner+"."+viewer.field);
        hook(pc).intercept(chain->{
            if(!dynamicReady)return chain.proceed();
            boolean init=false;for(StackTraceElement f:Thread.currentThread().getStackTrace())if(f.getClassName().equals(repoName)&&f.getMethodName().equals("<init>")){init=true;break;}
            int mask=(Integer)chain.getArg(7);if(!init)return chain.proceed();
            Object[] args=new Object[8];for(int i=0;i<8;i++)args[i]=chain.getArg(i);
            args[4]=chosen;args[7]=mask&~persistent.bit;return chain.proceed(args);
        });
        Log.i(TAG,"DYNAMIC_PERSISTENT_HOOK_OK "+persistent.owner+" repository="+repoName);
        dynamicReady=true;
        Log.i(TAG,"DYNAMIC_READY percent="+percent);
    }


}
