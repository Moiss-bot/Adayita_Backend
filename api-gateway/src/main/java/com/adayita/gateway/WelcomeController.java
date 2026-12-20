
package com.adayita.gateway;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class WelcomeController {

    @GetMapping("/")
    public Map<String, Object> welcome() {
        return Map.of(
                "message", "Polleria Adayita API Gateway",
                "service", "api-gateway",
                "version", "1.0.0",
                "status", "UP"
        );
    }
}
