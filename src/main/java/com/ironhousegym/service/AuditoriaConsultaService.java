package com.ironhousegym.service;

import com.ironhousegym.entity.Movimiento;
import com.ironhousegym.repository.MovimientoRepository;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuditoriaConsultaService {
    private final MovimientoRepository movimientos;

    public AuditoriaConsultaService(MovimientoRepository movimientos) { this.movimientos = movimientos; }

    public Page<Movimiento> buscar(String texto, LocalDate desde, LocalDate hasta, int pagina, int tamano) {
        return consultar(texto, desde, hasta, pagina, tamano, null).pagina();
    }

    public com.ironhousegym.dto.PaginaAuditoria consultar(String texto, LocalDate desde, LocalDate hasta,
                                                        int pagina, int tamano, Long hastaId) {
        return consultar(texto,desde,hasta,pagina,tamano,hastaId,"todas","");
    }

    public java.util.Map<String,String> etiquetas() {
        return java.util.Map.ofEntries(
            java.util.Map.entry("USUARIO_ACTIVADO","Cuenta activada"),java.util.Map.entry("USUARIO_DESACTIVADO","Cuenta desactivada"),
            java.util.Map.entry("ACCESO_RESTABLECIDO","Contraseña temporal restablecida"),java.util.Map.entry("ENTRENADOR_REASIGNADO","Entrenador reasignado"),
            java.util.Map.entry("ENTRENADOR_ASIGNADO","Entrenador asignado"),java.util.Map.entry("USUARIO_CREADO","Cuenta registrada"),
            java.util.Map.entry("USUARIO_EDITADO","Datos de cuenta actualizados"),java.util.Map.entry("CLIENTE_REGISTRADO","Cliente registrado"),
            java.util.Map.entry("CLIENTE_ACTUALIZADO","Datos del cliente actualizados"),java.util.Map.entry("MEMBRESIA_REGISTRADA","Membresía registrada"),
            java.util.Map.entry("TIPO_CREADO","Tipo de membresía registrado"),java.util.Map.entry("TIPO_EDITADO","Tipo de membresía actualizado"),
            java.util.Map.entry("COMUNICADO_PUBLICADO","Comunicado publicado"),java.util.Map.entry("COMUNICADO_ACTUALIZADO","Comunicado actualizado"),
            java.util.Map.entry("COMUNICADO_RETIRADO","Comunicado retirado"),
            java.util.Map.entry("BAJA_SOLICITADA","Solicitud de baja registrada"),
            java.util.Map.entry("BAJA_APROBADA","Baja aprobada"),
            java.util.Map.entry("TIPO_ACTIVADO","Tipo de membresía disponible"),
            java.util.Map.entry("TIPO_DESACTIVADO","Tipo de membresía no disponible"));
    }
    /** Solo filtra la presentación; no cambia los eventos registrados. */
    public boolean esAdministrativa(String accion) {
        return accion != null && etiquetas().containsKey(accion);
    }
    public com.ironhousegym.dto.PaginaAuditoria consultar(String texto, LocalDate desde, LocalDate hasta,
            int pagina, int tamano, Long hastaId, String ambito, String operacion) {
        if(!java.util.Set.of("todas","operativas","administrativas").contains(ambito))throw new IllegalArgumentException("Selecciona una vista de movimientos válida.");
        if(operacion==null)operacion="";
        if(!operacion.isEmpty()&&!operacion.matches("[A-Z_]{1,100}"))throw new IllegalArgumentException("Selecciona una operación válida.");
        if (pagina < 0 || tamano < 1 || tamano > 100)
            throw new IllegalArgumentException("Indica una página válida y un tamaño entre 1 y 100 resultados.");
        if (desde != null && hasta != null && desde.isAfter(hasta))
            throw new IllegalArgumentException("La fecha desde no puede ser posterior a hasta.");
        String termino = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        if (termino.length() > 500) throw new IllegalArgumentException("La búsqueda admite hasta 500 caracteres.");
        String patron = "%" + termino.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        long ancla = hastaId == null ? movimientos.ultimoId() : hastaId;
        if (ancla < 0) throw new IllegalArgumentException("El enlace de la página de auditoría no es válido.");
        java.time.LocalDateTime finExclusivo;
        try { finExclusivo = hasta == null ? null : hasta.plusDays(1).atStartOfDay(); }
        catch (java.time.DateTimeException ex) { throw new IllegalArgumentException("Revisa la fecha final del período."); }
        java.util.List<String> acciones=null;
        if("administrativas".equals(ambito))acciones=java.util.List.copyOf(etiquetas().keySet());
        if("operativas".equals(ambito))acciones=java.util.List.of("USUARIO_ACTIVADO","USUARIO_DESACTIVADO","ACCESO_RESTABLECIDO","ENTRENADOR_REASIGNADO");
        if(!operacion.isEmpty())acciones=acciones==null||acciones.contains(operacion)?java.util.List.of(operacion):java.util.List.of("SIN_COINCIDENCIAS");
        var resultados = acciones==null
                ? movimientos.buscarHistorico(patron,desde==null?null:desde.atStartOfDay(),finExclusivo,ancla,PageRequest.of(pagina,tamano))
                : movimientos.buscarHistoricoPorAcciones(patron,desde==null?null:desde.atStartOfDay(),finExclusivo,ancla,acciones,PageRequest.of(pagina,tamano));
        return new com.ironhousegym.dto.PaginaAuditoria(resultados, ancla);
    }
}
