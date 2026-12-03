package com.hospital.management.service;

import com.hospital.management.dto.AddressRequest;
import com.hospital.management.dto.AddressResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.repository.AddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository repository;

    private AddressService service;

    @BeforeEach
    void setUp() {
        service = new AddressService(repository);
    }

    @Test
    void createsAndUpdatesAddress() {
        when(repository.save(any(Address.class))).thenAnswer(inv -> {
            Address a = inv.getArgument(0);
            if (a.getId() == null) a.setId(1L);
            return a;
        });

        AddressResponse created = service.create(new AddressRequest(
            null, "Madhapur", "Madhapur", "Serilingampally", "Rangareddy",
            "Telangana", "India", "500081", "9876543210", null
        ));

        assertEquals(1L, created.id());
        assertEquals("Madhapur", created.locality());
        assertEquals("500081", created.pin());
        assertTrue(created.active());

        Address stored = new Address();
        stored.setId(1L);
        stored.setLocality("Madhapur");
        stored.setActive(true);
        when(repository.findById(1L)).thenReturn(Optional.of(stored));

        AddressResponse toggled = service.toggleStatus(1L);
        assertFalse(toggled.active());
    }

    @Test
    void rejectsCompletelyBlankAddress() {
        assertThrows(
            ResponseStatusException.class,
            () -> service.create(new AddressRequest(null, "", "", "", "", "Telangana", "India", "", null, null))
        );
        verify(repository, never()).save(any());
    }
}
