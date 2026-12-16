package com.example.laptop_management_system.controller;

import com.example.laptop_management_system.domain.Laptop;
import com.example.laptop_management_system.domain.LaptopStatus;
import com.example.laptop_management_system.service.LaptopService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/laptops")
public class LaptopController {

    private final LaptopService laptopService;

    public LaptopController(LaptopService laptopService) {
        this.laptopService = laptopService;
    }

    @PostMapping("/save")
    public ResponseEntity<Laptop> save(@Valid @RequestBody Laptop laptop) {
        return new ResponseEntity<>(laptopService.save(laptop), HttpStatus.CREATED);
    }

    @GetMapping("/all")
    public List<Laptop> findAll(@RequestParam(required = false) String q,
                                @RequestParam(required = false) LaptopStatus status,
                                @RequestParam(required = false) String brand,
                                @RequestParam(required = false) String location) {
        return laptopService.search(q, status, brand, location);
    }

    @GetMapping("/{id}")
    public Laptop findById(@PathVariable UUID id) {
        return laptopService.findById(id);
    }

    @PutMapping("/update/{id}")
    public Laptop update(@PathVariable UUID id, @Valid @RequestBody Laptop laptop) {
        return laptopService.update(id, laptop);
    }

    @PatchMapping("/{id}/status")
    public Laptop changeStatus(@PathVariable UUID id, @RequestParam LaptopStatus status) {
        return laptopService.changeStatus(id, status);
    }

    @PostMapping("/{id}/retire")
    public Laptop retire(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean confirm) {
        return laptopService.retire(id, confirm);
    }


    @DeleteMapping("/delete/{id}")
    public Laptop delete(@PathVariable UUID id, @RequestParam(defaultValue = "false") boolean confirm) {
        return laptopService.retire(id, confirm);
    }
}