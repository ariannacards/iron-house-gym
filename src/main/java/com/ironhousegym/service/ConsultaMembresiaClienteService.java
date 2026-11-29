package com.ironhousegym.service;
import com.ironhousegym.dto.SolicitudClienteVista;
import com.ironhousegym.entity.*;
import com.ironhousegym.domain.FechaInicioMembresia;
import com.ironhousegym.domain.VigenciaMembresia;
import com.ironhousegym.repository.*;
import java.util.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional(readOnly=true)
public class ConsultaMembresiaClienteService {
    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final SolicitudBajaRepository solicitudes;
    public ConsultaMembresiaClienteService(UsuarioRepository usuarios, MembresiaRepository membresias, SolicitudBajaRepository solicitudes) {
        this.usuarios=usuarios; this.membresias=membresias; this.solicitudes=solicitudes;
    }
    public record Vista(List<Membresia> membresias, Long actualId, Map<Long,String> estados,
            List<SolicitudClienteVista> solicitudes, boolean periodosInconsistentes) { }
    public Vista consultar(String correo) {
        var cliente=usuarios.findByCorreo(correo).filter(u->u.isActivo()&&u.getRol()==Rol.CLIENTE)
                .orElseThrow(()->new AccessDeniedException("Solo puedes consultar tu propia membresía."));
        var propias=membresias.findByCliente_IdOrderByIdDesc(cliente.getId());
        var hoy=FechaInicioMembresia.hoy(); Map<Long,String> estados=new LinkedHashMap<>();
        for(var m:propias)estados.put(m.getId(),VigenciaMembresia.estado(m.getEstado(),m.getFechaVencimiento(),hoy).name());
        var actuales=propias.stream().filter(m->"VIGENTE".equals(estados.get(m.getId()))&&m.getFechaInicio()!=null&&!m.getFechaInicio().isAfter(hoy)).toList();
        var vistas=solicitudes.findByMembresia_Cliente_IdOrderByIdDesc(cliente.getId()).stream()
                .map(s->new SolicitudClienteVista(s.getCodigo(),s.getMembresia().getId(),s.getMembresia().getCodigo(),s.getEstado().name(),s.getFechaRegistro(),s.getFechaDecision())).toList();
        return new Vista(List.copyOf(propias),actuales.size()==1?actuales.getFirst().getId():null,Map.copyOf(estados),vistas,actuales.size()>1);
    }
}
