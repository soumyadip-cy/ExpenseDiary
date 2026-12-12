package org.soumyadip.expensediary.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.soumyadip.expensediary.entity.AccessTime;
import org.soumyadip.expensediary.entity.User;
import org.soumyadip.expensediary.enums.AccessTimeType;
import org.soumyadip.expensediary.repository.AccessTimeRepository;
import org.soumyadip.expensediary.util.JWTutil;
import org.soumyadip.expensediary.util.PageableUtil;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccessTimeServiceTest {
    @Mock AccessTimeRepository repository;
    @Mock UlidGenerator ulidGenerator;
    @Mock JWTutil jwtutil;
    @Spy PageableUtil pageableUtil;
    @InjectMocks AccessTimeService service;

    @Test
    void firstPageUsesZeroBasedPageZero() {
        User user = new User("id", "sam", "password", true, null);
        when(repository.findByUser(any(User.class), any(Pageable.class)))
                .thenReturn(Page.empty());
        service.getAccessTimeList(user, 0);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByUser(eq(user), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber(), "Default page number is not zero");
        assertEquals(10, captor.getValue().getPageSize(), "Default page size is not ten");
    }


    @Test
    void storeLoginAccessTime() {

        User user = new User("id", "sam", "password", true, null);

        when(ulidGenerator.generate()).thenReturn("login");

        service.storeAccessTime(user, AccessTimeType.LOGIN);

        ArgumentCaptor<AccessTime> captor =
                ArgumentCaptor.forClass(AccessTime.class);

        verify(repository).save(captor.capture());

        AccessTime savedRecord = captor.getValue();

        assertEquals(AccessTimeType.LOGIN, savedRecord.getType());
        assertEquals(user, savedRecord.getUser());
        assertEquals("login", savedRecord.getId());
        assertNotNull(savedRecord.getTimestamp());
    }

    @Test
    void storeLogoutAccessTime() {

        User user = new User("id", "sam", "password", true, null);

        when(ulidGenerator.generate()).thenReturn("logout");

        service.storeAccessTime(user, AccessTimeType.LOGOUT);

        ArgumentCaptor<AccessTime> captor =
                ArgumentCaptor.forClass(AccessTime.class);

        verify(repository).save(captor.capture());

        AccessTime savedRecord = captor.getValue();

        assertEquals(AccessTimeType.LOGOUT, savedRecord.getType());
        assertEquals(user, savedRecord.getUser());
        assertEquals("logout", savedRecord.getId());
        assertNotNull(savedRecord.getTimestamp());
    }

    @Test
    void storeAccessTimeGeneratesUniqueId() {

        User user = new User("id", "sam", "password", true, null);

        when(ulidGenerator.generate()).thenReturn("generated-ulid");

        service.storeAccessTime(user, AccessTimeType.LOGIN);

        verify(ulidGenerator, times(1)).generate();

        ArgumentCaptor<AccessTime> captor =
                ArgumentCaptor.forClass(AccessTime.class);

        verify(repository).save(captor.capture());

        assertEquals("generated-ulid", captor.getValue().getId());
    }

    @Test
    void storeAccessTimeAssociatesCorrectUser() {

        User user = new User("id", "sam", "password", true, null);

        when(ulidGenerator.generate()).thenReturn("login");

        service.storeAccessTime(user, AccessTimeType.LOGIN);

        ArgumentCaptor<AccessTime> captor =
                ArgumentCaptor.forClass(AccessTime.class);

        verify(repository).save(captor.capture());

        assertSame(user, captor.getValue().getUser());
    }

}
