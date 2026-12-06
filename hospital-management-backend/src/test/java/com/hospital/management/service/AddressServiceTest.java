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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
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

    @Test
    void canonicalizesExistingHierarchyCasingAndRejectsDuplicates() {
        Address existing = new Address();
        existing.setId(10L);
        existing.setCountry("India");
        existing.setState("Telangana");
        existing.setDistrict("Rangareddy");
        existing.setMandal("Serilingampally");
        existing.setVillage("Madhapur");
        existing.setLocality("Hitech City");
        existing.setPin("500081");
        existing.setActive(true);

        when(repository.findByPmrnIsNullOrderByIdDesc()).thenReturn(List.of(existing));

        // Duplicate combination (different casing & extra spaces) -> 409 Conflict
        ResponseStatusException dupEx = assertThrows(ResponseStatusException.class, () ->
            service.create(new AddressRequest(
                null, "hitech   city", "madhapur", "serilingampally", "rangareddy",
                "telangana", "india", "500081", null, null
            ))
        );
        assertEquals(HttpStatus.CONFLICT, dupEx.getStatusCode());

        // New village inside existing mandal reuses canonical Country/State/District/Mandal casing
        when(repository.save(any(Address.class))).thenAnswer(inv -> {
            Address a = inv.getArgument(0);
            a.setId(11L);
            return a;
        });
        AddressResponse created = service.create(new AddressRequest(
            null, null, "Gopanpally", "  serilingampally ", "rangareddy",
            "telangana", "india", "500046", null, null
        ));
        assertEquals("India", created.country());
        assertEquals("Telangana", created.state());
        assertEquals("Rangareddy", created.district());
        assertEquals("Serilingampally", created.mandal());
        assertEquals("Gopanpally", created.village());
    }
}
