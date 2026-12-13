package io.github.zilinhero.zilinx;
public final class ContextTest {
    private static void check(boolean excluded, String... classes) {
        StackTraceElement[] frames = new StackTraceElement[classes.length];
        for (int i=0;i<classes.length;i++) frames[i]=new StackTraceElement(classes[i],"invoke",null,-1);
        if ((PlaybackContext.exclusion(frames)!=null)!=excluded) throw new AssertionError(java.util.Arrays.toString(classes));
    }
    public static void main(String[] args) {
        check(false,"com.x.media.playback.ui.y","com.x.urt.items.post.media.a");
        check(false,"com.x.media.playback.ui.y","com.x.media.playback.ui.x","com.x.calling.webrtc.s0");
        check(false,"com.x.video.tab.a","com.x.calling.webrtc.s0");
        check(true,"com.x.calling.webrtc.s0");
        check(true,"com.x.calling.other.a","com.x.video.tab.a");
        check(true,"ai.x.grok.voice.a","com.x.media.playback.ui.y");
        check(true,"ai.x.subsystem.grok.audio.a");
        check(true,"com.x.composer.a","com.x.video.tab.a");
        System.out.println("PASS 8 synthetic playback-context tests (not device audio tests)");
    }
}
