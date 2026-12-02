package com.duoc.cursos.service;

import com.duoc.cursos.model.Usuario;
import com.duoc.cursos.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioPresentationTest {
    @Test void identifiersAndSyntheticEmailsAreNotDisplayedAsPersonalInformation() {
        var repository=mock(UsuarioRepository.class);var service=new UsuarioService(repository);
        var user=new Usuario();user.setCognitoSub("subject");
        for(String name:new String[]{null," ","subject","12345678-1234-1234-1234-123456789abc"}) {
            user.setNombre(name);assertEquals("Nombre no disponible",service.nombreVisible(user));
        }
        user.setNombre("Ana");assertEquals("Ana",service.nombreVisible(user));
        for(String email:new String[]{null,"subject@cognito.local"}) {
            user.setEmail(email);assertEquals("",service.emailVisible(user));
        }
        user.setEmail("a@example.com");assertEquals("a@example.com",service.emailVisible(user));
        verifyNoInteractions(repository);
    }
}
