package org.example.web;

import org.example.dto.StatusResponse;
import org.example.model.MediaRecord;
import org.example.polling.PollTask;
import org.example.service.AlreadyRunningException;
import org.example.service.PollingService;
import org.example.storage.StorageException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Контроллеры проверяются через MockMvc, сервис подменён моком. */
@WebMvcTest({PollingController.class, DataController.class})
class ControllersTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    PollingService service;

    private final StatusResponse running = new StatusResponse(true, 3, 10, "json",
            "data/results.json", List.of(new PollTask("deezer", "rock")));

    @Test
    void startReturnsStatus() throws Exception {
        when(service.start(any())).thenReturn(running);

        mvc.perform(post("/polling/start").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"format\":\"csv\",\"mode\":\"append\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true))
                .andExpect(jsonPath("$.tasks[0].source").value("deezer"));
    }

    @Test
    void startWithoutBodyIsAllowed() throws Exception {
        when(service.start(any())).thenReturn(running);
        mvc.perform(post("/polling/start")).andExpect(status().isOk());
    }

    @Test
    void startWhenAlreadyRunningGives409() throws Exception {
        when(service.start(any())).thenThrow(new AlreadyRunningException("Опрос уже запущен"));

        mvc.perform(post("/polling/start"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Опрос уже запущен"));
    }

    @Test
    void startWithInvalidParametersGives400() throws Exception {
        when(service.start(any())).thenThrow(new IllegalArgumentException("bad"));

        mvc.perform(post("/polling/start").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad"));
    }

    @Test
    void startWithMalformedJsonGives400() throws Exception {
        mvc.perform(post("/polling/start").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void stopAndStatus() throws Exception {
        when(service.stop()).thenReturn(running);
        when(service.status()).thenReturn(running);

        mvc.perform(post("/polling/stop")).andExpect(status().isOk());
        mvc.perform(get("/polling/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.threads").value(3))
                .andExpect(jsonPath("$.intervalSeconds").value(10));
    }

    @Test
    void dataReturnsRecords() throws Exception {
        MediaRecord record = new MediaRecord("Deezer", "music", "rock", Instant.parse("2026-01-01T10:00:00Z"),
                Map.of("title", "t"));
        when(service.getData("deezer", null)).thenReturn(List.of(record));

        mvc.perform(get("/data").param("source", "deezer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].source").value("Deezer"))
                .andExpect(jsonPath("$[0].fields.title").value("t"));
    }

    @Test
    void dataWithUnknownSourceGives400() throws Exception {
        when(service.getData("nope", null)).thenThrow(new IllegalArgumentException("Неизвестный источник"));
        mvc.perform(get("/data").param("source", "nope")).andExpect(status().isBadRequest());
    }

    @Test
    void dataStorageErrorGives500() throws Exception {
        when(service.getData(null, null)).thenThrow(new StorageException("broken file"));
        mvc.perform(get("/data")).andExpect(status().isInternalServerError());
    }
}
