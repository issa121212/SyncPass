package com.duoc.cursos.mapper;
import com.duoc.cursos.model.Evento;
import com.duoc.cursos.dto.ApiDtos.EventoResponse;
/** Conversión pura: no consulta repositorios ni decide permisos. */
public final class EventoMapper {
    private EventoMapper() {}
    public static EventoResponse toResponse(Evento evento, long inscritos, long presentes,
            boolean inscrito, boolean esPresente, boolean encuestaRespondida) {
        return new EventoResponse(
                evento.getId(),
                evento.getProyecto().getId(),
                evento.getProyecto().getNombre(),
                evento.getNombre(),
                evento.getDescripcion(),
                evento.getFechaHora(),
                evento.getCupos(),
                inscritos,
                presentes,
                evento.getRecinto(),
                evento.getDireccion(),
                evento.getLatitud(),
                evento.getLongitud(),
                evento.getRadioMetros(),
                evento.getQrContenido(),
                evento.getEstado(),
                evento.getCreadoEn(),
                evento.getActualizadoEn(),
                inscrito,
                esPresente,
                encuestaRespondida,
                evento.getCodigoPublico()
        );
    }
}
