package com.example.laptop_management_system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.laptop_management_system.domain.StoreRoom;
import com.example.laptop_management_system.repository.CustodianRepository;
import com.example.laptop_management_system.repository.StoreRoomRepository;

@ExtendWith(MockitoExtension.class)
class StoreRoomServiceTest {

    @Mock
    StoreRoomRepository storeRoomRepository;

    @Mock
    CustodianRepository custodianRepository;

    @InjectMocks
    StoreRoomService service;

    private StoreRoom room(int number) {
        StoreRoom r = new StoreRoom();
        r.setId(UUID.randomUUID());
        r.setRoomNumber(number);
        r.setName("Room " + number);
        return r;
    }

    @Test
    @DisplayName("UT-45 save room: an existing room number is refused")
    void saveDuplicate() {
        when(storeRoomRepository.findByRoomNumber(1)).thenReturn(Optional.of(room(1)));

        assertEquals("A store room with that room number already exists", service.save(room(1)));
        verify(storeRoomRepository, never()).save(any(StoreRoom.class));
    }

    @Test
    @DisplayName("UT-46 save room: a new room number is stored")
    void saveNew() {
        when(storeRoomRepository.findByRoomNumber(5)).thenReturn(Optional.empty());

        assertEquals("Store room saved successfully", service.save(room(5)));
        verify(storeRoomRepository).save(any(StoreRoom.class));
    }

    @Test
    @DisplayName("UT-47 update room: the number of another room is refused")
    void updateToOtherRoomNumber() {
        StoreRoom existing = room(2);
        StoreRoom other = room(1);
        when(storeRoomRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(storeRoomRepository.findByRoomNumber(1)).thenReturn(Optional.of(other));

        assertEquals("A store room with that room number already exists",
                service.update(existing.getId(), room(1)));
    }

    @Test
    @DisplayName("UT-48 delete room: a room used by a custodian cannot be deleted")
    void deleteRoomInUse() {
        UUID id = UUID.randomUUID();
        when(storeRoomRepository.existsById(id)).thenReturn(true);
        when(custodianRepository.existsByStoreRoomId(id)).thenReturn(true);

        assertTrue(service.delete(id).startsWith("Cannot delete"));
        verify(storeRoomRepository, never()).deleteById(any());
    }
}