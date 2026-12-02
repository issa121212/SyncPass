package com.duoc.cursos.service;

import com.duoc.cursos.repository.CodigoPublicoRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicCodeAllocatorTest {
    @Test void collisionRetriesWithoutReturningAnUnreservedCode() {
        var repository=mock(CodigoPublicoRepository.class);
        when(repository.reservar(anyString())).thenReturn(0,1);
        String result=new PublicCodeAllocator(repository).allocate("EVT");
        var candidates=ArgumentCaptor.forClass(String.class);
        verify(repository,times(2)).reservar(candidates.capture());
        assertEquals(candidates.getAllValues().get(1),result);
        assertTrue(result.matches("EVT-[A-F0-9]{12}"));
        assertNotEquals(candidates.getAllValues().get(0),result);
    }
    @Test void exhaustionFailsRatherThanPublishingADuplicate() {
        var repository=mock(CodigoPublicoRepository.class);
        assertThrows(IllegalStateException.class,()->new PublicCodeAllocator(repository).allocate("PRY"));
        verify(repository,times(20)).reservar(anyString());
    }
    @Test void unsupportedPrefixNeverReservesACode() {
        var repository=mock(CodigoPublicoRepository.class);
        assertThrows(IllegalArgumentException.class,()->new PublicCodeAllocator(repository).allocate("USR"));
        verifyNoInteractions(repository);
    }
}
