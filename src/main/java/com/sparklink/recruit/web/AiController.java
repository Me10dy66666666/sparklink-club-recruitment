package com.sparklink.recruit.web;

import com.sparklink.recruit.dto.AiDtos.AskRequest;
import com.sparklink.recruit.dto.AiDtos.AskResponse;
import com.sparklink.recruit.service.AiQaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiQaService aiQaService;

    public AiController(AiQaService aiQaService) {
        this.aiQaService = aiQaService;
    }

    @PostMapping("/ask")
    public AskResponse ask(@Valid @RequestBody AskRequest request, HttpServletRequest httpRequest) {
        String sessionKey = httpRequest.getSession(true).getId();
        return aiQaService.ask(request.message(), sessionKey);
    }
}
