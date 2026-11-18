package fr.x9nico.viacheckconnection.paper;

import com.viaversion.viaversion.api.Via;
import fr.x9nico.viacheckconnection.common.ReloadCommand;
import fr.x9nico.viacheckconnection.common.VersionMessages;
import java.io.IOException;
import java.util.Objects;
import java.util.logging.Level;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class ViaCheckPaperPlugin extends JavaPlugin implements Listener {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private VersionMessages messages;

    @Override
    public void onEnable() {
        try {
            messages = new VersionMessages(getDataFolder().toPath());
        } catch (IOException exception) {
            getLogger().log(Level.SEVERE, "Could not load config.yml. Disabling ViaCheckConnection.", exception);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        Objects.requireNonNull(getCommand("viacheck")).setExecutor((sender, command, label, args) -> {
            ReloadCommand.execute(
                messages,
                sender instanceof ConsoleCommandSender || sender.hasPermission(ReloadCommand.PERMISSION),
                args,
                reply -> sender.sendMessage(LEGACY.deserialize(reply)),
                exception -> getLogger().log(Level.WARNING, "Could not reload config.yml.", exception)
            );
            return true;
        });
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        int protocol = Via.getAPI().getPlayerProtocolVersion(player.getUniqueId()).getOriginalVersion();
        messages.messageForProtocol(protocol)
            .ifPresent(message -> player.sendMessage(LEGACY.deserialize(message)));
    }
}
