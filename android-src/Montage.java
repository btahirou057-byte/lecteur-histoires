package com.tahiroubarry.histoiresvideo;

import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

/** Met des voix (fichiers WAV) sur une vidéo. L'image est recopiée telle quelle, sans perte. */
final class Montage {
    static final int FREQUENCE = 44100;

    private Montage() {}

    static final class Voix {
        final File fichier;
        final double debut;   // en secondes

        Voix(File fichier, double debut) { this.fichier = fichier; this.debut = debut; }
    }

    static final class Wav {
        short[] sons;
        int frequence;

        double duree() { return sons.length / (double) frequence; }
    }

    static Wav lireWav(File fichier) throws IOException {
        byte[] o;
        try (RandomAccessFile f = new RandomAccessFile(fichier, "r")) {
            o = new byte[(int) f.length()];
            f.readFully(o);
        }
        if (o.length < 12 || o[0] != 'R' || o[8] != 'W') throw new IOException("Fichier de voix illisible");
        ByteBuffer b = ByteBuffer.wrap(o).order(ByteOrder.LITTLE_ENDIAN);
        int canaux = 1, bits = 16;
        Wav w = new Wav();
        int p = 12;
        while (p + 8 <= o.length) {
            String nom = new String(o, p, 4, "US-ASCII");
            long taille = b.getInt(p + 4) & 0xffffffffL;
            p += 8;
            if (nom.equals("fmt ")) {
                canaux = b.getShort(p + 2);
                w.frequence = b.getInt(p + 4);
                bits = b.getShort(p + 14);
            } else if (nom.equals("data")) {
                if (bits != 16 || canaux < 1 || w.frequence <= 0) throw new IOException("Format de voix inconnu");
                long octets = Math.min(taille == 0 ? Long.MAX_VALUE : taille, o.length - p);
                int n = (int) (octets / (2 * canaux));
                w.sons = new short[n];
                for (int i = 0; i < n; i++) {
                    int somme = 0;
                    for (int c = 0; c < canaux; c++) somme += b.getShort(p + 2 * (i * canaux + c));
                    w.sons[i] = (short) (somme / canaux);
                }
                return w;
            }
            p += (int) Math.min(taille + (taille & 1), o.length);
        }
        throw new IOException("Fichier de voix vide");
    }

    static void ecrireWav(File fichier, short[] sons, int frequence) throws IOException {
        ByteBuffer b = ByteBuffer.allocate(44 + 2 * sons.length).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes("US-ASCII")).putInt(36 + 2 * sons.length).put("WAVEfmt ".getBytes("US-ASCII")).putInt(16);
        b.putShort((short) 1).putShort((short) 1).putInt(frequence).putInt(2 * frequence).putShort((short) 2).putShort((short) 16);
        b.put("data".getBytes("US-ASCII")).putInt(2 * sons.length);
        for (short s : sons) b.putShort(s);
        try (FileOutputStream f = new FileOutputStream(fichier)) { f.write(b.array()); }
    }

    /** Enlève le silence avant et après la voix, et monte le volume si la personne parle doucement. Vide : rien entendu. */
    static short[] nettoyer(short[] sons, int frequence) {
        int pas = frequence / 50;
        int premier = -1, dernier = -1, max = 1;
        // Les 2 premiers dixièmes ne comptent pas : on y entend le doigt sur l'écran.
        for (int i = frequence / 5; i + pas <= sons.length; i += pas) {
            double energie = 0;
            for (int j = i; j < i + pas; j++) energie += (double) sons[j] * sons[j];
            if (Math.sqrt(energie / pas) < 350) continue;
            if (premier < 0) premier = i;
            dernier = i + pas;
        }
        if (premier < 0) return new short[0];
        int debut = Math.max(0, premier - frequence / 8), fin = Math.min(sons.length, dernier + frequence / 4);
        for (int i = premier; i < dernier; i++) max = Math.max(max, Math.abs((int) sons[i]));
        double gain = Math.max(1, Math.min(6, 26000.0 / max));
        short[] r = new short[fin - debut];
        for (int i = 0; i < r.length; i++) r[i] = (short) Math.max(-32767, Math.min(32767, sons[debut + i] * gain));
        return r;
    }

    /** Donne le son complet morceau par morceau : silence, voix 1, silence, voix 2... */
    private static final class Bande {
        final List<Voix> voix;
        final long total;
        long position = 0;
        int suivante = 0;
        Wav courante;
        long debut, fin;

        Bande(List<Voix> voix, double secondes) { this.voix = voix; total = Math.round(secondes * FREQUENCE); }

        private void preparer() throws IOException {
            while (courante == null || position >= fin) {
                courante = null;
                if (suivante >= voix.size()) { debut = fin = Long.MAX_VALUE; return; }
                Voix v = voix.get(suivante++);
                courante = lireWav(v.fichier);
                debut = Math.max(position, Math.round(v.debut * FREQUENCE));
                fin = debut + Math.round(courante.duree() * FREQUENCE);
            }
        }

        int remplir(ByteBuffer b) throws IOException {
            int n = 0;
            b.order(ByteOrder.LITTLE_ENDIAN);
            while (b.remaining() >= 2 && position < total) {
                if (position >= fin || courante == null) if (debut != Long.MAX_VALUE) preparer();
                short s = 0;
                if (courante != null && position >= debut) {
                    double x = (position - debut) * (double) courante.frequence / FREQUENCE;
                    int i = (int) x;
                    if (i < courante.sons.length) {
                        int a = courante.sons[i];
                        int c = i + 1 < courante.sons.length ? courante.sons[i + 1] : 0;
                        s = (short) Math.round(a + (c - a) * (x - i));
                    }
                }
                b.putShort(s);
                position++;
                n += 2;
            }
            return n;
        }
    }

    private static final class Son {
        MediaFormat format;
        final ByteArrayOutputStream octets = new ByteArrayOutputStream();
        final List<int[]> places = new ArrayList<>();
        final List<Long> temps = new ArrayList<>();
    }

    private static Son encoder(Bande bande) throws IOException {
        MediaFormat f = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, FREQUENCE, 1);
        f.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
        f.setInteger(MediaFormat.KEY_BIT_RATE, 96000);
        f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
        MediaCodec codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
        Son son = new Son();
        try {
            codec.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            codec.start();
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean entreeFinie = false;
            while (true) {
                if (!entreeFinie) {
                    int e = codec.dequeueInputBuffer(10000);
                    if (e >= 0) {
                        ByteBuffer b = codec.getInputBuffer(e);
                        b.clear();
                        long t = bande.position * 1000000L / FREQUENCE;
                        int n = bande.remplir(b);
                        entreeFinie = bande.position >= bande.total;
                        codec.queueInputBuffer(e, 0, n, t, entreeFinie ? MediaCodec.BUFFER_FLAG_END_OF_STREAM : 0);
                    }
                }
                int s = codec.dequeueOutputBuffer(info, 10000);
                if (s == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) son.format = codec.getOutputFormat();
                if (s < 0) continue;
                if (info.size > 0 && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                    ByteBuffer b = codec.getOutputBuffer(s);
                    byte[] o = new byte[info.size];
                    b.position(info.offset);
                    b.get(o);
                    son.places.add(new int[] { son.octets.size(), info.size });
                    son.temps.add(info.presentationTimeUs);
                    son.octets.write(o);
                }
                boolean fini = (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                codec.releaseOutputBuffer(s, false);
                if (fini) return son;
            }
        } finally {
            codec.release();
        }
    }

    /** « secondes » : durée voulue. Si les voix durent plus longtemps que l'image, la vidéo recommence. */
    static void assembler(File video, List<Voix> voix, double secondes, File sortie) throws IOException {
        Son son = encoder(new Bande(voix, secondes));
        long total = Math.round(secondes * 1000000);
        MediaExtractor lecteur = new MediaExtractor();
        MediaMuxer mux = null;
        boolean demarre = false;
        try {
            lecteur.setDataSource(video.getAbsolutePath());
            MediaFormat image = null;
            for (int i = 0; i < lecteur.getTrackCount() && image == null; i++) {
                MediaFormat f = lecteur.getTrackFormat(i);
                if (f.getString(MediaFormat.KEY_MIME).startsWith("video/")) { image = f; lecteur.selectTrack(i); }
            }
            if (image == null) throw new IOException("Pas d'image dans cette vidéo");
            mux = new MediaMuxer(sortie.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if (image.containsKey("rotation-degrees")) mux.setOrientationHint(image.getInteger("rotation-degrees"));
            int pisteImage = mux.addTrack(image);
            int pisteSon = mux.addTrack(son.format);
            mux.start();
            demarre = true;

            int taille = 4 * 1024 * 1024;
            if (image.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) taille = Math.max(taille, image.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE));
            ByteBuffer b = ByteBuffer.allocateDirect(taille);
            ByteBuffer aac = ByteBuffer.wrap(son.octets.toByteArray());
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            int prochain = 0;
            long decalage = 0, premier = -1, dernier = 0, longueur = 0;
            int images = 0;
            boolean premierTour = true;
            while (true) {
                b.clear();
                int n = lecteur.readSampleData(b, 0);
                if (n < 0) {
                    if (images == 0) throw new IOException("Vidéo vide");
                    if (premierTour) {
                        premierTour = false;
                        longueur = (dernier - premier) + (images > 1 ? (dernier - premier) / (images - 1) : 100000);
                    }
                    decalage += longueur;
                    if (longueur <= 0 || decalage + 200000 >= total) break;
                    lecteur.seekTo(0, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
                    continue;
                }
                long t = lecteur.getSampleTime();
                if (premierTour) {
                    if (premier < 0) premier = t;
                    premier = Math.min(premier, t);
                    dernier = Math.max(dernier, t);
                    images++;
                }
                long quand = Math.max(0, t - premier) + decalage;
                if (!premierTour && quand >= total) break;
                for (; prochain < son.temps.size() && son.temps.get(prochain) <= quand; prochain++) ecrire(mux, pisteSon, aac, son, prochain, info);
                boolean cle = (lecteur.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0;
                info.set(0, n, quand, cle ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0);
                mux.writeSampleData(pisteImage, b, info);
                lecteur.advance();
            }
            for (; prochain < son.temps.size(); prochain++) ecrire(mux, pisteSon, aac, son, prochain, info);
            mux.stop();
            demarre = false;
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new IOException("Format de vidéo non accepté", e);
        } finally {
            lecteur.release();
            if (mux != null) {
                try { if (demarre) mux.stop(); } catch (IllegalStateException e) { /* fichier incomplet, l'erreur est déjà signalée */ }
                mux.release();
            }
        }
    }

    private static void ecrire(MediaMuxer mux, int piste, ByteBuffer aac, Son son, int i, MediaCodec.BufferInfo info) {
        int[] p = son.places.get(i);
        info.set(p[0], p[1], son.temps.get(i), MediaCodec.BUFFER_FLAG_KEY_FRAME);
        mux.writeSampleData(piste, aac, info);
    }
}
