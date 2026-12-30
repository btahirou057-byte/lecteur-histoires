package com.tahiroubarry.histoiresvideo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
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

    @Test
    public void maVoixEstNettoyee() throws Exception {
        int f = Montage.FREQUENCE;
        short[] sons = new short[f * 4];
        for (int i = f; i < 3 * f; i++) sons[i] = (short) (5000 * Math.sin(i / 20.0));
        short[] r = Montage.nettoyer(sons, f);
        assertEquals(2.4, r.length / (double) f, 0.1);
        int max = 0;
        for (short v : r) max = Math.max(max, v);
        assertTrue("volume " + max, max > 24000);
        assertEquals(0, Montage.nettoyer(new short[f], f).length);
        File w = new File(dossier, "ecrit.wav");
        Montage.ecrireWav(w, r, f);
        assertEquals(r.length, Montage.lireWav(w).sons.length);
    }

    /** Le micro du téléphone virtuel peut être muet : on vérifie que tout répond, pas ce qu'il entend. */
    @Test
    public void leMicroRepond() throws Exception {
        InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(appli.getPackageName(), android.Manifest.permission.RECORD_AUDIO);
        File mes = new File(appli.getFilesDir(), "mes-voix");
        mes.mkdirs();
        assertTrue(bip("temp.wav", 44100, 1).exists());
        try (InputStream e = new java.io.FileInputStream(new File(dossier, "temp.wav")); FileOutputStream o = new FileOutputStream(new File(mes, "abc123.wav"))) {
            byte[] b = new byte[65536];
            int n;
            while ((n = e.read(b)) > 0) o.write(b, 0, n);
        }
        String js = "(async()=>{const V=Capacitor.Plugins.VideoVoix;await V.enregistrer({cle:'0123abcd'});await new Promise(r=>setTimeout(r,1500));"
            + "const a=await V.arreterMicro();const l=await V.mesVoix();const s=document.querySelector('#son');"
            + "const lu=new Promise((o,n)=>{s.onloadedmetadata=()=>o(s.duration);s.onerror=()=>n(new Error('ecoute'))});s.src=Capacitor.convertFileSrc(l.voix.find(v=>v.cle==='abc123').fichier)+'?t=1';"
            + "const d=await lu;await V.effacerVoix({cle:'abc123'});const m=await V.mesVoix();"
            + "window.fin=JSON.stringify({entendu:!!a.fichier,d,reste:m.voix.some(v=>v.cle==='abc123')})})().catch(e=>{window.fin='ERREUR '+e.message});";
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            Thread.sleep(8000);
            evaluer(s, js);
            String fin = "null";
            for (int i = 0; i < 40 && fin.equals("null"); i++) { Thread.sleep(1000); fin = evaluer(s, "window.fin||null"); }
            assertTrue(fin, fin.startsWith("\"{"));
            org.json.JSONObject r = new org.json.JSONObject((String) new org.json.JSONTokener(fin).nextValue());
            assertEquals(1, r.getDouble("d"), 0.1);
            assertTrue(fin, !r.getBoolean("reste"));
        }
    }

    /** Toute la chaîne, comme sur le téléphone : la page appelle les voix puis le montage. */
    @Test
    public void lApplicationEntiere() throws Exception {
        String js = "(async()=>{const V=Capacitor.Plugins.VideoVoix;"
            + "document.querySelector('[data-mode=video]').click();"
            + "const boutons=document.querySelector('#lire').innerText;"
            + "const a=await V.dire({texte:'Hello Mariam',langue:'en-US',voix:'',hauteur:1.2,vitesse:1,numero:0});"
            + "const b=await V.dire({texte:'Wait for me please',langue:'en-US',voix:'',hauteur:0.8,vitesse:1,numero:1});"
            + "const p=Histoire.placer([a,b],4);"
            + "const r=await V.assembler({video:'" + video.getAbsolutePath() + "',total:p.total,voix:[a,b].map((v,i)=>({fichier:v.fichier,debut:p.debuts[i]}))});"
            + "const v=document.querySelector('#finie');const lu=new Promise((o,n)=>{v.onloadedmetadata=()=>o(v.duration);v.onerror=()=>n(new Error('lecture'))});v.src=Capacitor.convertFileSrc(r.chemin);"
            + "window.fin=JSON.stringify({chemin:r.chemin,galerie:r.galerie,boutons,duree:await lu})})().catch(e=>{window.fin='ERREUR '+e.message});";
        try (ActivityScenario<MainActivity> s = ActivityScenario.launch(MainActivity.class)) {
            Thread.sleep(12000);
            evaluer(s, js);
            String fin = "null";
            for (int i = 0; i < 120 && fin.equals("null"); i++) { Thread.sleep(1000); fin = evaluer(s, "window.fin||null"); }
            org.junit.Assume.assumeFalse(fin, fin.contains("ne démarre pas") || fin.contains("Langue absente") || fin.contains("pas été créée"));
            org.json.JSONObject r = new org.json.JSONObject((String) new org.json.JSONTokener(fin).nextValue());
            assertTrue(fin, r.getBoolean("galerie"));
            assertTrue(fin, r.getString("boutons").contains("Créer la vidéo"));
            assertEquals(4, r.getDouble("duree"), 0.3);
            try (InputStream e = new java.io.FileInputStream(r.getString("chemin")); FileOutputStream o = new FileOutputStream(new File(dossier, "appli.mp4"))) {
                byte[] b = new byte[65536];
                int n;
                while ((n = e.read(b)) > 0) o.write(b, 0, n);
            }
        }
    }

    private String evaluer(ActivityScenario<MainActivity> s, String js) throws Exception {
        CountDownLatch l = new CountDownLatch(1);
        String[] r = { "null" };
        s.onActivity((a) -> { WebView w = a.getBridge().getWebView(); w.evaluateJavascript(js, (v) -> { r[0] = v; l.countDown(); }); });
        l.await(10, TimeUnit.SECONDS);
        return r[0];
    }
}
