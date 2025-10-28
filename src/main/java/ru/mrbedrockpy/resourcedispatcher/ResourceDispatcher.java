package ru.mrbedrockpy.resourcedispatcher;

import dev.rollczi.litecommands.LiteCommands;
import dev.rollczi.litecommands.bukkit.LiteBukkitFactory;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import ru.mrbedrockpy.bedrocklib.BedrockPlugin;
import ru.mrbedrockpy.bedrocklib.config.ConfigManager;
import ru.mrbedrockpy.bedrocklib.serialization.DefaultSerializeConfig;
import ru.mrbedrockpy.bedrocklib.serialization.Serializer;
import ru.mrbedrockpy.resourcedispatcher.config.LangConfig;
import ru.mrbedrockpy.resourcedispatcher.config.MainConfig;

import java.io.File;

@Getter
public final class ResourceDispatcher extends BedrockPlugin<ResourceDispatcher> {

    private LiteCommands<CommandSender> liteCommands;

    private ConfigManager<ResourceDispatcher> configManager;

    private ResourcePackManager resourcePackManager;

    @Override
    protected void registerConfigs() {
        {
            File packFolder = new File(getDataFolder(), "pack");
            new File(packFolder, "assets").mkdirs();
            new File(packFolder, "textures").mkdirs();
            new File(packFolder, "models").mkdirs();
            new File(packFolder, "sounds").mkdirs();
        }

        this.configManager = ConfigManager.builder()
                .withConfigs(
                        MainConfig.class,
                        LangConfig.class
                )
                .withPluginFolder(getDataFolder())
                .build(this, getSerializeConfig());
    }

    @Override
    protected void registerManagers() {
        this.resourcePackManager = new ResourcePackManager(this);
    }

    @Override
    protected void registerCommands() {
        this.liteCommands = LiteBukkitFactory.builder(this)
                .commands(new ResourcePackCommand(this))
                .settings(settings -> settings.nativePermissions(true))
                .build();
    }

    @Override
    protected void unregisterCommands() {
        if (this.liteCommands != null) liteCommands.unregister();
    }

    @Override
    protected void saveManagers() {
        if (this.resourcePackManager != null) this.resourcePackManager.stopHttpServer();
    }

    @Override
    protected void saveConfigs() {
        if (this.configManager != null) configManager.saveConfigs();
    }
}
