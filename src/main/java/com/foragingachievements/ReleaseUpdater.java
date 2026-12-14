package com.foragingachievements;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipInputStream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModOrigin;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class ReleaseUpdater {
    private static final Logger LOG = LoggerFactory.getLogger("ForagingAchievements");
    private static final String REPO = "speri-1/ForagingAchievments";
    private static final URI LATEST = URI.create("https://api.github.com/repos/" + REPO + "/releases/latest");
    private static final String DOWNLOAD = "https://github.com/" + REPO + "/releases/download/";
    private static final String MOD_ID = "foraging-achievements";
    private static final Pattern STABLE_VERSION = Pattern.compile("[0-9]+\\.[0-9]+\\.[0-9]+");
    private static final Pattern DIGEST = Pattern.compile("[a-f0-9]{64}");
    private static final int MAX_RELEASE_BYTES = 256 * 1024;
    private static final int MAX_JAR_BYTES = 4 * 1024 * 1024;
    private static final int MAX_MANIFEST_BYTES = 32 * 1024;
    private static final Duration NETWORK_TIMEOUT = Duration.ofSeconds(8);
    private static final String INSTALLER_CLASS = UpdateInstaller.class.getName();
    private static final String INSTALLER_FILE = INSTALLER_CLASS.replace('.', '/') + ".class";

    private record Package(Path installed, byte[] jar, String previousHash, String newHash) {}

    private final Path disabledFlag;
    private volatile Package pending;

    ReleaseUpdater(Path configFolder) {
        disabledFlag = configFolder.resolve("disable-auto-updates");
    }

    void start() {
        if (Files.exists(disabledFlag)) return;
        Thread.ofVirtual().name("ForagingAchievements release check").start(() -> {
            try {
                FabricLoader loader = FabricLoader.getInstance();
                if (loader.isDevelopmentEnvironment()) return;
                var current = loader.getModContainer(MOD_ID).orElseThrow();
                if (current.getOrigin().getKind() != ModOrigin.Kind.PATH) return;
                List<Path> paths = current.getOrigin().getPaths();
                if (paths.size() != 1) return;
                Path installed = paths.getFirst();
                if (!Files.isRegularFile(installed) || Files.isSymbolicLink(installed)
                    || !installed.getFileName().toString().endsWith(".jar")) return;
                installed = installed.toRealPath();
                if (!installed.getParent().equals(loader.getGameDir().resolve("mods").toRealPath())) return;
                String game = loader.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
                pending = findUpdate(installed, current.getMetadata().getVersion().getFriendlyString(), game);
                if (pending != null) LOG.info("A verified ForagingAchievements update will install after Minecraft closes");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                LOG.debug("ForagingAchievements release check could not complete", e);
            }
        });
    }

    private static Package findUpdate(Path installed, String current, String game) throws Exception {
        if (!STABLE_VERSION.matcher(current).matches() || !game.matches("[0-9]+\\.[0-9]+(?:\\.[0-9]+)?")) return null;
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(NETWORK_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL).build()) {
            JsonObject release = json(read(http, LATEST, "application/vnd.github+json", MAX_RELEASE_BYTES));
            if (release.get("draft").getAsBoolean() || release.get("prerelease").getAsBoolean()) return null;
            String tag = release.get("tag_name").getAsString();
            if (!tag.startsWith("v")) return null;
            String version = tag.substring(1);
            if (!STABLE_VERSION.matcher(version).matches()
                || Version.parse(version).compareTo(Version.parse(current)) <= 0) return null;
            String name = "ForagingAchievements-" + game + "-" + version + ".jar";
            for (var entry : release.getAsJsonArray("assets")) {
                JsonObject asset = entry.getAsJsonObject();
                if (!name.equals(asset.get("name").getAsString()) || !"uploaded".equals(asset.get("state").getAsString())) continue;
                if (!asset.has("digest") || asset.get("digest").isJsonNull()) return null;
                String digest = asset.get("digest").getAsString();
                int size = asset.get("size").getAsInt();
                String url = DOWNLOAD + tag + "/" + name;
                if (!digest.startsWith("sha256:") || !DIGEST.matcher(digest.substring(7)).matches()
                    || size <= 0 || size > MAX_JAR_BYTES || !url.equals(asset.get("browser_download_url").getAsString())) return null;
                byte[] jar = read(http, URI.create(url), "application/octet-stream", MAX_JAR_BYTES);
                String hash = digest.substring(7);
                if (jar.length != size || !UpdateInstaller.sha256(jar).equals(hash) || !matchesManifest(jar, version, game)) return null;
                return new Package(installed, jar, UpdateInstaller.sha256(Files.readAllBytes(installed)), hash);
            }
            return null;
        }
    }

    private static byte[] read(HttpClient http, URI url, String accept, int limit) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(url).timeout(NETWORK_TIMEOUT).header("Accept", accept).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream body = response.body()) {
            if (response.statusCode() != 200) throw new IOException("GitHub returned HTTP " + response.statusCode());
            return readLimited(body, limit);
        }
    }

    private static byte[] readLimited(InputStream body, int limit) throws IOException {
        byte[] value = body.readNBytes(limit + 1);
        if (value.length > limit) throw new IOException("Update file exceeds size limit");
        return value;
    }

    private static JsonObject json(byte[] bytes) {
        return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static boolean matchesManifest(byte[] jar, String version, String game) throws IOException {
        try (var zip = new ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.getName().equals("fabric.mod.json")) continue;
                JsonObject meta = json(readLimited(zip, MAX_MANIFEST_BYTES));
                return MOD_ID.equals(meta.get("id").getAsString()) && version.equals(meta.get("version").getAsString())
                    && game.equals(meta.getAsJsonObject("depends").get("minecraft").getAsString());
            }
        }
        return false;
    }

    void installOnExit() {
        Package update = pending;
        if (update == null || Files.exists(disabledFlag)) return;
        Path stage = null;
        Path helper = null;
        try {
            stage = Files.createTempFile(update.installed().getParent(), "ForagingAchievements-", ".pending");
            Files.write(stage, update.jar());
            helper = Files.createTempDirectory("foraging-update-");
            Path entry = helper.resolve(INSTALLER_FILE);
            Files.createDirectories(entry.getParent());
            try (InputStream source = UpdateInstaller.class.getResourceAsStream("/" + INSTALLER_FILE)) {
                if (source == null) throw new IOException("Missing updater helper");
                Files.copy(source, entry);
            }
            Path javaBin = Path.of(System.getProperty("java.home"), "bin");
            Path launcher = javaBin.resolve("javaw.exe");
            if (!Files.isRegularFile(launcher)) launcher = javaBin.resolve("java");
            new ProcessBuilder(launcher.toString(), "-cp", helper.toString(), INSTALLER_CLASS,
                Long.toString(ProcessHandle.current().pid()), update.installed().toString(), stage.toString(),
                update.previousHash(), update.newHash(), helper.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        } catch (IOException e) {
            LOG.warn("Could not schedule the ForagingAchievements update", e);
            UpdateInstaller.deleteQuietly(stage);
            if (helper != null) UpdateInstaller.cleanHelper(helper);
        }
    }
}
