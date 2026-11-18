package fr.x9nico.viacheckconnection.bungee;

import com.viaversion.viaversion.api.Via;
import fr.x9nico.viacheckconnection.common.ReloadCommand;
import fr.x9nico.viacheckconnection.common.VersionMessages;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ServerSwitchEvent;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.event.EventHandler;

import java.io.IOException;
import java.util.logging.Level;

public final class BungeeConnectionPlugin extends Plugin implements Listener {
    private VersionMessages messages;
    private boolean viaAvailable;

    @Override
    public void onEnable() {
        try {
            messages = new VersionMessages(getDataFolder().toPath());
        } catch (IOException exception) {
            getLogger().log(Level.SEVERE, "Could not load config.yml", exception);
            return;
        }

        viaAvailable = isViaVersionAvailable();
        getLogger().info(viaAvailable ? "Reading client protocols through ViaVersion." : "Reading client protocols through BungeeCord.");
        getProxy().getPluginManager().registerListener(this, this);
        getProxy().getPluginManager().registerCommand(this, new Command("viacheck") {
            @Override
            public void execute(CommandSender sender, String[] args) {
                boolean allowed = !(sender instanceof ProxiedPlayer)
                        || sender.hasPermission(ReloadCommand.PERMISSION);
                ReloadCommand.execute(messages, allowed, args, message -> sender.sendMessage(format(message)),
                        exception -> getLogger().log(Level.WARNING, "Could not reload config.yml", exception));
            }
        });
    }

    @EventHandler
    public void onServerSwitch(ServerSwitchEvent event) {
        ProxiedPlayer player = event.getPlayer();
        int protocol = clientProtocol(player);
        messages.messageForProtocol(protocol).ifPresent(message -> player.sendMessage(format(message)));
    }

    private boolean isViaVersionAvailable() {
        if (getProxy().getPluginManager().getPlugin("ViaVersion") == null) {
            return false;
        }
        try {
            return Via.isLoaded();
        } catch (LinkageError error) {
            getLogger().log(Level.WARNING, "The installed ViaVersion API is unavailable. Using BungeeCord's client protocol.", error);
            return false;
        }
    }

    private int clientProtocol(ProxiedPlayer player) {
        if (viaAvailable) {
            var protocol = Via.getAPI().getPlayerProtocolVersion(player.getUniqueId());
            if (protocol.isKnown()) {
                return protocol.getOriginalVersion();
            }
        }
        return player.getPendingConnection().getVersion();
    }

    private static BaseComponent format(String message) {
        return TextComponent.fromLegacy(ChatColor.translateAlternateColorCodes('&', message));
    }
}
