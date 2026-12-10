package com.soracel.library_system.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/google-oauth")
public class OAuthController {
    @GetMapping
    ResponseEntity<Void> authenticate() {
        return ResponseEntity.ok().build();
    }
}
