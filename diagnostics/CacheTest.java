package io.github.zilinhero.zilinx;
import java.io.*;import java.util.*;
public class CacheTest {
 public static void main(String[] args)throws Exception{
 File f=File.createTempFile("zx-test", ".bin");f.delete();String prev=null;
 for(String dir:args){String[] paths=new File(dir).listFiles((d,n)->n.endsWith(".apk")).length==0?new String[0]:Arrays.stream(new File(dir).listFiles((d,n)->n.endsWith(".apk"))).map(File::getAbsolutePath).toArray(String[]::new);
 long start=System.nanoTime();String k=ProfileCache.fingerprint(paths);System.out.println("fingerprint ms="+(System.nanoTime()-start)/1000000+" "+k);if(k.equals(prev))throw new AssertionError();if(ProfileCache.read(f,k)!=null)throw new AssertionError("stale cache");
 DexProbe.Result r=DexProbe.scan(paths,s->{});DexProbe.Target c=r.config.get(0),v=r.viewer.get(0),p=r.persistent.get(0);String repo=r.repositories.get(p.owner+Arrays.toString(p.args)).iterator().next();DexProbe.TraceTarget t=r.traces.stream().filter(x->x.configType.equals(c.owner)).findFirst().orElseThrow();
 ProfileCache.write(f,k,c,v,p,repo,t);start=System.nanoTime();DexProbe.Result x=ProfileCache.read(f,ProfileCache.fingerprint(paths));if(x==null||!Arrays.equals(c.args,x.config.get(0).args)||!v.field.equals(x.viewer.get(0).field)||!p.owner.equals(x.persistent.get(0).owner)||!x.repositories.equals(r.repositories)||!t.setter.equals(x.traces.get(0).setter))throw new AssertionError("round trip");System.out.println("CACHE_HIT "+c.owner+" ms="+(System.nanoTime()-start)/1000000);prev=k;
 }
 String reset=ProfileCache.withRescanToken(prev,"test-request");
 if(reset.equals(prev)||!reset.equals(ProfileCache.withRescanToken(prev,"test-request"))||!prev.equals(ProfileCache.withRescanToken(prev,""))||ProfileCache.read(f,reset)!=null)throw new AssertionError("rescan token");
 DexProbe.Result old=ProfileCache.read(f,prev); DexProbe.Target c=old.config.get(0),v=old.viewer.get(0),p=old.persistent.get(0);
 ProfileCache.write(f,reset,c,v,p,old.repositories.get(p.owner+Arrays.toString(p.args)).iterator().next(),old.traces.get(0));
 if(ProfileCache.read(f,reset)==null||ProfileCache.read(f,prev)!=null)throw new AssertionError("rescan round trip");
 System.out.println("RESCAN_TOKEN_OK"); prev=reset;
 try(FileOutputStream out=new FileOutputStream(f)){out.write(0);}try{ProfileCache.read(f,prev);throw new AssertionError("corrupt cache accepted");}catch(IOException expected){System.out.println("CORRUPT_REJECTED");}f.delete();
 }
}
