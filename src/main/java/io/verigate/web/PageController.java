package io.verigate.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.Clock;
import java.time.LocalDate;

/**
 * One URL per former prototype tab. The pages are still mostly client-side demos (data in /resources/js/pages);
 * replace their in-memory arrays with REST calls the same way keys.js does for API keys.
 */
@Controller
public class PageController {

    private final Clock clock;

    public PageController(Clock clock) {
        this.clock = clock;
    }

    //API 키 만료 상태를 서버의 인증 기준과 동일한 날짜로 판단하도록 전달한다.
    @ModelAttribute("serverToday")
    public String serverToday() {
        return LocalDate.now(clock).toString();
    }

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
