package fr.x9nico.viacheckconnection.common;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.representer.Representer;

public final class VersionMessages {

    private static final String CONFIG_FILE_NAME = "config.yml";
    private static final Pattern VERSION_KEY = Pattern.compile("v[0-9]+(?:_[0-9]+)+");
    private static final String LEGACY_BUNGEE_LINE =
            "v1_16_1: \"&6[ViaCheck] &rYou are connected to the server with version &b&o1.16.1\"";
    private static final Pattern LEGACY_BUNGEE_TYPO =
            Pattern.compile("(?m)^" + Pattern.quote(LEGACY_BUNGEE_LINE + ".") + "$");

    private final Path configFile;
    private final Map<String, String> defaultMessages;
    private volatile Map<String, String> configuredMessages;

    public VersionMessages(Path dataDirectory) throws IOException {
        configFile = dataDirectory.resolve(CONFIG_FILE_NAME);
        byte[] defaultConfig;
        try (InputStream resource = VersionMessages.class.getResourceAsStream(CONFIG_FILE_NAME)) {
            if (resource == null) {
                throw new IOException("The bundled " + CONFIG_FILE_NAME + " is missing");
            }
            defaultConfig = resource.readAllBytes();
        }
        defaultMessages = parse(new String(defaultConfig, StandardCharsets.UTF_8), "bundled " + CONFIG_FILE_NAME);
        installDefaultConfig(dataDirectory, defaultConfig);
        reload();
    }

    public synchronized void reload() throws IOException {
        String content = Files.readString(configFile, StandardCharsets.UTF_8);
        // The old BungeeCord default contained a stray period after this exact quoted value.
        content = LEGACY_BUNGEE_TYPO.matcher(content).replaceFirst(LEGACY_BUNGEE_LINE);
        configuredMessages = parse(content, configFile.toString());
    }

    public Optional<String> messageForProtocol(int protocolId) {
        List<String> keys = ProtocolVersions.configKeys(protocolId);
        return findMessage(configuredMessages, keys)
                .or(() -> findMessage(defaultMessages, keys))
                .filter(message -> !message.isBlank());
    }

    private void installDefaultConfig(Path dataDirectory, byte[] defaultConfig) throws IOException {
        if (Files.exists(configFile)) {
            return;
        }
        Files.createDirectories(dataDirectory);
        Path temporaryFile = Files.createTempFile(dataDirectory, ".config-", ".tmp");
        try {
            Files.write(temporaryFile, defaultConfig);
            Files.move(temporaryFile, configFile);
        } catch (FileAlreadyExistsException ignored) {
            // Another writer created the config while the default was being prepared.
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private static Optional<String> findMessage(Map<String, String> messages, List<String> keys) {
        for (String key : keys) {
            String message = messages.get(key);
            if (message != null) {
                return Optional.of(message);
            }
        }
        return Optional.empty();
    }

    private static Map<String, String> parse(String content, String source) throws IOException {
        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setAllowDuplicateKeys(false);
        DumperOptions dumperOptions = new DumperOptions();
        Yaml yaml = new Yaml(new SafeConstructor(loaderOptions), new Representer(dumperOptions), dumperOptions,
                loaderOptions);

        Object document;
        try {
            document = yaml.load(content);
        } catch (YAMLException exception) {
            throw new IOException("Invalid YAML in " + source + ": " + exception.getMessage(), exception);
        }
        if (document == null) {
            return Map.of();
        }
        if (!(document instanceof Map<?, ?> entries)) {
            throw new IOException(source + " must contain a mapping of message keys to text");
        }

        Map<String, String> messages = new HashMap<>();
        for (Map.Entry<?, ?> entry : entries.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IOException(source + " must use string keys");
            }
            if (!key.equals("unknown_version") && !VERSION_KEY.matcher(key).matches()) {
                continue;
            }
            if (!(entry.getValue() instanceof String message)) {
                throw new IOException(source + ": " + key + " must be a string");
            }
            messages.put(key, message);
        }
        return Map.copyOf(messages);
    }
}
