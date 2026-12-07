package io.verigate.common.ssrf;

import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Shared SSRF defence for every module that touches a customer-supplied host or URL.
 *
 * <p>Resolve first, then validate EVERY resolved address — checking the hostname string alone is bypassable
 * ({@code 127.0.0.1.nip.io}, decimal IPs, DNS rebinding). Callers should connect to the returned, already
 * validated {@link InetAddress} rather than resolving the name again.
 */
@Component
public class SsrfGuard {

    private static final Pattern HOSTNAME = Pattern.compile(
            "^(?=.{1,253}$)([a-zA-Z0-9]([a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}$");

    /** Validates a bare domain name (no scheme/port) and returns its validated addresses. */
    public List<InetAddress> resolveDomain(String domain) {
        String host = domain == null ? "" : domain.trim().toLowerCase(Locale.ROOT);
        if (!HOSTNAME.matcher(host).matches()) {
            throw new SsrfBlockedException("유효한 공개 도메인 이름이 아닙니다: " + domain);
        }
        return resolveAndCheck(host);
    }

    /** Validates an http(s) URL and returns its validated addresses. */
    public List<InetAddress> resolveUrl(URI uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new SsrfBlockedException("http/https URL만 허용됩니다.");
        }
        if (uri.getUserInfo() != null) {
            throw new SsrfBlockedException("URL에 사용자 정보(user@host)를 포함할 수 없습니다.");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new SsrfBlockedException("URL에 호스트가 없습니다.");
        }
        return resolveAndCheck(uri.getHost().toLowerCase(Locale.ROOT));
    }

    private List<InetAddress> resolveAndCheck(String host) {
        if (host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".internal")
                || host.endsWith(".local")) {
            throw new SsrfBlockedException("내부 호스트 이름은 검사할 수 없습니다: " + host);
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(host);
        } catch (UnknownHostException e) {
            throw new SsrfBlockedException("DNS 해석에 실패했습니다: " + host);
        }
        for (InetAddress address : addresses) {
            if (isForbidden(address)) {
                throw new SsrfBlockedException(
                        "내부망/메타데이터 대역으로 해석되는 대상은 차단됩니다: " + host + " → " + address.getHostAddress());
            }
        }
        return List.of(addresses);
    }

    static boolean isForbidden(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return true; // 0.0.0.0, 127/8, 169.254/16 (cloud metadata), 10/8, 172.16/12, 192.168/16, 224/4
        }
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) {
            int first = b[0] & 0xff;
            int second = b[1] & 0xff;
            return first == 0                                    // 0.0.0.0/8
                    || (first == 100 && second >= 64 && second <= 127) // 100.64/10 carrier-grade NAT
                    || (first == 192 && second == 0 && (b[2] & 0xff) == 0) // 192.0.0.0/24
                    || (first == 198 && (second == 18 || second == 19))    // 198.18/15 benchmarking
                    || first >= 240;                             // 240/4 reserved + broadcast
        }
        if (address instanceof Inet6Address) {
            int first = b[0] & 0xff;
            if ((first & 0xfe) == 0xfc) {
                return true; // fc00::/7 unique local
            }
            boolean v4Mapped = true; // ::ffff:a.b.c.d
            for (int i = 0; i < 10; i++) {
                v4Mapped &= b[i] == 0;
            }
            v4Mapped &= (b[10] & 0xff) == 0xff && (b[11] & 0xff) == 0xff;
            if (v4Mapped) {
                try {
                    return isForbidden(InetAddress.getByAddress(new byte[]{b[12], b[13], b[14], b[15]}));
                } catch (UnknownHostException e) {
                    return true;
                }
            }
        }
        return false;
    }
}
