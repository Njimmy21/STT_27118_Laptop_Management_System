package com.example.laptop_management_system.repository;

import com.example.laptop_management_system.domain.Laptop;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface LaptopRepository extends JpaRepository<Laptop, UUID>, JpaSpecificationExecutor<Laptop> {
    boolean existsBySerialNumberIgnoreCase(String serialNumber);
    boolean existsByAssetTagIgnoreCase(String assetTag);
    boolean existsBySerialNumberIgnoreCaseAndIdNot(String serialNumber, UUID id);
    boolean existsByAssetTagIgnoreCaseAndIdNot(String assetTag, UUID id);
}