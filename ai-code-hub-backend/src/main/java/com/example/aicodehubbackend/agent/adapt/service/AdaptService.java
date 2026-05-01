package com.example.aicodehubbackend.agent.adapt.service;

import com.example.aicodehubbackend.agent.adapt.model.dto.AdaptStreamRequest;
import com.example.aicodehubbackend.agent.adapt.model.vo.AdaptTaskVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface AdaptService {

    SseEmitter streamAdapt(AdaptStreamRequest request);

    AdaptTaskVO getTask(String taskId);
}
