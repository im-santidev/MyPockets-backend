package io.github.imsantidev.mypockets.core.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.github.imsantidev.mypockets.core.properties.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@RestController
@RequestMapping("/app")
@Slf4j
@RequiredArgsConstructor
public class AppController {
    
    private final AppProperties appProperties;


    @GetMapping("/version")
    public ResponseEntity<String> version() {
        log.info("Requesting app version {}", appProperties.version());
        return ResponseEntity.ok(appProperties.version());
    }
}

