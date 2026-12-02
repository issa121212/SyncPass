package com.duoc.cursos.mapper;
import com.duoc.cursos.model.Asistencia;
import com.duoc.cursos.dto.ApiDtos.AsistenciaResponse;
import com.duoc.cursos.dto.ApiDtos.EncuestaResponse;
import com.duoc.cursos.dto.ApiDtos.UsuarioResumen;
/** Conversión pura de una asistencia y los datos relacionados ya obtenidos. */
public final class AsistenciaMapper {
    private AsistenciaMapper() {}
    public static AsistenciaResponse toResponse(Asistencia asistencia, UsuarioResumen persona, EncuestaResponse encuesta) {
        return new AsistenciaResponse(
                asistencia.getId(),
                asistencia.getEvento().getId(),
                persona,
                asistencia.isEsPresente(),
                asistencia.getMarcadoEn(),
                asistencia.getLatitud(),
                asistencia.getLongitud(),
                asistencia.getPrecisionMetros(),
                asistencia.getOrigen(),
                encuesta
        );
    }
}
