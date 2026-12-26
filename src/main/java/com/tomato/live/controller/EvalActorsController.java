package com.tomato.live.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.tomato.live.dto.EvalActorsRequest;
import com.tomato.live.dto.EvalActorsResponse;
import com.tomato.live.service.EvalActorsService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/eval")
public class EvalActorsController {

    private final EvalActorsService evalActorsService;

    public EvalActorsController(EvalActorsService evalActorsService) {
        this.evalActorsService = evalActorsService;
    }

    @PostMapping("/actors")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public EvalActorsResponse createActors(
            @Valid @RequestBody EvalActorsRequest request) {

        return evalActorsService.createActors(request);
    }
}