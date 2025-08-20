package com.example.AuthApp.vaccination.service;

import com.example.AuthApp.vaccination.dto.*;
import com.example.AuthApp.vaccination.model.VaccinationCenter;
import com.example.AuthApp.vaccination.repo.CenterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CenterService {
    private final CenterRepository repo;

    public List<CenterResponse> list(String q) {
        List<VaccinationCenter> list = (q == null || q.isBlank())
                ? repo.findAll()
                : repo.findByNameContainingIgnoreCaseOrCityContainingIgnoreCase(q, q);
        return list.stream().map(this::toRes).toList();
    }

    public CenterResponse get(Long id) {
        return toRes(repo.findById(id).orElseThrow());
    }

    public CenterResponse create(CenterRequest rq) {
        VaccinationCenter c = new VaccinationCenter();
        c.setName(rq.name());
        c.setAddress(rq.address());
        c.setCity(rq.city());
        c.setCountry(rq.country());
        c.setPhone(rq.phone());
        c.setEmail(rq.email());
        return toRes(repo.save(c));
    }

    public CenterResponse update(Long id, CenterRequest rq) {
        VaccinationCenter c = repo.findById(id).orElseThrow();
        c.setName(rq.name());
        c.setAddress(rq.address());
        c.setCity(rq.city());
        c.setCountry(rq.country());
        c.setPhone(rq.phone());
        c.setEmail(rq.email());
        return toRes(repo.save(c));
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    private CenterResponse toRes(VaccinationCenter c) {
        return new CenterResponse(c.getId(), c.getName(), c.getAddress(), c.getCity(), c.getCountry(), c.getPhone(), c.getEmail());
    }
}
