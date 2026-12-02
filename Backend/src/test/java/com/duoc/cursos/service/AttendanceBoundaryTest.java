package com.duoc.cursos.service;

import com.duoc.cursos.dto.ApiDtos.AsistenciaRequest;
import com.duoc.cursos.model.Evento;
import org.junit.jupiter.api.Test;
import com.duoc.cursos.domain.BusinessException;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class AttendanceBoundaryTest {
    final Instant now = Instant.parse("2026-12-02T12:00:00Z");
    Evento zone(Double lat, Double lon, Integer radius) {
        var event = new Evento(); event.setLatitud(lat); event.setLongitud(lon); event.setRadioMetros(radius); return event;
    }
    AsistenciaRequest capture(Double lat, Double lon, Double accuracy, Instant location, Instant marked) {
        return new AsistenciaRequest("ESTUDIANTE_1", true, marked, lat, lon, accuracy, "capture", location);
    }
    void rejected(Evento event, AsistenciaRequest request, String reason) {
        assertEquals(reason, assertThrows(BusinessException.class,
            () -> new AttendanceLocationPolicy("ENFORCE").validate(event, request, now)).getMessage());
    }
    @Test void malformedZonesFailClosedBeforeEvaluatingCapture() {
        for (Evento event : new Evento[]{zone(null, 0.0, 200), zone(0.0, null, 200),
                zone(Double.NaN, 0.0, 200), zone(0.0, Double.POSITIVE_INFINITY, 200),
                zone(-91.0, 0.0, 200), zone(91.0, 0.0, 200), zone(0.0, -181.0, 200), zone(0.0, 181.0, 200),
                zone(0.0, 0.0, null), zone(0.0, 0.0, 0), zone(0.0, 0.0, 50001)}) {
            rejected(event, capture(0.0, 0.0, 10.0, now, now), "GEO_ZONA_INVALIDA");
        }
        assertEquals("SIN_ZONA", new AttendanceLocationPolicy("ENFORCE")
            .validate(zone(null, null, null), capture(null, null, null, null, null), now).status());
    }
    @Test void everyRequiredMeasurementIsCheckedAndInvalidPointsCannotPass() {
        for (AsistenciaRequest request : new AsistenciaRequest[]{capture(null,0.0,10.0,now,now),
            capture(0.0,null,10.0,now,now), capture(0.0,0.0,null,now,now),
            capture(0.0,0.0,10.0,null,now), capture(0.0,0.0,10.0,now,null)}) {
            rejected(zone(0.0,0.0,200), request, "GEO_DATOS_AUSENTES");
        }
        rejected(zone(0.0,0.0,200),capture(91.0,0.0,10.0,now,now),"GEO_COORDENADAS_INVALIDAS");
        for (double accuracy : new double[]{Double.NaN,Double.POSITIVE_INFINITY,0.0,-1.0,100.01})
            rejected(zone(0.0,0.0,200),capture(0.0,0.0,accuracy,now,now),"GEO_PRECISION_INSUFICIENTE");
        rejected(zone(0.0,0.0,40),capture(0.0,0.0,21.0,now,now),"GEO_PRECISION_INSUFICIENTE");
    }
    @Test void timestampsUseCaptureTimeAndEnforceInclusiveLimits() {
        var policy = new AttendanceLocationPolicy("ENFORCE"); var event = zone(0.0,0.0,200);
        rejected(event,capture(0.0,0.0,10.0,now.plusSeconds(1),now),"GEO_UBICACION_ANTIGUA");
        rejected(event,capture(0.0,0.0,10.0,now.minusSeconds(121),now),"GEO_UBICACION_ANTIGUA");
        rejected(event,capture(0.0,0.0,10.0,now.plusSeconds(31),now.plusSeconds(31)),"GEO_CAPTURA_FUERA_DE_PLAZO");
        rejected(event,capture(0.0,0.0,10.0,now.minusSeconds(86401),now.minusSeconds(86401)),"GEO_CAPTURA_FUERA_DE_PLAZO");
        assertEquals("VALIDADA",policy.validate(event,capture(0.0,0.0,100.0,now.minusSeconds(120),now),now).status());
        for (Instant marked : new Instant[]{now.plusSeconds(30),now.minusSeconds(86400)})
            assertEquals("VALIDADA",policy.validate(event,capture(0.0,0.0,10.0,marked,marked),now).status());
    }
    @Test void auditRecordsViolationWithoutGrantingVerifiedStatus() {
        var result = new AttendanceLocationPolicy("AUDIT",null,"",null)
            .validate(zone(0.0,0.0,200),capture(1.0,1.0,10.0,now,now),now);
        assertEquals("AUDITORIA_RECHAZADA",result.status()); assertEquals("GEO_FUERA_DE_ZONA",result.reason());
    }
}

