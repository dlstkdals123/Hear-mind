package com.hearmind.controller;

import com.hearmind.service.SseListener;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequestMapping("/internal/progress")
public class InternalProgressController {

    @Autowired
    private SseListener sseListener;

    @PostMapping("/{userId}")
    public void updateProgress(@PathVariable String userId, @RequestParam("value") String progressValue) {
        sseListener.handleProgressEvent(userId, progressValue);
    }
}
