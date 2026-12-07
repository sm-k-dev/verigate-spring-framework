package io.verigate.common.ssrf;

/** Target resolves to a forbidden network (loopback, private, link-local/metadata ...). Mapped to 422. */
public class SsrfBlockedException extends RuntimeException {

    public SsrfBlockedException(String message) {
        super(message);
    }
}
