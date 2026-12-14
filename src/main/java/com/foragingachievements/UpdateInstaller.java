package com.foragingachievements;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

/** Runs outside Minecraft so the mod JAR is unlocked before it is replaced. */
public final class UpdateInstaller {
    private UpdateInstaller() {}

    public static void main(String[] arguments) throws Exception {
        if (arguments.length != 6) return;
        Path target = Path.of(arguments[1]);
        Path candidate = Path.of(arguments[2]);
        Path helper = Path.of(arguments[5]);
        try {
            var game = ProcessHandle.of(Long.parseLong(arguments[0]));
            if (game.isPresent()) game.get().onExit().get(90, TimeUnit.SECONDS);
            if (Files.isSymbolicLink(target) || Files.isSymbolicLink(candidate)
                || !sha256(Files.readAllBytes(target)).equals(arguments[3])
                || !sha256(Files.readAllBytes(candidate)).equals(arguments[4])) return;
            Files.move(candidate, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            deleteQuietly(candidate);
            cleanHelper(helper);
        }
    }

    static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static void cleanHelper(Path helper) {
        if (!helper.getFileName().toString().startsWith("foraging-update-")) return;
        Path root = helper.resolve("com");
        Path packageDirectory = root.resolve("foragingachievements");
        deleteQuietly(packageDirectory.resolve("UpdateInstaller.class"));
        deleteQuietly(packageDirectory);
        deleteQuietly(root);
        deleteQuietly(helper);
    }

    static void deleteQuietly(Path file) {
        if (file == null) return;
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // A locked temporary file is safer to leave in place.
        }
    }
}
