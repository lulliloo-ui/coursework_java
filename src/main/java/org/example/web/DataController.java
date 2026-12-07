package org.example.web;

import org.example.model.MediaRecord;
import org.example.service.PollingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DataController {

    private final PollingService service;

    public DataController(PollingService service) {
        this.service = service;
    }

    @GetMapping("/data")
    public List<MediaRecord> data(@RequestParam(name = "source", required = false) String source,
                                  @RequestParam(name = "format", required = false) String format) {
        return service.getData(source, format);
    }
}
