package io.github.zilinhero.zilinx;

import java.util.*;

/** Runtime/cache guard matching the Phase 3 scanner's verified descriptor shapes. */
final class ProfileShape {
    static final int SPEED_INDEX=3;
    private static final String PLAY="Lcom/x/media/playback/", PERSIST=PLAY+"settings/persistent/";
    private ProfileShape() {}
    static int maskIndex(DexProbe.Target c) { return c.args.length-1; }
    static void validate(DexProbe.Result r) {
        if(r.config.size()!=1||r.viewer.size()!=1||r.persistent.size()!=1||r.enums.size()!=1)throw new IllegalStateException("ambiguous profile");
        DexProbe.Target c=r.config.get(0),v=r.viewer.get(0),p=r.persistent.get(0);
        String[] a=c.args,b=v.args,d=p.args;
        if(!c.owner.startsWith(PLAY)||a.length<19||a.length>30||c.bit!=8||!a[0].startsWith(PLAY)||!a[1].startsWith("Landroidx/compose/ui/layout/")||!a[2].equals("J")||!a[SPEED_INDEX].equals("F")||!a[4].startsWith(PLAY)||!a[maskIndex(c)].equals("I")||!Arrays.asList(a).contains("Ljava/lang/Float;")||!Arrays.asList(a).contains("Lkotlin/ranges/ClosedRange;"))throw new IllegalStateException("config shape mismatch");
        if(!v.owner.startsWith("Lcom/x/media/")||b.length!=2||!b[0].equals("Z")||!b[1].startsWith(PLAY+"timedisplay/")||v.bit!=0||v.field==null||v.field.isEmpty()||v.enumType==null||!v.enumType.startsWith(PERSIST)||!r.enums.contains(v.enumType)||!v.enumType.equals(p.enumType))throw new IllegalStateException("viewer shape mismatch");
        if(!p.owner.startsWith(PERSIST)||d.length!=8||p.bit!=32||!Arrays.equals(Arrays.copyOf(d,4),new String[]{"Z","Z","Z","Z"})||!d[4].equals(v.enumType)||!d[5].equals(v.enumType)||!d[6].startsWith(PERSIST)||!d[7].equals("I"))throw new IllegalStateException("persistent shape mismatch");
        Set<String> repos=r.repositories.get(p.owner+Arrays.toString(d));
        if(repos==null||repos.size()!=1||!repos.iterator().next().startsWith(PERSIST)||repos.contains(p.owner))throw new IllegalStateException("repository shape mismatch");
    }
}
