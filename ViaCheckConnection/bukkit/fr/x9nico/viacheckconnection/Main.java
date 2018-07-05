package fr.x9nico.viacheckconnection;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import us.myles.ViaVersion.api.Via;
import us.myles.ViaVersion.api.protocol.ProtocolVersion;

public class Main extends JavaPlugin implements Listener{

	FileConfiguration config;

	private finsl String DEFAULT_MESSAGE = "&6[ViaCheck] &rYou are connected to the server with version &b&o%s";
	
	@Override
	public void onEnable() {
		
		// Info
		getLogger().info("You are using the plugin on a Spigot server");
		getLogger().info("Plugin version: "+getDescription().getVersion());
		
		// Listeners
		getServer().getPluginManager().registerEvents(this, this);
		
		// Config
		getConfig().options().copyDefaults(true);
		
		// Add default messages
        	for(ProtocolVersion version : ProtocolVersion.getProtocols()) {
            		String name = version.getName().startsWith("v") ? version.getName().substring(1).replace("_", ".") : "unknown";
            		getConfig().addDefault(version.getName(), String.format(defaultMessage, name));
        	}
		
		saveConfig();
		
		
		boolean isUpdate = Updater.checkForUpdate(this, 31805, false);
		if(isUpdate){
			getLogger().info("We found a plugin update! Downloading it...");
			boolean success = Updater.download(this, 31805);
			if(success){
				getLogger().info("The plugin has been updated, please restart the server.");
			} else {
				getLogger().info("The plugin couldn't be updated. Either Spiget is down or you're using a dev version.");
			}
		}
		
		// Useless
		/*
		if(Bukkit.getVersion().contains("1.12") || Bukkit.getVersion().contains("1.11") || Bukkit.getVersion().contains("1.10") || Bukkit.getVersion().contains("1.9")) {
			getServer().getPluginManager().enablePlugin(this);
		}
		*/
		
		new Metrics(this);
	}

	@EventHandler
	public void join(PlayerJoinEvent e){
		Player p = e.getPlayer();
		ProtocolVersion version = ProtocolVersion.getProtocol(Via.getAPI().getPlayerVersion(UUID.randomUUID()));
		
		String configMessage = getConfig().getString(version.getName(), DEFAULT_MESSAGE);
		configMessage = ChatColor.translateAlternateColorCodes('&', String.format(configMessage, version.getName()));
		
        	player.sendMessage(configMessage);
	}


}
