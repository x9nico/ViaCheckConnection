package fr.x9nico.viacheckconnection.common;

import java.io.IOException;
import java.util.function.Consumer;

public final class ReloadCommand {
    public static final String PERMISSION = "viacheck.use";

    private ReloadCommand() {
    }

    public static void execute(
        VersionMessages messages,
        boolean allowed,
        String[] args,
        Consumer<String> reply,
        Consumer<IOException> logFailure
    ) {
        if (!allowed) {
            reply.accept("&cYou do not have permission to use this command.");
            return;
        }
        if (args.length != 1 || !args[0].equalsIgnoreCase("reload")) {
            reply.accept("&cUsage: /viacheck reload");
            return;
        }

        try {
            messages.reload();
            reply.accept("&aViaCheckConnection configuration reloaded.");
        } catch (IOException exception) {
            logFailure.accept(exception);
            reply.accept("&cCould not reload config.yml. The previous settings are still active.");
        }
    }
}
