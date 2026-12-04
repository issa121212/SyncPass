package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.AsistenciaRequest;
import com.duoc.cursos.model.Evento;
import org.junit.jupiter.api.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.domain.BusinessError;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class WebReceptionPolicyTest {
    final Instant now = Instant.parse("2026-12-01T12:00:00Z");
    final AttendanceLocationPolicy policy = new AttendanceLocationPolicy("ENFORCE", "web", "android", "web,android");
    Evento event;
    @BeforeEach void setup() {
        event = new Evento(); event.setLatitud(0.0); event.setLongitud(0.0); event.setRadioMetros(200);
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    void authenticate(String client, String use) {
        var jwt = Jwt.withTokenValue("synthetic").header("alg", "RS256")
                .claim("client_id", client).claim("token_use", use).subject("receiver")
                .issuer("https://issuer.example").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
    AsistenciaRequest request(Double latitude, Double accuracy, Instant locationTime) {
        return new AsistenciaRequest("ESTUDIANTE_3", true, now, latitude, latitude, accuracy, "uuid-1", locationTime);
    }
    @Test void configuredWebAccessTokenIsRecordedAsUnverified() {
        authenticate("web", "access");
        var decision = policy.validate(event, request(null, null, null), now);
        assertEquals("WEB_NO_VERIFICADA", decision.status());
        assertEquals("PRESENCIA_ASUMIDA_POR_RECEPCION", decision.reason());
    }
    @Test void androidStillRequiresCoordinatesAndRejectsOutsideZone() {
        authenticate("android", "access");
        assertEquals(BusinessError.UNPROCESSABLE_ENTITY, assertThrows(BusinessException.class, () -> policy.validate(event, request(null, null, null), now)).code());
        assertEquals("GEO_FUERA_DE_ZONA", assertThrows(BusinessException.class, () -> policy.validate(event, request(1.0, 10.0, now), now)).getMessage());
    }
    @Test void androidStillRejectsOldOrImpreciseLocationAndAcceptsValidCapture() {
        authenticate("android", "access");
        assertEquals("GEO_PRECISION_INSUFICIENTE", assertThrows(BusinessException.class, () -> policy.validate(event, request(0.0, 150.0, now), now)).getMessage());
        assertEquals("GEO_UBICACION_ANTIGUA", assertThrows(BusinessException.class, () -> policy.validate(event, request(0.0, 10.0, now.minusSeconds(121)), now)).getMessage());
        assertEquals("VALIDADA", policy.validate(event, request(0.0, 10.0, now), now).status());
    }
    @Test void unknownIdTokenOrUnauthenticatedContextDoesNotGetException() {
        for (String[] identity : new String[][]{{"unknown", "access"}, {"web", "id"}}) {
            authenticate(identity[0], identity[1]);
            assertThrows(BusinessException.class, () -> policy.validate(event, request(null, null, null), now));
        }
        SecurityContextHolder.clearContext();
        assertThrows(BusinessException.class, () -> policy.validate(event, request(null, null, null), now));
    }
    @Test void defaultIsDisabledAndUnsafeConfigurationFailsAtStartup() {
        authenticate("web", "access");
        assertThrows(BusinessException.class, () -> new AttendanceLocationPolicy("ENFORCE").validate(event, request(null, null, null), now));
        assertThrows(IllegalArgumentException.class, () -> new AttendanceLocationPolicy("ENFORCE", "android", "android", "android,web"));
        assertThrows(IllegalArgumentException.class, () -> new AttendanceLocationPolicy("ENFORCE", "other", "android", "android,web"));
    }
}
