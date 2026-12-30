package com.tahiroubarry.histoiresvideo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MontageTest {
    private Context appli;
    private File dossier, video;

    @Before
    public void preparer() throws Exception {
        appli = InstrumentationRegistry.getInstrumentation().getTargetContext();
        dossier = appli.getExternalFilesDir(null);
        video = new File(dossier, "essai.mp4");
        try (InputStream e = InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("essai.mp4"); FileOutputStream s = new FileOutputStream(video)) {
            byte[] b = new byte[65536];
            int n;
            while ((n = e.read(b)) > 0) s.write(b, 0, n);
        }
    }

    private File bip(String nom, int frequence, double secondes) throws Exception {
        int n = (int) (frequence * secondes);
        ByteBuffer b = ByteBuffer.allocate(44 + 2 * n).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + 2 * n).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1);
        b.putInt(frequence).putInt(2 * frequence).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(2 * n);
        for (int i = 0; i < n; i++) b.putShort((short) (12000 * Math.sin(2 * Math.PI * 440 * i / frequence)));
        File f = new File(dossier, nom);
        try (FileOutputStream s = new FileOutputStream(f)) { s.write(b.array()); }
        return f;
    }

    private void verifier(File f, double secondes) throws Exception {
        MediaExtractor e = new MediaExtractor();
        e.setDataSource(f.getAbsolutePath());
        assertEquals(2, e.getTrackCount());
        for (int i = 0; i < 2; i++) assertEquals(secondes, e.getTrackFormat(i).getLong(MediaFormat.KEY_DURATION) / 1e6, 0.3);
        e.release();
    }

    @Test
    public void voixPlusCourtesQueLaVideo() throws Exception {
        File s = new File(dossier, "court.mp4");
        Montage.assembler(video, Arrays.asList(new Montage.Voix(bip("a.wav", 24000, 0.5), 1), new Montage.Voix(bip("b.wav", 16000, 0.5), 3)), 4, s);
        verifier(s, 4);
    }

    @Test
    public void voixPlusLonguesQueLaVideo() throws Exception {
        File s = new File(dossier, "long.mp4");
        Montage.assembler(video, Arrays.asList(new Montage.Voix(bip("c.wav", 22050, 9), 0.5)), 10, s);
        verifier(s, 10);
    }

    @Test
    public void vraieVoix() throws Exception {
        CountDownLatch pret = new CountDownLatch(1), fini = new CountDownLatch(1);
        int[] etat = { TextToSpeech.ERROR };
        TextToSpeech t = new TextToSpeech(appli, (e) -> { etat[0] = e; pret.countDown(); });
        assertTrue(pret.await(60, TimeUnit.SECONDS));
        org.junit.Assume.assumeTrue("pas de voix sur cet appareil", etat[0] == TextToSpeech.SUCCESS && t.setLanguage(Locale.US) >= 0);
        boolean[] ok = { false };
        t.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { ok[0] = true; fini.countDown(); }
            @Override public void onError(String id) { fini.countDown(); }
        });
        File voix = new File(dossier, "voix.wav");
        t.synthesizeToFile("Hello Mariam, wait for me", new Bundle(), voix, "v");
        org.junit.Assume.assumeTrue("voix non créée", fini.await(120, TimeUnit.SECONDS) && ok[0]);
        assertTrue(Montage.lireWav(voix).duree() > 0.5);
        File s = new File(dossier, "parle.mp4");
        Montage.assembler(video, Arrays.asList(new Montage.Voix(voix, 0.5)), 4, s);
        verifier(s, 4);
    }
}
