package ru.mrbedrockpy.resourcedispatcher;

import dev.rollczi.litecommands.annotations.command.Command;
import dev.rollczi.litecommands.annotations.context.Context;
import dev.rollczi.litecommands.annotations.execute.Execute;
import org.bukkit.command.CommandSender;
import ru.mrbedrockpy.bedrocklib.manager.Manager;
import ru.mrbedrockpy.resourcedispatcher.config.LangConfig;

@Command(name = "resourcepack", aliases = {"rp", "pack"})
public class ResourcePackCommand extends Manager<ResourceDispatcher> {

    private final ResourcePackManager manager;

    public ResourcePackCommand(ResourceDispatcher plugin) {
        super(plugin);
        manager = plugin.getResourcePackManager();
    }

    @Execute(name = "reload")
    public void onReload(@Context CommandSender sender) {
        if (!sender.isOp()) return;
        sender.sendMessage(LangConfig.ResourcePack.BUILT_SUCCESS);
        boolean success = manager.buildResourcePack();
        manager.restartHttpServer();
        if (success) {
            sender.sendMessage(LangConfig.ResourcePack.SENT);
            manager.sendToAllPlayers();
        } else {
            sender.sendMessage(LangConfig.ResourcePack.BUILT_FAILED);
        }
    }
}
