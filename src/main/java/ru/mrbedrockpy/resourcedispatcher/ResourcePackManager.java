package ru.mrbedrockpy.resourcedispatcher;

import com.sun.net.httpserver.HttpServer;
import lombok.Getter;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;
import ru.mrbedrockpy.bedrocklib.manager.Manager;
import ru.mrbedrockpy.resourcedispatcher.config.LangConfig;
import ru.mrbedrockpy.resourcedispatcher.config.MainConfig;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Scanner;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Getter
public class ResourcePackManager extends Manager<ResourceDispatcher> {

    private final Path BUILD_ARCHIVE;
    private final File packFolder;
    private String resourcePackHash;
    private boolean isBuilt = false;

    private HttpServer httpServer;
    private String packUrl;

    public ResourcePackManager(ResourceDispatcher plugin) {
        super(plugin);
        this.BUILD_ARCHIVE = new File(plugin.getDataFolder(), "pack.zip").toPath();
        this.packFolder = new File(plugin.getDataFolder(), "pack");
        buildResourcePack();
        startHttpServer();
    }

    public boolean buildResourcePack() {
        try {
            Path sourceFolder = packFolder.toPath();
            createPackMcMeta();
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(BUILD_ARCHIVE))) {
                Files.walk(sourceFolder)
                        .filter(path -> !Files.isDirectory(path))
                        .filter(this::isValidResourceFile)
                        .forEach(path -> {
                            try {
                                String rel = sourceFolder.relativize(path).toString().replace("\\", "/");
                                zos.putNextEntry(new ZipEntry(rel));
                                Files.copy(path, zos);
                                zos.closeEntry();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        });
            }
            this.resourcePackHash = generateHash(BUILD_ARCHIVE);
            this.isBuilt = true;
            getPlugin().getLogger().info(LangConfig.System.RELOAD + " Hash: " + resourcePackHash);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void sendToAllPlayers() {
        if (!isBuilt) if (!buildResourcePack()) return;
        Bukkit.getOnlinePlayers().forEach(this::sendResourcePack);
    }

    public void stopHttpServer() {
        if (httpServer != null) {
            httpServer.stop(0);
            getPlugin().getLogger().info(LangConfig.System.HTTP_STOPPED);
        }
    }

    public void restartHttpServer() {
        stopHttpServer();
        startHttpServer();
    }

    public void sendResourcePack(Player player) {
        if (!isBuilt || resourcePackHash == null) {
            getPlugin().getLogger().warning(LangConfig.ResourcePack.UNAVAILABLE);
            player.sendMessage(LangConfig.ResourcePack.UNAVAILABLE);
            return;
        }
        try {
            ResourcePackInfo packInfo = ResourcePackInfo.resourcePackInfo()
                    .uri(URI.create(packUrl))
                    .hash(resourcePackHash)
                    .build();
            ResourcePackRequest request = ResourcePackRequest.resourcePackRequest()
                    .packs(packInfo)
                    .prompt(Component.text(LangConfig.ResourcePack.PROMPT).color(NamedTextColor.GREEN))
                    .required(true)
                    .build();
            player.sendResourcePacks(request);
            getPlugin().getLogger().info(LangConfig.ResourcePack.SENT_TO_PLAYER.replace("{player}", player.getName()));
        } catch (Exception e) {
            getPlugin().getLogger().severe(
                    LangConfig.ResourcePack.SEND_FAILED_LOG
                            .replace("{player}", player.getName())
                            .replace("{error}", e.getMessage())
            );
            player.sendMessage(LangConfig.ResourcePack.SEND_FAILED);
            throw new RuntimeException(e);
        }
    }

    private void startHttpServer() {
        try {
            int port = MainConfig.PORT;
            httpServer = HttpServer.create(new InetSocketAddress(port), 0);
            httpServer.createContext("/pack.zip", exchange -> {
                File file = BUILD_ARCHIVE.toFile();
                if (!file.exists()) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                getPlugin().getLogger().info("Serving pack from: " + file.getAbsolutePath());
                exchange.getResponseHeaders().add("Content-Type", "application/zip");
                exchange.getResponseHeaders().add("Content-Encoding", "identity");
                exchange.sendResponseHeaders(200, file.length());
                try (OutputStream os = exchange.getResponseBody();
                     InputStream is = new FileInputStream(file)) {
                    is.transferTo(os);
                }
            });
            httpServer.start();
            String host = Bukkit.getIp().isEmpty() ? detectExternalIp() : Bukkit.getIp();
            this.packUrl = "http://" + host + ":" + port + "/pack.zip";
            getPlugin().getLogger().info(LangConfig.System.HTTP_STARTED.replace("{url}", packUrl));
        } catch (IOException e) {
            getPlugin().getLogger().severe(LangConfig.System.HTTP_FAILED.replace("{error}", e.getMessage()));
            throw new RuntimeException(e);
        }
    }

    private String detectExternalIp() {
        if (!MainConfig.IP_ADDRESS.equals("auto")) return MainConfig.IP_ADDRESS;
        try (Scanner s = new Scanner(new URL("https://api.ipify.org").openStream(), StandardCharsets.UTF_8)) {
            return s.nextLine();
        } catch (Exception e) {
            getPlugin().getLogger().warning(LangConfig.System.IP_DETECT_FAILED);
            return "127.0.0.1";
        }
    }

    private void createPackMcMeta() throws IOException {
        Path mcmetaPath = new File(packFolder, "pack.mcmeta").toPath();
        if (!Files.exists(mcmetaPath)) {
            String mcmetaContent = "{\n" +
                    "    \"pack\": {\n" +
                    "        \"pack_format\": 34,\n" +
                    "        \"description\": \"Custom Resource Pack\"\n" +
                    "    }\n" +
                    "}";
            Files.write(mcmetaPath, mcmetaContent.getBytes());
        }
    }

    private boolean isValidResourceFile(Path path) {
        String fileName = path.toString().toLowerCase();
        return !fileName.contains(BUILD_ARCHIVE.toString()) &&
                !fileName.endsWith(".yml") &&
                (
                        fileName.endsWith(".png") ||
                        fileName.endsWith(".json") ||
                        fileName.endsWith(".mcmeta") ||
                        fileName.endsWith(".ogg") ||
                        fileName.endsWith(".wav") ||
                        fileName.endsWith(".mp3")
                );
    }

    private String generateHash(Path file) throws IOException {
        try (InputStream is = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buffer = new byte[1024];
            int read;
            while ((read = is.read(buffer)) > 0) digest.update(buffer, 0, read);
            return bytesToHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) result.append(String.format("%02x", b));
        return result.toString();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(getPlugin(), () -> {
            if (player.isOnline() && getPlugin().getResourcePackManager().isBuilt()) {
                getPlugin().getResourcePackManager().sendResourcePack(player);
            }
        }, 20);
    }
}
