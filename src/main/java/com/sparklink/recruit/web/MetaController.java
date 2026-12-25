package com.sparklink.recruit.web;

import com.sparklink.recruit.dto.MetaDtos.MetaView;
import com.sparklink.recruit.service.MetaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meta")
public class MetaController {

    private final MetaService metaService;

    public MetaController(MetaService metaService) {
        this.metaService = metaService;
    }

    @GetMapping
    public MetaView meta() {
        return metaService.getMeta();
    }
}
