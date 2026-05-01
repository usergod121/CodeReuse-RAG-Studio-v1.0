package com.example.aicodehubbackend.agent.adapt.controller;

import com.example.aicodehubbackend.agent.adapt.model.dto.AdaptStreamRequest;
import com.example.aicodehubbackend.agent.adapt.model.vo.AdaptTaskVO;
import com.example.aicodehubbackend.agent.adapt.service.AdaptService;
import com.example.aicodehubbackend.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/agent/adapt")
public class AdaptController {

    private final AdaptService adaptService;

    public AdaptController(AdaptService adaptService) {
        this.adaptService = adaptService;
    }

    @PostMapping("/stream")
    public SseEmitter streamAdapt(@RequestBody AdaptStreamRequest request) {
        return adaptService.streamAdapt(request);
    }

    @GetMapping("/tasks/{taskId}")
    public Result<AdaptTaskVO> getTask(@PathVariable String taskId) {
        return Result.success(adaptService.getTask(taskId));
    }
}
