package fr.x9nico.viacheckconnection.common;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.api.protocol.version.VersionType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class VersionMessagesTest {

    private static final int PROTOCOL_1_9 = 107;
    private static final int PROTOCOL_1_16_1 = 736;
    private static final int PROTOCOL_26_3 = 777;
    private static final int EXPECTED_PROTOCOL_26_4 = 778;
    private static final int UNKNOWN_PROTOCOL = Integer.MAX_VALUE;

    @TempDir
    Path directory;

    @Test
    void copiesTheBundledConfigWhenMissing() throws IOException {
        Path pluginDirectory = directory.resolve("ViaCheckConnection");

        VersionMessages messages = new VersionMessages(pluginDirectory);

        try (InputStream resource = VersionMessages.class.getResourceAsStream("config.yml")) {
            assertArrayEquals(resource.readAllBytes(), Files.readAllBytes(pluginDirectory.resolve("config.yml")));
        }
        assertTrue(messages.messageForProtocol(PROTOCOL_26_3).orElseThrow().contains("26.3"));
    }

    @Test
    void prefersAnExistingLegacyAliasOverTheBundledDefault() throws IOException {
        Path config = directory.resolve("config.yml");
        Files.writeString(config, "v1_9: 'Version personnalisée'\n");

        VersionMessages messages = new VersionMessages(directory);

        assertEquals("Version personnalisée", messages.messageForProtocol(PROTOCOL_1_9).orElseThrow());
        assertTrue(messages.messageForProtocol(PROTOCOL_26_3).orElseThrow().contains("26.3"));

        Files.writeString(config, "v1_9_0: 'Preferred message'\nv1_9: 'Alternate message'\n");
        messages.reload();

        assertEquals("Preferred message", messages.messageForProtocol(PROTOCOL_1_9).orElseThrow());
    }

    @Test
    void resolvesThe26_4MessageForExistingConfigurations() throws IOException {
        Path config = directory.resolve("config.yml");
        String existingConfig = "unknown_version: 'Custom fallback'\n";
        Files.writeString(config, existingConfig);
        VersionMessages messages = new VersionMessages(directory);

        assertTrue(messages.messageForProtocol(EXPECTED_PROTOCOL_26_4).orElseThrow().endsWith("26.4"));
        assertEquals(existingConfig, Files.readString(config));

        Files.writeString(config, existingConfig + "v26_4: 'Welcome to 26.4'\n");
        messages.reload();

        assertEquals("Welcome to 26.4", messages.messageForProtocol(EXPECTED_PROTOCOL_26_4).orElseThrow());
        assertEquals("Custom fallback", messages.messageForProtocol(UNKNOWN_PROTOCOL).orElseThrow());
    }

    @Test
    void loadsTheOldBungeeDefaultWithoutRewritingTheFile() throws IOException {
        String legacyMessage = "&6[ViaCheck] &rYou are connected to the server with version &b&o1.16.1";
        String legacyConfig = "# Old Bungee default\r\nv1_16_1: \"" + legacyMessage + "\".\r\n";
        Path config = directory.resolve("config.yml");
        Files.writeString(config, legacyConfig);

        VersionMessages messages = new VersionMessages(directory);

        assertEquals(legacyMessage, messages.messageForProtocol(PROTOCOL_1_16_1).orElseThrow());
        assertEquals(legacyConfig, Files.readString(config));
    }

    @Test
    void emptyFileUsesDefaultsAndBlankMessagesSuppressDelivery() throws IOException {
        Path config = directory.resolve("config.yml");
        Files.createFile(config);
        VersionMessages messages = new VersionMessages(directory);
        assertTrue(messages.messageForProtocol(PROTOCOL_1_9).isPresent());
        assertTrue(messages.messageForProtocol(UNKNOWN_PROTOCOL).isPresent());

        Files.writeString(config, """
                v1_9_0: ' '
                v1_9: 'Alternate message'
                unknown_version: ''
                """);
        messages.reload();

        assertTrue(messages.messageForProtocol(PROTOCOL_1_9).isEmpty());
        assertTrue(messages.messageForProtocol(UNKNOWN_PROTOCOL).isEmpty());
    }

    @Test
    void everyReleaseProtocolInViaVersionHasADefaultMessage() throws IOException {
        VersionMessages messages = new VersionMessages(directory);
        String unknown = messages.messageForProtocol(UNKNOWN_PROTOCOL).orElseThrow();

        for (ProtocolVersion protocol : ProtocolVersion.getProtocols()) {
            if (protocol.getVersionType() == VersionType.RELEASE && !protocol.isSnapshot()) {
                assertTrue(messages.messageForProtocol(protocol.getVersion())
                        .filter(message -> !message.equals(unknown))
                        .isPresent(), () -> "Missing default message for " + protocol.getName());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "v1_9_0: 10\n",
            "v1_9_0: 'first'\nv1_9_0: 'second'\n",
            "v1_16_1: \"Different message\".\n",
            "v1_9_0: [unclosed\n"
    })
    void failedReloadRetainsThePreviousMessages(String invalidConfig) throws IOException {
        Path config = directory.resolve("config.yml");
        Files.writeString(config, "v1_9_0: 'Known message'\n");
        VersionMessages messages = new VersionMessages(directory);
        Files.writeString(config, invalidConfig);

        assertThrows(IOException.class, messages::reload);

        assertEquals("Known message", messages.messageForProtocol(PROTOCOL_1_9).orElseThrow());
        assertEquals(invalidConfig, Files.readString(config));
    }
}
