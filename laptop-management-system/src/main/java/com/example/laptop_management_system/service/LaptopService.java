package com.example.laptop_management_system.service;

import com.example.laptop_management_system.domain.Laptop;
import com.example.laptop_management_system.domain.LaptopStatus;
import com.example.laptop_management_system.repository.LaptopRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class LaptopService {

    private final LaptopRepository laptopRepository;

    public LaptopService(LaptopRepository laptopRepository) {
        this.laptopRepository = laptopRepository;
    }

    @Transactional
    public Laptop save(Laptop laptop) {
        String serial = laptop.getSerialNumber().trim();
        String tag = laptop.getAssetTag().trim();
        if (laptopRepository.existsBySerialNumberIgnoreCase(serial)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A laptop with serial number '" + serial + "' already exists");
        }
        if (laptopRepository.existsByAssetTagIgnoreCase(tag)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A laptop with asset tag '" + tag + "' already exists");
        }
        laptop.setId(null);
        laptop.setSerialNumber(serial);
        laptop.setAssetTag(tag);
        laptop.setStatus(LaptopStatus.AVAILABLE);
        return laptopRepository.save(laptop);
    }

    public List<Laptop> search(String q, LaptopStatus status, String brand, String location) {
        Specification<Laptop> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("serialNumber")), like),
                        cb.like(cb.lower(root.get("assetTag")), like),
                        cb.like(cb.lower(root.get("brand")), like),
                        cb.like(cb.lower(root.get("model")), like)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (brand != null && !brand.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase()));
            }
            if (location != null && !location.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("location")),
                        "%" + location.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return laptopRepository.findAll(spec, Sort.by("assetTag"));
    }

    public Laptop findById(UUID id) {
        return laptopRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "The laptop with that id does not exist"));
    }

    @Transactional
    public Laptop update(UUID id, Laptop data) {
        Laptop laptop = findById(id);
        String serial = data.getSerialNumber().trim();
        String tag = data.getAssetTag().trim();
        if (laptopRepository.existsBySerialNumberIgnoreCaseAndIdNot(serial, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A laptop with serial number '" + serial + "' already exists");
        }
        if (laptopRepository.existsByAssetTagIgnoreCaseAndIdNot(tag, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A laptop with asset tag '" + tag + "' already exists");
        }
        laptop.setAssetTag(tag);
        laptop.setSerialNumber(serial);
        laptop.setBrand(data.getBrand());
        laptop.setModel(data.getModel());
        laptop.setProcessor(data.getProcessor());
        laptop.setRamGb(data.getRamGb());
        laptop.setStorageGb(data.getStorageGb());
        laptop.setOperatingSystem(data.getOperatingSystem());
        laptop.setPurchaseDate(data.getPurchaseDate());
        laptop.setSupplier(data.getSupplier());
        laptop.setPrice(data.getPrice());
        laptop.setWarrantyEndDate(data.getWarrantyEndDate());
        laptop.setLocation(data.getLocation());
        return laptopRepository.save(laptop);
    }

    @Transactional
    public Laptop changeStatus(UUID id, LaptopStatus next) {
        if (next == LaptopStatus.RETIRED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use the retire action with confirm=true to retire a laptop");
        }
        return move(findById(id), next);
    }

    @Transactional
    public Laptop retire(UUID id, boolean confirm) {
        if (!confirm) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Confirmation required: add confirm=true to retire a laptop");
        }
        return move(findById(id), LaptopStatus.RETIRED);
    }

    private Laptop move(Laptop laptop, LaptopStatus next) {
        LaptopStatus current = laptop.getStatus();
        if (!current.canTransitionTo(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change status from " + current + " to " + next);
        }
        laptop.setStatus(next);
        return laptopRepository.save(laptop);
    }
}