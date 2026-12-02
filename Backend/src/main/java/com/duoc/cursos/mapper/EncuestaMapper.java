package com.duoc.cursos.mapper;
import com.duoc.cursos.model.Encuesta;
import com.duoc.cursos.dto.ApiDtos.EncuestaResponse;
public final class EncuestaMapper {
    private EncuestaMapper() {}
    public static EncuestaResponse toResponse(Encuesta encuesta) {
        return new EncuestaResponse(
                encuesta.getId(),
                encuesta.getSatisfaccion(),
                encuesta.getUtilidad(),
                encuesta.getComentarios(),
                encuesta.getEnviadoEn()
        );
    }
}
