package com.duoc.cursos.service;

import com.duoc.cursos.model.Usuario;
import com.duoc.cursos.repository.UsuarioRepository;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PerfilUsuarioWriterTest {
    final UsuarioRepository repository=mock(UsuarioRepository.class);
    final PerfilUsuarioWriter writer=new PerfilUsuarioWriter(repository);
    @Test void missingIdentityCannotReadOrWriteProfiles() {
        for(String[] identity:new String[][]{{null,"sub"},{" ","sub"},{"issuer",null},{"issuer"," "}})
            assertEquals(BusinessError.UNAUTHORIZED,assertThrows(BusinessException.class,
                ()->writer.sincronizar(identity[0],identity[1],"Ana","a@example.com",Set.of())).code());
        verifyNoInteractions(repository);
    }
    @Test void legacySubjectBindsOnceAndRemovedPrivilegesAreNotPreserved() {
        var user=new Usuario();user.setId(1L);user.setNombre("Ana");user.setEmail("a@example.com");user.setRoles(Set.of("ADMIN"));
        when(repository.findByCognitoSub("sub")).thenReturn(Optional.of(user));
        when(repository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(user));
        when(repository.saveAndFlush(user)).thenReturn(user);
        assertSame(user,writer.sincronizar("issuer","sub"," ",null,Set.of()));
        assertEquals("issuer",user.getCognitoIssuer());assertEquals("Ana",user.getNombre());
        assertEquals(Set.of("PARTICIPANTE"),user.getRoles());
    }
    @Test void subjectFromDifferentIssuerDoesNotInheritAnExistingProfile() {
        var other=new Usuario();other.setId(9L);other.setCognitoIssuer("other-issuer");other.setEmail("other@example.com");
        when(repository.findByCognitoSub("sub")).thenReturn(Optional.of(other));
        when(repository.saveAndFlush(any())).thenAnswer(i->i.getArgument(0));
        var created=writer.sincronizar("issuer","sub",null,null,Set.of("DOCENTE"));
        assertNotSame(other,created);assertEquals("sub@cognito.local",created.getEmail());
        assertEquals("Nombre no disponible",created.getNombre());assertEquals(Set.of("DOCENTE"),created.getRoles());
        assertEquals("other-issuer",other.getCognitoIssuer());
    }
    @Test void verifiedEmailCollisionRequiresExplicitAccountLinking() {
        var owner=new Usuario();owner.setId(2L);
        when(repository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(owner));
        assertEquals(BusinessError.CONFLICT,assertThrows(BusinessException.class,
            ()->writer.sincronizar("issuer","sub","Ana"," a@example.com ",Set.of())).code());
        verify(repository,never()).saveAndFlush(any());
    }
    @Test void validExistingProfileRetainsEmailAndRejectsOverlongName() {
        var user=new Usuario();user.setId(1L);user.setNombre("sub");user.setEmail("a@example.com");
        when(repository.findByCognitoSubAndCognitoIssuer("sub","issuer")).thenReturn(Optional.of(user));
        when(repository.saveAndFlush(user)).thenReturn(user);
        writer.sincronizar("issuer","sub",null," ",Set.of("DOCENTE"));
        assertEquals("Nombre no disponible",user.getNombre());
        writer.sincronizar("issuer","sub"," Ana ","a@example.com",Set.of("DOCENTE"));
        assertEquals("Ana",user.getNombre());
        assertEquals(BusinessError.UNPROCESSABLE_ENTITY,assertThrows(BusinessException.class,
            ()->writer.sincronizar("issuer","sub","x".repeat(161),null,Set.of())).code());
        verify(repository,times(2)).saveAndFlush(any());
    }
}
