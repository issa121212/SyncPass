package com.duoc.cursos.service;
import com.duoc.cursos.integration.CognitoAuthGateway;
import org.junit.jupiter.api.Test;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class AuthPolicyTest {
    @Test void publicRegistrationCanOnlyAssignParticipant() {
        var gateway = mock(CognitoAuthGateway.class);
        var writer = mock(PerfilUsuarioWriter.class);
        when(gateway.registrar("a@example.com","password","Ana",Set.of("PARTICIPANTE")))
            .thenReturn(new CognitoAuthGateway.Registro("sub"));
        new AuthService(gateway, writer, mock(UsuarioService.class), "issuer", false).registrar("a@example.com","password","Ana");
        verify(writer).sincronizar("issuer","sub","Ana","a@example.com",Set.of("PARTICIPANTE"));
    }
    @Test void passwordProxyIsDisabledInProduction() {
        var gateway = mock(CognitoAuthGateway.class);
        var service = new AuthService(gateway,mock(PerfilUsuarioWriter.class),mock(UsuarioService.class),"issuer",false);
        assertEquals(BusinessError.NOT_FOUND, assertThrows(BusinessException.class,()->service.login("a","b")).code());
        verifyNoInteractions(gateway);
    }
    @Test void logoutRejectsMissingOrWrongSchemeAndForwardsOnlyBearerValue() {
        var gateway=mock(CognitoAuthGateway.class);
        var service=new AuthService(gateway,mock(PerfilUsuarioWriter.class),mock(UsuarioService.class),"issuer",true);
        for(String value:new String[]{null,"Basic synthetic"})
            assertEquals(BusinessError.BAD_REQUEST,assertThrows(BusinessException.class,()->service.logout(value)).code());
        verifyNoInteractions(gateway);
        service.logout("Bearer synthetic-access");
        verify(gateway).logout("synthetic-access");
    }
    @Test void enabledPasswordFlowAndRecoveryUseTheIdentityProvider() {
        var gateway=mock(CognitoAuthGateway.class);
        var service=new AuthService(gateway,mock(PerfilUsuarioWriter.class),mock(UsuarioService.class),"issuer",true);
        service.login("a@example.com","synthetic-password");
        service.solicitarRecuperacionContrasena("a@example.com");
        service.confirmarRecuperacionContrasena("a@example.com","123456","new-password");
        verify(gateway).login("a@example.com","synthetic-password");
        verify(gateway).solicitarRecuperacionContrasena("a@example.com");
        verify(gateway).confirmarRecuperacionContrasena("a@example.com","123456","new-password");
    }
}