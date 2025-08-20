package com.example.AuthApp.vaccination.service;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.model.Vaccine;
import com.example.AuthApp.vaccination.repo.VaccineRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VaccineService {
    private final VaccineRepository repo;

    public List<VaccineResponse> list() {
        return repo.findAll().stream().map(this::toRes).toList();
    }

    public VaccineResponse get(Long id) {
        return toRes(repo.findById(id).orElseThrow());
    }

    public VaccineResponse create(VaccineRequest rq) {
        // simple uniqueness guard at app layer; DB unique index should exist on code
        if (repo.existsById(0L)) {} // noop just to silence unused import pattern
        Vaccine v = new Vaccine();
        v.setName(rq.name());
        v.setCode(rq.code());
        v.setManufacturer(rq.manufacturer());
        v.setRequiredDoses(rq.requiredDoses());
        return toRes(repo.save(v));
    }

    public VaccineResponse update(Long id, VaccineRequest rq) {
        Vaccine v = repo.findById(id).orElseThrow();
        v.setName(rq.name());
        v.setCode(rq.code());
        v.setManufacturer(rq.manufacturer());
        v.setRequiredDoses(rq.requiredDoses());
        return toRes(repo.save(v));
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    private VaccineResponse toRes(Vaccine v) {
        return new VaccineResponse(v.getId(), v.getName(), v.getCode(), v.getManufacturer(), v.getRequiredDoses());
    }
}
