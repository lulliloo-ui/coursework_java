package org.example.web;

import org.example.dto.StartRequest;
import org.example.dto.StatusResponse;
import org.example.service.PollingService;
import org.springframework.web.bind.annotation.*;

/** Тонкий контроллер: принимает запрос и передаёт его сервису. */
@RestController
@RequestMapping("/polling")
public class PollingController {

    private final PollingService service;

    public PollingController(PollingService service) {
        this.service = service;
    }

    @PostMapping("/start")
    public StatusResponse start(@RequestBody(required = false) StartRequest request) {
        return service.start(request);
    }

    @PostMapping("/stop")
    public StatusResponse stop() {
        return service.stop();
    }

    @GetMapping("/status")
    public StatusResponse status() {
        return service.status();
    }
}
