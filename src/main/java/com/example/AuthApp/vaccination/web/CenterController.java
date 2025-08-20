package com.example.AuthApp.vaccination.web;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.service.CenterService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/centers")
@RequiredArgsConstructor
public class CenterController {
    private final CenterService svc;

    // Read for all authenticated staff (thanks to SecurityConfig)
    @GetMapping
    public List<CenterResponse> list(@RequestParam(required = false) String q) {
        return svc.list(q);
    }

    @GetMapping("/{id}")
    public CenterResponse get(@PathVariable Long id) { return svc.get(id); }

    // Writes restricted to admins/moderators (method security)
    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @PostMapping
    public CenterResponse create(@Validated @RequestBody CenterRequest rq) { return svc.create(rq); }

    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @PutMapping("/{id}")
    public CenterResponse update(@PathVariable Long id, @Validated @RequestBody CenterRequest rq) {
        return svc.update(id, rq);
    }

    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) { svc.delete(id); }
}
