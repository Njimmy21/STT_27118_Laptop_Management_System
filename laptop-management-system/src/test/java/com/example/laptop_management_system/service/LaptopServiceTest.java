package com.example.laptop_management_system.service;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.example.laptop_management_system.domain.Laptop;
import com.example.laptop_management_system.domain.LaptopStatus;
import com.example.laptop_management_system.repository.LaptopRepository;

@ExtendWith(MockitoExtension.class)
class LaptopServiceTest {

    @Mock
    LaptopRepository repository;

    @InjectMocks
    LaptopService service;

    private Laptop laptop(LaptopStatus status) {
        Laptop l = new Laptop();
        l.setId(UUID.randomUUID());
        l.setAssetTag("LAP-001");
        l.setSerialNumber("SN-001");
        l.setBrand("Dell");
        l.setModel("Latitude");
        l.setLocation("Store");
        l.setStatus(status);
        return l;
    }

    @Test
    @DisplayName("UT-05 save: unique serial and tag are stored as AVAILABLE, id cleared")
    void saveOk() {
        when(repository.existsBySerialNumberIgnoreCase("SN-001")).thenReturn(false);
        when(repository.existsByAssetTagIgnoreCase("LAP-001")).thenReturn(false);
        when(repository.save(any(Laptop.class))).thenAnswer(i -> i.getArgument(0));

        Laptop saved = service.save(laptop(LaptopStatus.RETIRED));

        assertEquals(LaptopStatus.AVAILABLE, saved.getStatus());
        assertNull(saved.getId());
    }

    @Test
    @DisplayName("UT-06 save: duplicate serial number gives 409 and nothing is saved")
    void saveDuplicateSerial() {
        when(repository.existsBySerialNumberIgnoreCase("SN-001")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.save(laptop(LaptopStatus.AVAILABLE)));

        assertEquals(409, ex.getStatusCode().value());
        verify(repository, never()).save(any(Laptop.class));
    }

    @Test
    @DisplayName("UT-07 save: duplicate asset tag gives 409 and nothing is saved")
    void saveDuplicateTag() {
        when(repository.existsBySerialNumberIgnoreCase("SN-001")).thenReturn(false);
        when(repository.existsByAssetTagIgnoreCase("LAP-001")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.save(laptop(LaptopStatus.AVAILABLE)));

        assertEquals(409, ex.getStatusCode().value());
        verify(repository, never()).save(any(Laptop.class));
    }

    @Test
    @DisplayName("UT-08 findById: unknown id gives 404")
    void findByIdMissing() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.findById(id));

        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    @DisplayName("UT-09 update: serial number of another laptop gives 409")
    void updateDuplicateSerial() {
        Laptop existing = laptop(LaptopStatus.AVAILABLE);
        UUID id = existing.getId();
        when(repository.findById(id)).thenReturn(Optional.of(existing));
        when(repository.existsBySerialNumberIgnoreCaseAndIdNot("SN-002", id)).thenReturn(true);
        Laptop data = laptop(LaptopStatus.AVAILABLE);
        data.setSerialNumber("SN-002");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.update(id, data));

        assertEquals(409, ex.getStatusCode().value());
    }

    @Test
    @DisplayName("UT-10 changeStatus: AVAILABLE to UNDER_REPAIR is accepted")
    void changeStatusValid() {
        Laptop existing = laptop(LaptopStatus.AVAILABLE);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(repository.save(any(Laptop.class))).thenAnswer(i -> i.getArgument(0));

        Laptop result = service.changeStatus(existing.getId(), LaptopStatus.UNDER_REPAIR);

        assertEquals(LaptopStatus.UNDER_REPAIR, result.getStatus());
    }

    @Test
    @DisplayName("UT-11 changeStatus: UNDER_REPAIR to ASSIGNED gives 409")
    void changeStatusInvalid() {
        Laptop existing = laptop(LaptopStatus.UNDER_REPAIR);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.changeStatus(existing.getId(), LaptopStatus.ASSIGNED));

        assertEquals(409, ex.getStatusCode().value());
        verify(repository, never()).save(any(Laptop.class));
    }

    @Test
    @DisplayName("UT-12 changeStatus: RETIRED must use the retire action (400)")
    void changeStatusToRetired() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.changeStatus(UUID.randomUUID(), LaptopStatus.RETIRED));

        assertEquals(400, ex.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("UT-13 retire: without confirmation gives 400")
    void retireWithoutConfirm() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.retire(UUID.randomUUID(), false));

        assertEquals(400, ex.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("UT-14 retire: available laptop becomes RETIRED and is not deleted")
    void retireOk() {
        Laptop existing = laptop(LaptopStatus.AVAILABLE);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(repository.save(any(Laptop.class))).thenAnswer(i -> i.getArgument(0));

        Laptop result = service.retire(existing.getId(), true);

        assertEquals(LaptopStatus.RETIRED, result.getStatus());
        verify(repository, never()).delete(any(Laptop.class));
    }

    @Test
    @DisplayName("UT-15 retire: an ASSIGNED laptop gives 409")
    void retireAssigned() {
        Laptop existing = laptop(LaptopStatus.ASSIGNED);
        when(repository.findById(existing.getId())).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.retire(existing.getId(), true));

        assertEquals(409, ex.getStatusCode().value());
        assertEquals(LaptopStatus.ASSIGNED, existing.getStatus());
    }
}