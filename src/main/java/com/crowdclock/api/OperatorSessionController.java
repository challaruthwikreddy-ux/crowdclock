package com.crowdclock.api;

import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class OperatorSessionController {
    @GetMapping("/session")
    public Map<String, String> currentSession(@AuthenticationPrincipal UserDetails user) {
        return Map.of("username", user.getUsername(), "role", "OPERATOR");
    }
}
