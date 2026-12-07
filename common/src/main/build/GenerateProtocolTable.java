import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.api.protocol.version.VersionType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;

public final class GenerateProtocolTable {
    private static final int EXPECTED_26_4_PROTOCOL = 778;

    public static void main(String[] args) throws IOException {
        Path output = Path.of(args[0]);
        Files.createDirectories(output.getParent());

        try (var writer = Files.newBufferedWriter(output)) {
            for (ProtocolVersion protocol : ProtocolVersion.getProtocols()) {
                if (protocol.getVersionType() != VersionType.RELEASE || protocol.isSnapshot()) {
                    continue;
                }

                var keys = new LinkedHashSet<String>();
                if (protocol.equals(ProtocolVersion.v1_7_2)) {
                    keys.add("v1_7_1");
                } else if (protocol.equals(ProtocolVersion.v1_9)) {
                    keys.add("v1_9_0");
                }
                for (String version : protocol.getIncludedVersions()) {
                    keys.add("v" + version.replace('.', '_'));
                }

                writer.write(protocol.getVersion() + "=" + String.join(",", keys) + "\n");
            }

            // Velocity targets this release ID while the ViaVersion registry stops at 26.3.
            if (ProtocolVersion.getClosest("26.4") == null
                    && !ProtocolVersion.isRegistered(EXPECTED_26_4_PROTOCOL)) {
                writer.write(EXPECTED_26_4_PROTOCOL + "=v26_4\n");
            }
        }
    }
}
