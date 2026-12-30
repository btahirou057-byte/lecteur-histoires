package com.tahiroubarry.histoiresvideo;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import androidx.activity.result.ActivityResult;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/** Choisir une vidéo, transformer les répliques en fichiers de voix, puis tout assembler. */
@CapacitorPlugin(name = "VideoVoix")
public class VideoVoixPlugin extends Plugin {
    private final ExecutorService fil = Executors.newSingleThreadExecutor();
    private TextToSpeech tts;

    private File dossier() {
        File d = new File(getContext().getCacheDir(), "video");
        d.mkdirs();
        return d;
    }

    private interface Travail { JSObject faire() throws Exception; }

    private void lancer(PluginCall call, Travail travail) {
        fil.execute(() -> {
            try {
                call.resolve(travail.faire());
            } catch (Exception | OutOfMemoryError e) {
                call.reject(String.valueOf(e.getMessage()), new Exception(e));
            }
        });
    }

    @PluginMethod
    public void choisir(PluginCall call) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("video/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(call, i, "videoChoisie");
    }

    @ActivityCallback
    private void videoChoisie(PluginCall call, ActivityResult resultat) {
        if (call == null) return;
        Uri uri = resultat.getData() == null ? null : resultat.getData().getData();
        if (resultat.getResultCode() != Activity.RESULT_OK || uri == null) {
            call.resolve(new JSObject());   // la personne a changé d'avis
            return;
        }
        lancer(call, () -> {
            for (File f : dossier().listFiles()) f.delete();
            File copie = new File(dossier(), "source-" + System.currentTimeMillis() + ".mp4");
            try (InputStream e = getContext().getContentResolver().openInputStream(uri)) { copier(e, new FileOutputStream(copie)); }
            JSObject r = new JSObject();
            r.put("chemin", copie.getAbsolutePath());
            r.put("duree", duree(copie));
            return r;
        });
    }

    private static double duree(File f) throws IOException {
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(f.getAbsolutePath());
            String ms = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (ms == null) throw new IOException("Durée inconnue");
            return Long.parseLong(ms) / 1000.0;
        } catch (RuntimeException e) {
            throw new IOException("Vidéo illisible", e);
        } finally {
            m.release();
        }
    }

    private static void copier(InputStream e, OutputStream s) throws IOException {
        try (OutputStream sortie = s) {
            byte[] b = new byte[65536];
            int n;
            while ((n = e.read(b)) > 0) sortie.write(b, 0, n);
        }
    }

    private void demarrerVoix() throws Exception {
        if (tts != null) return;
        CountDownLatch pret = new CountDownLatch(1);
        int[] etat = { TextToSpeech.ERROR };
        TextToSpeech moteur = new TextToSpeech(getContext().getApplicationContext(), (e) -> { etat[0] = e; pret.countDown(); });
        if (!pret.await(20, TimeUnit.SECONDS) || etat[0] != TextToSpeech.SUCCESS) {
            moteur.shutdown();
            throw new Exception("La synthèse vocale ne démarre pas");
        }
        tts = moteur;
    }

    /** Une réplique devient un fichier WAV ; renvoie sa durée. */
    @PluginMethod
    public void dire(PluginCall call) {
        lancer(call, () -> {
            demarrerVoix();
            String nomVoix = call.getString("voix", "");
            boolean trouvee = false;
            Set<Voice> voix = tts.getVoices();
            if (voix != null) for (Voice v : voix) if (v.getName().equals(nomVoix)) trouvee = tts.setVoice(v) == TextToSpeech.SUCCESS;
            if (!trouvee && tts.setLanguage(Locale.forLanguageTag(call.getString("langue", "fr-FR"))) < 0) throw new Exception("Langue absente");
            tts.setPitch(call.getFloat("hauteur", 1f));
            tts.setSpeechRate(call.getFloat("vitesse", 1f));

            File f = new File(dossier(), "voix-" + call.getInt("numero", 0) + ".wav");
            f.delete();
            CountDownLatch fini = new CountDownLatch(1);
            boolean[] reussi = { false };
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {}
                @Override public void onDone(String id) { reussi[0] = true; fini.countDown(); }
                @Override public void onError(String id) { fini.countDown(); }
                @Override public void onError(String id, int code) { fini.countDown(); }
            });
            if (tts.synthesizeToFile(call.getString("texte", ""), new Bundle(), f, f.getName()) != TextToSpeech.SUCCESS) throw new Exception("Voix refusée");
            if (!fini.await(180, TimeUnit.SECONDS) || !reussi[0]) throw new Exception("La voix n'a pas été créée");
            JSObject r = new JSObject();
            r.put("fichier", f.getAbsolutePath());
            r.put("duree", Montage.lireWav(f).duree());
            return r;
        });
    }

    @PluginMethod
    public void assembler(PluginCall call) {
        lancer(call, () -> {
            JSArray liste = call.getArray("voix");
            List<Montage.Voix> voix = new ArrayList<>();
            for (int i = 0; i < liste.length(); i++) {
                JSONObject v = liste.getJSONObject(i);
                voix.add(new Montage.Voix(new File(v.getString("fichier")), v.getDouble("debut")));
            }
            for (File f : dossier().listFiles()) if (f.getName().startsWith("Histoire-")) f.delete();
            File sortie = new File(dossier(), "Histoire-" + System.currentTimeMillis() + ".mp4");
            Montage.assembler(new File(call.getString("video", "")), voix, call.getDouble("total", 0.0), sortie);
            JSObject r = new JSObject();
            r.put("chemin", sortie.getAbsolutePath());
            r.put("galerie", mettreDansGalerie(sortie));
            return r;
        });
    }

    /** Android 10 et plus : visible dans la Galerie, sans autorisation. Avant, il reste le bouton Partager. */
    private boolean mettreDansGalerie(File f) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false;
        ContentResolver r = getContext().getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.Video.Media.DISPLAY_NAME, f.getName());
        v.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
        v.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Histoires");
        v.put(MediaStore.Video.Media.IS_PENDING, 1);
        Uri uri = r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v);
        if (uri == null) return false;
        try (InputStream e = new FileInputStream(f)) {
            copier(e, r.openOutputStream(uri));
            v.clear();
            v.put(MediaStore.Video.Media.IS_PENDING, 0);
            r.update(uri, v, null, null);
            return true;
        } catch (Exception e) {
            r.delete(uri, null, null);
            return false;
        }
    }

    @PluginMethod
    public void partager(PluginCall call) {
        Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", new File(call.getString("chemin", "")));
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("video/mp4");
        i.putExtra(Intent.EXTRA_STREAM, uri);
        i.setClipData(ClipData.newRawUri("", uri));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        getActivity().startActivity(Intent.createChooser(i, null));
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        fil.shutdown();
        if (tts != null) tts.shutdown();
    }
}
