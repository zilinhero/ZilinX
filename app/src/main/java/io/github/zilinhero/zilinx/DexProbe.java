package io.github.zilinhero.zilinx;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.*;

/** Phase 3: structural discovery and conservative bytecode pattern verification. Never loads target classes or installs hooks. */
final class DexProbe {
    private static final String MEDIA = "Lcom/x/media/";
    private static final String PLAY = MEDIA + "playback/";
    private static final String PERSIST = PLAY + "settings/persistent/";
    private static final int MAX_DEX = 64 * 1024 * 1024;
    static Result scan(String[] paths, Consumer<String> log) throws IOException {
        long start = System.nanoTime();
        Result result = new Result(); int[] counts = new int[4]; int dexCount = 0;
        for (String path : new LinkedHashSet<>(Arrays.asList(paths))) {
            try (ZipFile zip = new ZipFile(path)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    if (!entry.getName().matches("classes([0-9]+)?\\.dex")) continue;
                    long size = entry.getSize();
                    if (size < 112 || size > MAX_DEX) throw new IOException("unsupported DEX size " + size);
                    byte[] bytes;
                    try (InputStream in = zip.getInputStream(entry)) { bytes = in.readNBytes((int)size + 1); }
                    if (bytes.length != size) throw new IOException("DEX size mismatch");
                    new Dex(bytes).scan(new File(path).getName()+":"+entry.getName(), counts, log, result);
                    dexCount++;
                }
            }
        }
        log.accept("SCAN_DONE dex="+dexCount+" config="+counts[0]+" viewer="+counts[1]+" persistent="+counts[2]+" enum="+counts[3]+" elapsedMs="+((System.nanoTime()-start)/1000000));
        return result;
    }
    static final class Target {
        final String owner; final String[] args; final int bit; final String field, enumType;
        Target(String owner,String[] args,int bit,String field,String enumType){this.owner=owner;this.args=args;this.bit=bit;this.field=field;this.enumType=enumType;}
    }
    static final class TraceTarget {
        final String owner, method, configField, configType, speedField, playerField, playerType, setterOwner, setter;
        TraceTarget(String owner,String method,String configField,String configType,String speedField,String playerField,String playerType,String setterOwner,String setter){
            this.owner=owner;this.method=method;this.configField=configField;this.configType=configType;this.speedField=speedField;this.playerField=playerField;this.playerType=playerType;this.setterOwner=setterOwner;this.setter=setter;
        }
    }
    static final class Result {
        final List<TraceTarget> traces=new ArrayList<>();
        final List<Target> config=new ArrayList<>(), viewer=new ArrayList<>(), persistent=new ArrayList<>();
        final Set<String> enums=new HashSet<>();
        final Map<String,Set<String>> repositories=new HashMap<>();
    }
    private static final class Dex {
        final byte[] b; final ByteBuffer d;
        final int so,to,po,fo,mo,cn,co;
        final String[] strings, types;
        Dex(byte[] bytes) throws IOException {
            b=bytes; d=ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
            if (b[0]!='d'||b[1]!='e'||b[2]!='x'||b[3]!='\n'||u(40)!=0x12345678||u(32)!=b.length||u(36)!=112) throw new IOException("unsupported DEX header");
            strings=new String[u(56)]; so=u(60); types=new String[u(64)]; to=u(68); po=u(76); fo=u(84); mo=u(92); cn=u(96); co=u(100);
        }
        int u(int p){return d.getInt(p);} int h(int p){return d.getShort(p)&65535;}
        int leb(int[] p){int v=0;for(int s=0;s<35;s+=7){int x=b[p[0]++]&255;v|=(x&127)<<s;if(x<128)return v;}throw new IllegalArgumentException("bad uleb");}
        String str(int i){if(strings[i]==null){int[] p={u(so+4*i)};leb(p);int end=p[0];while(b[end]!=0)end++;strings[i]=new String(b,p[0],end-p[0],StandardCharsets.UTF_8);}return strings[i];}
        String type(int i){if(types[i]==null)types[i]=str(u(to+4*i));return types[i];}
        String[] args(int method){int proto=po+12*h(mo+8*method+2);int p=u(proto+8);String[] a=new String[p==0?0:u(p)];for(int i=0;i<a.length;i++)a[i]=type(h(p+4+2*i));return a;}
        int[] words(int code){if(code==0)return new int[0];int n=u(code+12);if(n<0||n>4096)return new int[0];int[] w=new int[n];for(int i=0;i<n;i++)w[i]=h(code+16+i*2);return w;}
        String fieldOwner(int idx){return type(h(fo+8*idx));}
        String fieldType(int idx){return type(h(fo+8*idx+2));}
        String fieldName(int idx){return str(u(fo+8*idx+4));}
        String methodOwner(int idx){return type(h(mo+8*idx));}
        String methodName(int idx){return str(u(mo+8*idx+4));}
        String returnType(int method){return type(u(po+12*h(mo+8*method+2)+4));}
        void findTrace(String owner,int idx,int code,Map<String,String> fields,Result result,Consumer<String> log){
            if(!owner.startsWith(PLAY)||!methodName(idx).equals("invokeSuspend")||!Arrays.equals(args(idx),new String[]{"Ljava/lang/Object;"})||!returnType(idx).equals("Ljava/lang/Object;"))return;
            int[] w=words(code);
            // Observed coroutine: load captured config, read speed, load captured player, call (F)V.
            // Exact registers and position intentionally conservative for this diagnostic phase.
            if(w.length<20||w[11]!=0x6754||w[13]!=0x7752||w[15]!=0x6154||w[17]!=0x2072||w[19]!=0x0071)return;
            int cf=w[12],sf=w[14],pf=w[16],sm=w[18];
            String config=fieldType(cf),player=fieldType(pf),setterOwner=methodOwner(sm);
            if(!fieldOwner(cf).equals(owner)||!fieldOwner(pf).equals(owner)||!fieldOwner(sf).equals(config)||!fieldType(sf).equals("F")||!config.startsWith(PLAY)||!player.equals("Landroidx/media3/exoplayer/ExoPlayer;")||!setterOwner.startsWith("Landroidx/media3/common/")||!Arrays.equals(args(sm),new String[]{"F"})||!returnType(sm).equals("V"))return;
            if(!config.equals(fields.get(fieldName(cf)))||!player.equals(fields.get(fieldName(pf))))return;
            TraceTarget target=new TraceTarget(owner,methodName(idx),fieldName(cf),config,fieldName(sf),fieldName(pf),player,setterOwner,methodName(sm));
            result.traces.add(target);log.accept("TRACE_CANDIDATE "+owner+"."+target.method+" config="+config+"."+target.speedField+" setter="+setterOwner+"."+target.setter+"(F)V");
        }
        boolean delegation(int[] w,String owner,int at){return at>=0&&at+3<w.length&&(w[at]&255)==0x76&&methodOwner(w[at+1]).equals(owner)&&methodName(w[at+1]).equals("<init>")&&w[at+3]==0x0e;}
        boolean configShape(String[] a){
            return a.length>=19&&a.length<=30&&a[0].startsWith(PLAY)&&a[1].startsWith("Landroidx/compose/ui/layout/")&&a[2].equals("J")&&a[3].equals("F")&&a[4].startsWith(PLAY)&&a[a.length-1].equals("I")&&Arrays.asList(a).contains("Ljava/lang/Float;")&&Arrays.asList(a).contains("Lkotlin/ranges/ClosedRange;");
        }
        Target verify(String kind,String owner,String[] a,int code,Map<String,String> fields){
            int[] w=words(code); if(w.length==0)return null;
            int regs=h(code), ins=h(code+2), first=regs-ins;
            if(kind.equals("CONFIG")){
                // Match the local default-value branch rather than total method size.
                // The speed argument is the fourth declared parameter (J uses two registers).
                if(!configShape(a)||first<0||first+5>=regs||ins!=a.length+2||w.length<14||!delegation(w,owner,w.length-4))return null;
                int call=w.length-4, target=w[call+1];
                String[] full=args(target);
                if(full.length<5||!Arrays.equals(Arrays.copyOf(full,5),Arrays.copyOf(a,5)))return null;
                if(w[0]!=0x0002||w[1]!=regs-1)return null;
                int matches=0;
                for(int i=2;i+9<call;i++){
                    // and-int/lit8 v1,v0,8; if-eqz v1,+6; const/high16 v1,1f;
                    // move output,v1; goto +3; move/from16 output,incoming speed.
                    if(w[i]!=0x01dd||w[i+1]!=0x0800||w[i+2]!=0x0138||w[i+3]!=6||w[i+4]!=0x0115||w[i+5]!=0x3f80||w[i+7]!=0x0328||w[i+9]!=first+5)continue;
                    int out=(w[i+6]>>8)&15;
                    if(w[i+6]!=(0x1001|(out<<8))||w[i+8]!=(0x0002|(out<<8)))continue;
                    // Verify that the branch output is the speed register of the delegated call.
                    if(out!=(w[call+2]+5))continue;
                    matches++;
                }
                return matches==1?new Target(owner,a,8,null,null):null;
            }
            if(kind.equals("VIEWER")){
                // Verify the local enum -> state factory -> field assignment sequence.
                // Registers are decoded from the instructions, not fixed to a specific layout.
                if(ins!=3||first<0||!a[0].equals("Z"))return null;
                Target match=null;
                for(int i=0;i+7<w.length;i++){
                    if((w[i]&255)!=0x62||(w[i+2]&255)!=0x71||(w[i+2]>>>12)!=1||(w[i+5]&255)!=0x0c||(w[i+6]&255)!=0x5b)continue;
                    int value=w[i]>>>8, output=w[i+5]>>>8;
                    if(value>15||output>15||first>15||w[i+4]!=value||((w[i+6]>>>8)&15)!=output||(w[i+6]>>>12)!=first)continue;
                    int enumField=w[i+1],dest=w[i+7],factory=w[i+3];
                    if(enumField>=u(80)||dest>=u(80)||factory>=u(88))continue;
                    String en=fieldOwner(enumField),f=fieldName(dest),t=fieldType(dest);
                    if(!en.startsWith(PERSIST)||!fieldName(enumField).equals("X1")||!fieldType(enumField).equals(en)||!fieldOwner(dest).equals(owner)||!t.equals(fields.get(f))||!t.startsWith("Landroidx/compose/runtime/")||!methodOwner(factory).startsWith("Landroidx/compose/runtime/"))continue;
                    if(!Arrays.equals(args(factory),new String[]{"Ljava/lang/Object;"})||!returnType(factory).equals(t))continue;
                    if(match!=null)return null;
                    match=new Target(owner,a,0,f,en);
                }
                return match;
            }
            if(kind.equals("PERSISTENT")){
                if(a.length!=8||!a[7].equals("I")||w.length!=46||first!=2||ins!=9||!delegation(w,owner,42))return null;
                if(w[21]!=0x00dd||w[22]!=((0x20<<8)|(regs-1))||w[23]!=0x0038||w[24]!=4||w[25]!=0x0762||!fieldName(w[26]).equals("X1")||!fieldOwner(w[26]).equals(a[4])||!fieldType(w[26]).equals(a[4])||w[38]!=0x9a07||w[39]!=0x8907||w[40]!=0x7807)return null;
                return new Target(owner,a,0x20,null,a[4]);
            }
            return null;
        }
        void scan(String source,int[] counts,Consumer<String> log,Result result){
            for(int j=0;j<cn;j++){
                int c=co+32*j;String owner=type(u(c));if(!owner.startsWith(MEDIA))continue;
                int data=u(c+24);if(data==0)continue;int[] p={data};int sf=leb(p),inf=leb(p),dm=leb(p),vm=leb(p);
                Map<String,String> fields=new LinkedHashMap<>();Map<String,String> statics=new LinkedHashMap<>();
                for(int group=0;group<2;group++){int idx=0;for(int i=0;i<(group==0?sf:inf);i++){idx+=leb(p);leb(p);int f=fo+8*idx;(group==0?statics:fields).put(str(u(f+4)),type(h(f+2)));}}
                if((u(c+4)&0x4000)!=0 && List.of("X1","X1_25","X1_5","X2").stream().allMatch(n->owner.equals(statics.get(n)))){
                    result.enums.add(owner); counts[3]++;log.accept("CANDIDATE_ENUM "+source+" "+owner+" members=X1,X1_25,X1_5,X2");
                }
                int idx=0;for(int i=0;i<dm;i++){
                    idx+=leb(p);leb(p);int code=leb(p);if(!"<init>".equals(str(u(mo+8*idx+4))))continue;
                    String[] a=args(idx);
                    if(owner.startsWith(PERSIST)){
                        int[] w=words(code);
                        for(int at=7;at+2<w.length;at++){
                            // Locate the observed default-settings constructor call and local
                            // argument preparation, independent of repository method size.
                            if(w[at]!=0x0976)continue;
                            int base=w[at+2];
                            if(base+8>=h(code))continue;
                            int target=w[at+1]; if(target>=u(88))continue; String targetOwner=methodOwner(target); String[] ta=args(target);
                            if(owner.equals(targetOwner)||!targetOwner.startsWith(PERSIST)||!methodName(target).equals("<init>")||ta.length!=8||!ta[7].equals("I")||!ta[4].equals(ta[5])||!ta[4].startsWith(PERSIST)||!ta[6].startsWith(PERSIST)||!Arrays.equals(Arrays.copyOf(ta,4),new String[]{"Z","Z","Z","Z"}))continue;
                            // Verify a contiguous local preparation sequence: const/16
                            // into the outgoing mask register, then object moves that do
                            // not overwrite it, ending at the constructor invocation.
                            boolean mask=false;
                            for(int k=Math.max(0,at-16);k+1<at;k++){
                                if(w[k]!=(0x13|((base+8)<<8))||w[k+1]!=0x10)continue;
                                int z=k+2;
                                while(z<at){
                                    int op=w[z]&255, dest;
                                    if(op==0x07){dest=(w[z]>>>8)&15;z++;}
                                    else if(op==0x08&&z+1<at){dest=w[z]>>>8;z+=2;}
                                    else break;
                                    if(dest==base+8){z=-1;break;}
                                }
                                if(z==at)mask=true;
                            }
                            if(!mask)continue;
                            result.repositories.computeIfAbsent(targetOwner+Arrays.toString(ta),k->new HashSet<>()).add(owner);
                            log.accept("VERIFIED_REPOSITORY "+owner+" -> "+targetOwner);
                        }
                    }
                    String kind=null;int slot=-1;String extra="";
                    if(owner.startsWith(PLAY)&&configShape(a)){kind="CONFIG";slot=0;extra=" speedIndex=3 maskIndex="+(a.length-1)+" maskBit=see_VERIFIED_CONFIG";}
                    else if(a.length==2&&a[0].equals("Z")&&a[1].startsWith(PLAY+"timedisplay/")){
                        Map<String,List<String>> states=new LinkedHashMap<>();fields.forEach((n,t)->{if(t.startsWith("Landroidx/compose/runtime/"))states.computeIfAbsent(t,k->new ArrayList<>()).add(n);});
                        if(!states.isEmpty()){kind="VIEWER";slot=1;extra=" stateCandidates="+states;}
                    } else if(owner.startsWith(PERSIST)&&(a.length==7||a.length==8)&&a[0].equals("Z")&&a[1].equals("Z")&&a[2].equals("Z")&&a[3].equals("Z")){
                        int speedIndex=a[4].equals("Z")?5:4;
                        if(speedIndex+2<a.length&&a[speedIndex].startsWith(PERSIST)&&a[speedIndex].equals(a[speedIndex+1])&&a[speedIndex+2].startsWith(PERSIST)){kind="PERSISTENT";slot=2;extra=" speedCandidates="+speedIndex+","+(speedIndex+1)+" defaultMask=see_VERIFIED_PERSISTENT";}
                    }
                    if(kind!=null){ Target target=verify(kind,owner,a,code,fields); if(target!=null){ (slot==0?result.config:slot==1?result.viewer:result.persistent).add(target); log.accept("VERIFIED_"+kind+" "+owner+" bit=0x"+Integer.toHexString(target.bit)+" field="+target.field+" enum="+target.enumType); } counts[slot]++;log.accept("CANDIDATE_"+kind+" "+source+" "+owner+" args="+Arrays.toString(a)+" codeOff="+code+extra);}
                }
                idx=0;for(int i=0;i<vm;i++){idx+=leb(p);leb(p);int code=leb(p);findTrace(owner,idx,code,fields,result,log);}
            }
        }
    }
    // Desktop verification entry point; not invoked by Android.
    public static void main(String[] args) throws IOException {scan(args,System.out::println);}
}
