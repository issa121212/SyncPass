package com.duoc.cursos.mapper;
import com.duoc.cursos.model.Proyecto;
import com.duoc.cursos.dto.ApiDtos.ProyectoResponse;
import com.duoc.cursos.dto.ApiDtos.UsuarioResumen;
public final class ProyectoMapper {
    private ProyectoMapper() {}
    public static ProyectoResponse toResponse(Proyecto proyecto, UsuarioResumen responsable) {
        return new ProyectoResponse(
                proyecto.getId(),
                proyecto.getNombre(),
                proyecto.getDescripcion(),
                proyecto.getAreaTematica(),
                proyecto.getUnidadVecinal(),
                proyecto.getFechaInicio(),
                proyecto.getFechaFin(),
                proyecto.getEstado(),
                responsable,
                proyecto.getCreadoEn(),
                proyecto.getActualizadoEn(),
                proyecto.getCodigoPublico()
        );
    }
}
