package app.ludo.offline;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.io.IOException;

/** Short sound effects bundled with the app. */
final class Sfx {
    static final int DICE = 0, STEP = 1, CAPTURE = 2, HOME = 3, WIN = 4;
    private static final String[] FILES = {"dice", "step", "capture", "home", "win"};
    private final SoundPool pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
    private final int[] ids = new int[FILES.length];

    Sfx(Context c) {
        for (int i = 0; i < FILES.length; i++) {
            try (AssetFileDescriptor f = c.getAssets().openFd(FILES[i] + ".wav")) {
                ids[i] = pool.load(f, 1);
            } catch (IOException missing) {
                ids[i] = 0; // The game stays playable without this sound.
            }
        }
    }

    void play(int sound) {
        if (ids[sound] != 0) pool.play(ids[sound], .8f, .8f, 1, 0, 1);
    }

    void release() {
        pool.release();
    }
}
