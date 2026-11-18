package fr.x9nico.viacheckconnection.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ConsoleCommandSource;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.viaversion.viaversion.api.Via;
import fr.x9nico.viacheckconnection.common.ReloadCommand;
import fr.x9nico.viacheckconnection.common.VersionMessages;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Path;

public final class VelocityConnectionPlugin {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;

    @Inject
    public VelocityConnectionPlugin(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        VersionMessages messages;
        try {
            messages = new VersionMessages(dataDirectory);
        } catch (IOException exception) {
            logger.error("Could not load config.yml", exception);
            return;
        }

        proxy.getEventManager().register(this, ServerPostConnectEvent.class, connected -> {
            Player player = connected.getPlayer();
            int protocol = Via.getAPI().getPlayerProtocolVersion(player.getUniqueId()).getOriginalVersion();
            messages.messageForProtocol(protocol).ifPresent(message -> player.sendMessage(LEGACY.deserialize(message)));
        });

        SimpleCommand command = invocation -> {
            CommandSource source = invocation.source();
            boolean allowed = source instanceof ConsoleCommandSource || source.hasPermission(ReloadCommand.PERMISSION);
            ReloadCommand.execute(messages, allowed, invocation.arguments(),
                    message -> source.sendMessage(LEGACY.deserialize(message)),
                    exception -> logger.warn("Could not reload config.yml", exception));
        };
        var commandManager = proxy.getCommandManager();
        commandManager.register(commandManager.metaBuilder("viacheck").plugin(this).build(), command);
    }
}
