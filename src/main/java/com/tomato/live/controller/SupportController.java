
package com.tomato.live.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.tomato.live.dto.SupportRequest;
import com.tomato.live.dto.SupportResponse;
import com.tomato.live.service.SupportService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/support")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping({"/ask", "/chat"})
    public ResponseEntity<SupportResponse> chat(
            @Valid @RequestBody SupportRequest request) {

        return ResponseEntity.ok(
                supportService.answerQuestion(request));
    }
}
