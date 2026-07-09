package com.sjtu.publicmap.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/map")
public class PublicMapController {

    @GetMapping("/locations")
    public List<Map<String, Object>> locations() {
        return List.of();
    }

    @GetMapping("/activities")
    public List<Map<String, Object>> activities() {
        return List.of();
    }
}
