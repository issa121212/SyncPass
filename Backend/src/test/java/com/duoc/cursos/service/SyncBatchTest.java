package com.duoc.cursos.service;

import com.duoc.cursos.domain.BusinessError;
import com.duoc.cursos.domain.BusinessException;
import com.duoc.cursos.dto.ApiDtos.*;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SyncBatchTest {
    @Test void attendanceBatchContinuesAfterARejectionAndPreservesCaptureMetadata() {
        var attendance = mock(AsistenciaService.class);
        var service = new SyncService(attendance, mock(EncuestaService.class));
        when(attendance.escanear(eq(2L), any())).thenThrow(new BusinessException(BusinessError.FORBIDDEN, "Detalle privado"));
        Instant capture = Instant.parse("2026-12-02T12:00:00Z");
        var result = service.sincronizarAsistencias(List.of(
            new AsistenciaSyncItem("uuid-1", 1L, "ESTUDIANTE_3", capture, -33.0, -70.0, 12.0, capture),
            new AsistenciaSyncItem("uuid-2", 2L, "ESTUDIANTE_3", capture, null, null, null, null),
            new AsistenciaSyncItem("uuid-3", 3L, "ESTUDIANTE_3", capture, null, null, null, null)));
        assertEquals(2, result.procesados()); assertEquals(1, result.errores());
        assertEquals(List.of("Evento 2: No se pudo procesar la operacion"), result.mensajes());
        verify(attendance).escanear(eq(1L), argThat(r -> r.clientUuid().equals("uuid-1") && r.esPresente()
            && r.marcadoEn().equals(capture) && r.ubicacionEn().equals(capture) && r.precisionMetros().equals(12.0)));
        verify(attendance).escanear(eq(3L), any());
        verify(attendance, times(3)).escanear(anyLong(), any());
    }

    @Test void surveyBatchReportsPartialSuccessWithoutLeakingExceptionsOrDroppingLaterItems() {
        var surveys = mock(EncuestaService.class);
        var service = new SyncService(mock(AsistenciaService.class), surveys);
        when(surveys.guardarPropia(eq(1L), any())).thenThrow(new IllegalStateException("SQL secret"));
        Instant sent = Instant.parse("2026-12-02T12:00:00Z");
        var result = service.sincronizarEncuestas(List.of(new EncuestaSyncItem(1L, 4, 5, null, sent),
            new EncuestaSyncItem(2L, 5, 3, "Comentario", sent)));
        assertEquals(1, result.procesados()); assertEquals(1, result.errores());
        assertFalse(result.mensajes().toString().contains("SQL"));
        verify(surveys).guardarPropia(eq(2L), argThat(r -> r.satisfaccion() == 5 && r.utilidad() == 3
            && r.comentarios().equals("Comentario") && r.enviadoEn().equals(sent)));
    }
}
