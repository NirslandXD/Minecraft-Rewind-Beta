package net.minecraft.src;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

final class RewindClientBlockSounds {
    private static final int MAX_SAMPLE_BYTES = 65536;
    private static volatile SoundPool sounds = new SoundPool();

    private RewindClientBlockSounds() {
    }

    static void start(File gameDirectory) {
        Thread loader = new Thread(() -> {
            try {
                sounds = load(new File(gameDirectory, "rewind-block-sounds").toPath(), true);
            } catch(IOException error) {
                System.err.println("Could not load modern block sounds: " + error.getMessage());
            }
        }, "Rewind block sound loader");
        loader.setDaemon(true);
        loader.start();
    }

    static SoundPool load(Path cache, boolean allowDownload) throws IOException {
        SoundPool pool = new SoundPool();
        Map<String, Path> samples = new HashMap<>();
        Files.createDirectories(cache);
        int failures = 0;
        try(InputStream manifest = RewindClientBlockSounds.class.getResourceAsStream("/rewind/block-sounds.txt")) {
            if(manifest == null) {
                throw new IOException("Missing block sound manifest");
            }
            try(BufferedReader lines = new BufferedReader(new InputStreamReader(manifest, StandardCharsets.US_ASCII))) {
                String line;
                while((line = lines.readLine()) != null) {
                    if(line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] entry = line.split(" ");
                    for(int i = 1; i < entry.length; ++i) {
                        String hash = entry[i];
                        if(!samples.containsKey(hash)) {
                            Path sample = cache.resolve(hash + ".ogg");
                            boolean available = false;
                            try {
                                available = Files.isRegularFile(sample) && Files.size(sample) <= MAX_SAMPLE_BYTES
                                        && matchesHash(Files.readAllBytes(sample), hash);
                                if(!available && allowDownload && failures < 2) {
                                    fetch(sample, hash);
                                    available = true;
                                    failures = 0;
                                }
                            } catch(IOException error) {
                                ++failures;
                                System.err.println("Could not cache modern block sound: " + error.getMessage());
                            }
                            samples.put(hash, available ? sample : null);
                        }
                        Path sample = samples.get(hash);
                        if(sample != null) {
                            pool.addSound(entry[0] + i + ".ogg", sample.toFile());
                        }
                    }
                }
            }
        }
        return pool;
    }

    static SoundPoolEntry find(SoundPool vanilla, String event) {
        if(event == null || !event.contains(".rewind")) {
            return vanilla.getRandomSoundFromSoundPool(event);
        }
        String modernEvent = event.startsWith("place.") ? "break." + event.substring(6) : event;
        SoundPoolEntry sample = sounds.getRandomSoundFromSoundPool(modernEvent);
        if(sample != null) {
            return sample;
        }
        SoundPoolEntry fallback = vanilla.getRandomSoundFromSoundPool(fallback(event));
        return fallback != null ? fallback : vanilla.getRandomSoundFromSoundPool(event);
    }

    static String fallback(String event) {
        switch(event.substring(event.indexOf('.') + 1)) {
        case "rewindstone":
        case "rewindmetal":
        case "rewindobsidian":
            return "step.stone";
        case "rewindgrass":
            return "step.grass";
        case "rewindwool":
            return "step.cloth";
        case "rewindslime":
            return "mob.slime";
        default:
            return event;
        }
    }

    private static void fetch(Path destination, String hash) throws IOException {
        URLConnection connection = new URL("https://resources.download.minecraft.net/" + hash.substring(0, 2) + "/" + hash).openConnection();
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(12000);
        byte[] buffer = new byte[MAX_SAMPLE_BYTES + 1];
        int size = 0;
        try(InputStream stream = connection.getInputStream()) {
            int read;
            while(size < buffer.length && (read = stream.read(buffer, size, buffer.length - size)) != -1) {
                size += read;
            }
        }
        byte[] sample = Arrays.copyOf(buffer, size);
        if(size > MAX_SAMPLE_BYTES || !matchesHash(sample, hash)) {
            throw new IOException("Block sound checksum mismatch " + hash);
        }
        Path temporary = Files.createTempFile(destination.getParent(), "sound-", ".tmp");
        try {
            Files.write(temporary, sample);
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch(AtomicMoveNotSupportedException ignored) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static boolean matchesHash(byte[] sample, String hash) {
        byte[] digest;
        try {
            digest = MessageDigest.getInstance("SHA-1").digest(sample);
        } catch(NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
        StringBuilder actual = new StringBuilder(40);
        for(byte value : digest) {
            actual.append(Character.forDigit((value & 255) >>> 4, 16));
            actual.append(Character.forDigit(value & 15, 16));
        }
        return hash.contentEquals(actual);
    }
}
