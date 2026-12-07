package io.verigate.common.ssrf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SsrfGuardTest {

    private final SsrfGuard guard = new SsrfGuard();

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "10.1.2.3", "172.16.0.1", "192.168.0.10", "169.254.169.254",
            "100.64.0.1", "0.0.0.0", "::1", "fd00::1", "::ffff:127.0.0.1", "255.255.255.255"})
    void blocksInternalAddresses(String ip) throws Exception {
        assertTrue(SsrfGuard.isForbidden(InetAddress.getByName(ip)), ip);
    }

    @ParameterizedTest
    @ValueSource(strings = {"8.8.8.8", "1.1.1.1", "203.0.113.10", "2606:4700:4700::1111"})
    void allowsPublicAddresses(String ip) throws Exception {
        assertFalse(SsrfGuard.isForbidden(InetAddress.getByName(ip)), ip);
    }

    @Test
    void rejectsInternalHostNamesAndSchemes() {
        assertThrows(SsrfBlockedException.class, () -> guard.resolveDomain("localhost"));
        assertThrows(SsrfBlockedException.class, () -> guard.resolveDomain("metadata.google.internal"));
        assertThrows(SsrfBlockedException.class, () -> guard.resolveDomain("http://example.com"));
        assertThrows(SsrfBlockedException.class, () -> guard.resolveUrl(URI.create("file:///etc/passwd")));
        assertThrows(SsrfBlockedException.class, () -> guard.resolveUrl(URI.create("http://user@example.com/")));
        assertThrows(SsrfBlockedException.class, () -> guard.resolveUrl(URI.create("http://169.254.169.254/latest/meta-data")));
    }
}
