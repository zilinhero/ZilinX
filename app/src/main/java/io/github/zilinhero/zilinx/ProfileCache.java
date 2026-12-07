package io.github.zilinhero.zilinx;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Local, versioned cache of verified DEX descriptors, never of user settings. */
final class ProfileCache {
    private static final int SCHEMA=1, MAGIC=0x5a584334;
    static String fingerprint(String[] paths) throws Exception {
        // Central-directory DEX CRC/size plus APK file metadata. No full APK hashing on startup.
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        try(DataOutputStream out=new DataOutputStream(buf)) {
            out.writeInt(SCHEMA);
            String[] sorted=paths.clone(); Arrays.sort(sorted); out.writeInt(sorted.length);
            for(String path:sorted){
                File f=new File(path);out.writeUTF(f.getAbsolutePath());out.writeLong(f.length());out.writeLong(f.lastModified());
                try(ZipFile zip=new ZipFile(f)){
                    List<? extends ZipEntry> dex=Collections.list(zip.entries()).stream().filter(e->e.getName().matches("classes([0-9]+)?\\.dex")).sorted(Comparator.comparing(ZipEntry::getName)).collect(java.util.stream.Collectors.toList());
                    out.writeInt(dex.size());for(ZipEntry e:dex){out.writeUTF(e.getName());out.writeLong(e.getSize());out.writeLong(e.getCrc());}
                }
            }
        }
        StringBuilder hex=new StringBuilder();for(byte b:md.digest(buf.toByteArray()))hex.append(String.format(Locale.ROOT,"%02x",b&255));return hex.toString();
    }
    static String withRescanToken(String fingerprint,String token) throws Exception {
        if(token==null||token.isEmpty())return fingerprint;
        MessageDigest md=MessageDigest.getInstance("SHA-256");
        byte[] digest=md.digest((fingerprint+":"+token).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        StringBuilder hex=new StringBuilder();for(byte b:digest)hex.append(String.format(Locale.ROOT,"%02x",b&255));return hex.toString();
    }
    static DexProbe.Result read(File file,String key) throws IOException {
        if(!file.isFile())return null;
        if(file.length()>16384)throw new IOException("oversize cache");
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(file)))){
            if(in.readInt()!=MAGIC||in.readInt()!=SCHEMA||!key.equals(in.readUTF()))return null;
            DexProbe.Result r=new DexProbe.Result();
            DexProbe.Target c=target(in),v=target(in),p=target(in);
            r.config.add(c);r.viewer.add(v);r.persistent.add(p);r.enums.add(in.readUTF());
            r.repositories.put(p.owner+Arrays.toString(p.args),Set.of(in.readUTF()));
            if(in.readBoolean())r.traces.add(new DexProbe.TraceTarget(in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF(),in.readUTF()));
            if(in.read()!=-1)throw new IOException("trailing cache data");
            return r;
        }
    }
    private static DexProbe.Target target(DataInputStream in)throws IOException{
        String owner=in.readUTF();int n=in.readInt();if(n<1||n>32)throw new IOException("bad argument count");
        String[] a=new String[n];for(int i=0;i<n;i++)a[i]=in.readUTF();int bit=in.readInt();String f=in.readUTF(),e=in.readUTF();
        return new DexProbe.Target(owner,a,bit,f.isEmpty()?null:f,e.isEmpty()?null:e);
    }
    private static void target(DataOutputStream out,DexProbe.Target t)throws IOException{
        out.writeUTF(t.owner);out.writeInt(t.args.length);for(String a:t.args)out.writeUTF(a);out.writeInt(t.bit);out.writeUTF(t.field==null?"":t.field);out.writeUTF(t.enumType==null?"":t.enumType);
    }
    static void write(File file,String key,DexProbe.Target c,DexProbe.Target v,DexProbe.Target p,String repo,DexProbe.TraceTarget trace)throws IOException{
        File dir=file.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("cache directory unavailable");
        File tmp=File.createTempFile("zilinx-", ".tmp",dir);
        try{
            try(FileOutputStream raw=new FileOutputStream(tmp);DataOutputStream out=new DataOutputStream(new BufferedOutputStream(raw))){
                out.writeInt(MAGIC);out.writeInt(SCHEMA);out.writeUTF(key);target(out,c);target(out,v);target(out,p);out.writeUTF(v.enumType);out.writeUTF(repo);out.writeBoolean(trace!=null);
                if(trace!=null)for(String s:new String[]{trace.owner,trace.method,trace.configField,trace.configType,trace.speedField,trace.playerField,trace.playerType,trace.setterOwner,trace.setter})out.writeUTF(s);
                out.flush();raw.getFD().sync();
            }
            try{Files.move(tmp.toPath(),file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp.toPath(),file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
        }finally{tmp.delete();}
    }
}
