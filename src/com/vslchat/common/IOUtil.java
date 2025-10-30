package com.vslchat.common;


import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;


public class IOUtil {
    public static byte[] readAll(File f) throws IOException {
        try (InputStream in = new FileInputStream(f); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            in.transferTo(bos); return bos.toByteArray();
        }
    }


    public static byte[] toPNGBytes(BufferedImage img) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", bos);
        return bos.toByteArray();
    }


    public static BufferedImage scaleMaxW(BufferedImage src, int maxWidth) {
        if (src.getWidth() <= maxWidth) return src;
        int w = maxWidth; int h = (int) ((double) src.getHeight() * w / src.getWidth());
        Image scaled = src.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = out.createGraphics(); g2.drawImage(scaled, 0, 0, null); g2.dispose(); return out;
    }


    // ----- Audio: record microphone to WAV bytes -----
    public static TargetDataLine openMic(AudioFormat format) throws LineUnavailableException {
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        TargetDataLine line = (TargetDataLine) AudioSystem.getLine(info);
        line.open(format); return line;
    }


    public static byte[] captureWavBytes(TargetDataLine line) throws IOException {
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        while (line.isOpen() && line.isActive()) {
            int n = line.read(buf, 0, buf.length);
            if (n > 0) raw.write(buf, 0, n);
        }
        byte[] pcm = raw.toByteArray();
        try (ByteArrayInputStream bais = new ByteArrayInputStream(pcm);
             AudioInputStream ais = new AudioInputStream(bais, line.getFormat(), pcm.length / line.getFormat().getFrameSize());
             ByteArrayOutputStream wav = new ByteArrayOutputStream()) {
            AudioSystem.write(ais, AudioFileFormat.Type.WAVE, wav);
            return wav.toByteArray();
        }
    }


    public static void playWav(byte[] wav) {
        try (AudioInputStream ais = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav))) {
            Clip clip = AudioSystem.getClip();
            clip.open(ais); clip.start();
        } catch (Exception ignored) {}
    }
}