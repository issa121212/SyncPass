package com.duoc.cursos.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.*;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** AWS SDK is a controlled collaborator, not a real Cognito service. */
class CognitoAuthGatewayTest {
    private final CognitoIdentityProviderClient client = mock(CognitoIdentityProviderClient.class);
    private final CognitoAuthGateway gateway = new CognitoAuthGateway(client);
    @BeforeEach void configurePublicClient() {
        ReflectionTestUtils.setField(gateway, "clientId", "test-client");
        ReflectionTestUtils.setField(gateway, "userPoolId", "test-pool");
        ReflectionTestUtils.setField(gateway, "clientSecret", "");
    }

    @Test void registrationSendsPublicAttributesAndNormalizesGroups() {
        when(client.signUp(any(SignUpRequest.class))).thenReturn(SignUpResponse.builder().userSub("new-user").build());
        var result = gateway.registrar("a@example.com", "synthetic-password", "Ana", Set.of("participante"));
        assertEquals("new-user", result.sub());
        verify(client).signUp(argThat((SignUpRequest r) -> r.clientId().equals("test-client")
            && r.username().equals("a@example.com") && r.secretHash() == null
            && r.userAttributes().stream().anyMatch(a -> a.name().equals("name") && a.value().equals("Ana"))));
        verify(client).adminAddUserToGroup(argThat((AdminAddUserToGroupRequest r) ->
            r.groupName().equals("PARTICIPANTE") && r.userPoolId().equals("test-pool")));
    }

    @Test void confidentialLoginSignsTheRequestAndReturnsTheSdkTokens() {
        ReflectionTestUtils.setField(gateway, "clientSecret", "synthetic-secret");
        when(client.initiateAuth(any(InitiateAuthRequest.class))).thenReturn(InitiateAuthResponse.builder()
            .authenticationResult(AuthenticationResultType.builder().accessToken("synthetic-access")
                .idToken("synthetic-id").refreshToken("synthetic-refresh").expiresIn(3600).build()).build());
        var response = gateway.login("a@example.com", "synthetic-password");
        assertEquals("synthetic-access", response.accessToken());
        assertEquals("synthetic-refresh", response.refreshToken());
        assertEquals(3600, response.expiresIn());
        verify(client).initiateAuth(argThat((InitiateAuthRequest r) -> r.authFlow() == AuthFlowType.USER_PASSWORD_AUTH
            && r.authParameters().get("SECRET_HASH").equals("vVDg6dWaFOA/P8INz78/uW69UHxBf4x9zXTVcWWbdc0=")));
    }

    @Test void anAuthenticationChallengeIsNotReportedAsSuccessfulLogin() {
        when(client.initiateAuth(any(InitiateAuthRequest.class)))
            .thenReturn(InitiateAuthResponse.builder().challengeName(ChallengeNameType.NEW_PASSWORD_REQUIRED).build());
        var error = assertThrows(ResponseStatusException.class, () -> gateway.login("a@example.com", "synthetic-password"));
        assertEquals(409, error.getStatusCode().value());
    }

    @Test void logoutAndPasswordRecoveryUseTheRightCredentialsAndPropagateRejectedCodes() {
        gateway.logout("synthetic-access");
        gateway.solicitarRecuperacionContrasena("a@example.com");
        var rejection = CodeMismatchException.builder().message("Synthetic code mismatch").build();
        when(client.confirmForgotPassword(any(ConfirmForgotPasswordRequest.class))).thenThrow(rejection);
        assertSame(rejection, assertThrows(CodeMismatchException.class,
            () -> gateway.confirmarRecuperacionContrasena("a@example.com", "123456", "new-synthetic-password")));
        verify(client).globalSignOut(argThat((GlobalSignOutRequest r) -> r.accessToken().equals("synthetic-access")));
        verify(client).forgotPassword(argThat((ForgotPasswordRequest r) -> r.clientId().equals("test-client")
            && r.username().equals("a@example.com") && r.secretHash() == null));
        verify(client).confirmForgotPassword(argThat((ConfirmForgotPasswordRequest r) -> r.confirmationCode().equals("123456")
            && r.password().equals("new-synthetic-password")));
    }
}
