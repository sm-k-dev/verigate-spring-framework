package io.verigate.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * One URL per former prototype tab. The pages are still mostly client-side demos (data in /resources/js/pages);
 * replace their in-memory arrays with REST calls the same way keys.js does for API keys.
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String brand() {
        return "brand";
    }

    @GetMapping("/architecture")
    public String architecture() {
        return "architecture";
    }

    @GetMapping("/portal")
    public String portal() {
        return "portal";
    }

    @GetMapping("/member")
    public String member() {
        return "member";
    }

    @GetMapping("/admin")
    public String admin() {
        return "admin";
    }

    @GetMapping("/roadmap")
    public String roadmap() {
        return "roadmap";
    }

    @GetMapping("/status")
    public String status() {
        return "status";
    }
}
