package io.github.zilinhero.zilinx;

/** Preserve explicit speeds and unrelated audio paths; recognize playback UI callbacks. */
final class PlaybackContext {
    private PlaybackContext() {}
    static String exclusion(StackTraceElement[] stack) {
        boolean playbackUi = false, postVideo = false, videoTab = false;
        boolean nonWebrtcCalling = false, adjacentPlaybackUi = false, previousPlaybackUi = false;
        String calling = null;
        for (StackTraceElement frame : stack) {
            String name = frame.getClassName();
            if (name.startsWith("ai.x.grok.voice.") || name.startsWith("ai.x.subsystem.grok.audio.")
                    || name.startsWith("com.x.composer.")) return name;
            if (name.startsWith("com.x.calling.")) {
                if (calling == null) calling = name;
                if (!name.startsWith("com.x.calling.webrtc.")) nonWebrtcCalling = true;
            }
            boolean ui = name.startsWith("com.x.media.playback.ui.");
            if (ui && previousPlaybackUi) adjacentPlaybackUi = true;
            previousPlaybackUi = ui;
            if (ui) playbackUi = true;
            if (name.startsWith("com.x.urt.items.post.media.")) postVideo = true;
            if (name.startsWith("com.x.video.tab.")) videoTab = true;
        }
        if (calling != null && (nonWebrtcCalling || !((playbackUi && postVideo) || videoTab || adjacentPlaybackUi))) return calling;
        return null;
    }
}
