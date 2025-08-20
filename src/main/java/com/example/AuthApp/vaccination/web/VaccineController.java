package com.example.AuthApp.vaccination.web;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.service.VaccineService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize; // ✅ add this import
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vaccines")
@RequiredArgsConstructor
public class VaccineController {
    private final VaccineService svc;

    // Read: any authenticated staff (handled by SecurityConfig)
    @GetMapping
    public List<VaccineResponse> list() { return svc.list(); }

    @GetMapping("/{id}")
    public VaccineResponse get(@PathVariable Long id) { return svc.get(id); }

    // Write: ROOT + ADMIN only
    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @PostMapping
    public VaccineResponse create(@Validated @RequestBody VaccineRequest rq) { return svc.create(rq); }

    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @PutMapping("/{id}")
    public VaccineResponse update(@PathVariable Long id, @Validated @RequestBody VaccineRequest rq) {
        return svc.update(id, rq);
    }

    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) { svc.delete(id); }
}
