package io.verigate.module;

import io.verigate.common.security.ApiKeyPrincipal;
import io.verigate.common.ssrf.SsrfGuard;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import javax.naming.directory.Attribute;
import javax.naming.directory.InitialDirContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Module 1 — Domain Security: DNS (A/SPF/DMARC/CAA) + TLS handshake grade. */
@RestController
public class DomainInspectController {

    public record InspectRequest(@NotBlank String domain) {
    }

    private final SsrfGuard ssrfGuard;

    public DomainInspectController(SsrfGuard ssrfGuard) {
        this.ssrfGuard = ssrfGuard;
    }

    @PostMapping("/v1/domain/inspect")
    @PreAuthorize("hasAuthority('SCOPE_domain:inspect')")
    public Map<String, Object> inspect(@Valid @RequestBody InspectRequest req,
                                       @AuthenticationPrincipal ApiKeyPrincipal key) {
        String domain = req.domain().trim().toLowerCase();
        List<InetAddress> addresses = ssrfGuard.resolveDomain(domain); // 422 for internal targets

        Map<String, Object> tls = tlsInfo(addresses.getFirst(), domain);
        List<String> txt = dnsRecords(domain, "TXT");
        List<String> dmarc = dnsRecords("_dmarc." + domain, "TXT");
        List<String> caa = dnsRecords(domain, "CAA");

        boolean spf = txt.stream().anyMatch(r -> r.contains("v=spf1"));
        String dmarcPolicy = dmarc.stream().filter(r -> r.contains("v=DMARC1"))
                .map(r -> r.replaceAll(".*\\bp=([a-z]+).*", "p=$1")).findFirst().orElse(null);

        int risk = 0;
        if (!Boolean.TRUE.equals(tls.get("valid"))) risk += 40;
        if (!spf) risk += 15;
        if (dmarcPolicy == null || dmarcPolicy.equals("p=none")) risk += 15;
        if (caa.isEmpty()) risk += 5;
        Object days = tls.get("daysRemaining");
        if (days instanceof Long d && d < 21) risk += 20;

        Map<String, Object> dns = new LinkedHashMap<>();
        dns.put("addresses", addresses.stream().map(InetAddress::getHostAddress).toList());
        dns.put("spf", spf);
        dns.put("dmarc", dmarcPolicy);
        dns.put("caa", !caa.isEmpty());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("domain", domain);
        body.put("tenantId", key.tenantId());
        body.put("status", risk == 0 ? "VERIFIED" : risk < 40 ? "VERIFIED_WITH_WARNINGS" : "AT_RISK");
        body.put("tls", tls);
        body.put("dns", dns);
        body.put("riskScore", Math.min(100, risk));
        return body;
    }

    /** Connects to the ALREADY VALIDATED address (no second DNS lookup → no rebinding window), SNI = domain. */
    private Map<String, Object> tlsInfo(InetAddress address, String domain) {
        Map<String, Object> tls = new LinkedHashMap<>();
        try (Socket raw = new Socket()) {
            raw.connect(new InetSocketAddress(address, 443), 3000);
            raw.setSoTimeout(3000);
            SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            try (SSLSocket ssl = (SSLSocket) factory.createSocket(raw, domain, 443, false)) {
                SSLParameters params = ssl.getSSLParameters();
                params.setEndpointIdentificationAlgorithm("HTTPS");
                ssl.setSSLParameters(params);
                ssl.startHandshake();
                X509Certificate cert = (X509Certificate) ssl.getSession().getPeerCertificates()[0];
                tls.put("valid", true);
                tls.put("version", ssl.getSession().getProtocol());
                tls.put("issuer", cert.getIssuerX500Principal().getName());
                tls.put("notAfter", cert.getNotAfter().toInstant().toString());
                tls.put("daysRemaining", Duration.between(Instant.now(), cert.getNotAfter().toInstant()).toDays());
            }
        } catch (Exception e) {
            tls.put("valid", false);
            tls.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return tls;
    }

    private List<String> dnsRecords(String name, String type) {
        List<String> out = new ArrayList<>();
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("com.sun.jndi.dns.timeout.initial", "2000");
            env.put("com.sun.jndi.dns.timeout.retries", "1");
            Attribute attr = new InitialDirContext(env).getAttributes(name, new String[]{type}).get(type);
            if (attr != null) {
                for (int i = 0; i < attr.size(); i++) {
                    out.add(String.valueOf(attr.get(i)).replace("\"", ""));
                }
            }
        } catch (Exception ignored) {
            // NXDOMAIN / timeout → treated as "record absent"
        }
        return out;
    }
}
