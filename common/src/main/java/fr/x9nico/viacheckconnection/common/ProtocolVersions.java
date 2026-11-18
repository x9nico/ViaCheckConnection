package fr.x9nico.viacheckconnection.common;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Collectors;

/** Configuration keys indexed by the release protocols in ViaVersion's registry. */
public final class ProtocolVersions {
    private static final List<String> UNKNOWN = List.of("unknown_version");
    private static final Map<Integer, List<String>> KEYS = loadKeys();

    private ProtocolVersions() {
    }

    public static List<String> configKeys(int protocolId) {
        return KEYS.getOrDefault(protocolId, UNKNOWN);
    }

    private static Map<Integer, List<String>> loadKeys() {
        var table = new Properties();
        try (var input = ProtocolVersions.class.getResourceAsStream("protocol-versions.properties")) {
            if (input == null) {
                throw new IllegalStateException("The bundled protocol table is missing");
            }
            table.load(input);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read the bundled protocol table", exception);
        }

        return table.stringPropertyNames().stream().collect(Collectors.toUnmodifiableMap(
            Integer::parseInt,
            protocol -> List.of(table.getProperty(protocol).split(","))
        ));
    }
}
