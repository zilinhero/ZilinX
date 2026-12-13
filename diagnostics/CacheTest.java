package io.github.zilinhero.zilinx;
import java.io.*;
import java.util.*;
public class CacheTest {
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static void reject(DexProbe.Result r){try{ProfileShape.validate(r);throw new AssertionError("invalid profile accepted");}catch(IllegalStateException expected){}}
    public static void main(String[] args)throws Exception{
        File dir=java.nio.file.Files.createTempDirectory("zx-cache-test").toFile();
        File f=new File(dir,"profile-v2.bin");String prev=null;
        try{
            for(String path:args){
                File[] apks=new File(path).listFiles((d,n)->n.endsWith(".apk"));check(apks!=null&&apks.length>0,"APK input");
                String[] paths=Arrays.stream(apks).map(File::getAbsolutePath).toArray(String[]::new);
                String key=ProfileCache.fingerprint(paths);check(!key.equals(prev)&&ProfileCache.read(f,key)==null,"cross-build invalidation");
                DexProbe.Result r=DexProbe.scan(paths,s->{});ProfileShape.validate(r);
                DexProbe.Target c=r.config.get(0),v=r.viewer.get(0),p=r.persistent.get(0);
                String repo=r.repositories.get(p.owner+Arrays.toString(p.args)).iterator().next();
                ProfileCache.write(f,key,c,v,p,repo,null);
                DexProbe.Result cached=ProfileCache.read(f,ProfileCache.fingerprint(paths));check(cached!=null,"cache miss");ProfileShape.validate(cached);
                check(c.owner.equals(cached.config.get(0).owner)&&Arrays.equals(c.args,cached.config.get(0).args)&&c.bit==cached.config.get(0).bit&&v.field.equals(cached.viewer.get(0).field)&&p.owner.equals(cached.persistent.get(0).owner)&&cached.repositories.equals(r.repositories),"round trip");
                int mask=ProfileShape.maskIndex(c);check(mask==c.args.length-1&&c.args[mask].equals("I"),"mask position");
                System.out.println("PASS "+c.owner+" args="+c.args.length+" speedIndex="+ProfileShape.SPEED_INDEX+" maskIndex="+mask+" viewer="+v.owner+"."+v.field+" repo="+repo+" cache=round-trip");
                cached.config.add(c);reject(cached);cached.config.remove(1);
                String saved=cached.config.get(0).args[mask];cached.config.get(0).args[mask]="Z";reject(cached);cached.config.get(0).args[mask]=saved;
                cached.repositories.clear();reject(cached);
                prev=key;
            }
            DexProbe.Result old=ProfileCache.read(f,prev);DexProbe.Target c=old.config.get(0),v=old.viewer.get(0),p=old.persistent.get(0);String repo=old.repositories.get(p.owner+Arrays.toString(p.args)).iterator().next();
            String reset=ProfileCache.withRescanToken(prev,"test-request");check(!reset.equals(prev)&&reset.equals(ProfileCache.withRescanToken(prev,"test-request"))&&ProfileCache.read(f,reset)==null,"rescan token");
            ProfileCache.write(f,reset,c,v,p,repo,null);check(ProfileCache.read(f,reset)!=null&&ProfileCache.read(f,prev)==null,"rescan round trip");
            System.out.println("PASS manual rescan token");
            try(RandomAccessFile edit=new RandomAccessFile(f,"rw")){edit.seek(4);edit.writeInt(1);}check(ProfileCache.read(f,reset)==null,"schema 1 accepted");System.out.println("PASS schema 1 rejected");
            try(FileOutputStream out=new FileOutputStream(f)){out.write(0);}try{ProfileCache.read(f,reset);throw new AssertionError("corrupt cache accepted");}catch(IOException expected){System.out.println("PASS corrupt cache rejected");}
            System.out.println("PASS ambiguous profile, invalid mask type, missing repository rejected");
        }finally{f.delete();dir.delete();}
    }
}
