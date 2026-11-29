
package com.ironhousegym.service;

import com.ironhousegym.entity.EstadoMembresia;
import com.ironhousegym.domain.VigenciaMembresia;
import com.ironhousegym.entity.Membresia;
import com.ironhousegym.entity.Rol;
import com.ironhousegym.entity.TipoMembresia;
import com.ironhousegym.entity.Usuario;
import com.ironhousegym.repository.MembresiaRepository;
import com.ironhousegym.repository.UsuarioRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import com.ironhousegym.entity.TipoMembresiaCatalogo;
import com.ironhousegym.repository.TipoMembresiaCatalogoRepository;

@Service
public class MembresiaService {

    private final MembresiaRepository membresiaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TipoMembresiaCatalogoRepository tipoMembresiaCatalogoRepository;
    private final MovimientoService movimientos;
    private final com.ironhousegym.repository.AsignacionClienteRepository asignaciones;

    public MembresiaService(
            MembresiaRepository membresiaRepository,
            UsuarioRepository usuarioRepository,
            TipoMembresiaCatalogoRepository tipoMembresiaCatalogoRepository, MovimientoService movimientos, com.ironhousegym.repository.AsignacionClienteRepository asignaciones) {

        this.membresiaRepository = membresiaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tipoMembresiaCatalogoRepository = tipoMembresiaCatalogoRepository;
        this.movimientos = movimientos;
        this.asignaciones = asignaciones;
    }

    @Transactional(readOnly = true)
    public List<Membresia> listarMembresias() {
        return membresiaRepository.findAllByOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarClientes() {
        return usuarioRepository.findAll()
                .stream()
                .filter(usuario -> usuario.getRol() == Rol.CLIENTE
                        && usuario.isActivo())
                .toList();
    }

    public record ResumenRegistro(String cliente,String plan,int duracionDias,LocalDate fechaInicio,LocalDate fechaVencimiento,String entrenador) {}
    @Transactional(readOnly=true)
    public ResumenRegistro previsualizar(Long clienteId,Long tipoId,Long entrenadorId,LocalDate inicio) {
        com.ironhousegym.domain.FechaInicioMembresia.validar(inicio);
        var cliente=usuarioRepository.findById(clienteId).filter(u->u.isActivo()&&u.getRol()==Rol.CLIENTE).orElseThrow(()->new IllegalArgumentException("Selecciona un cliente activo."));
        var entrenador=usuarioRepository.findById(entrenadorId).filter(u->u.isActivo()&&u.getRol()==Rol.ENTRENADOR).orElseThrow(()->new IllegalArgumentException("Selecciona un entrenador activo."));
        var tipo=tipoMembresiaCatalogoRepository.findById(tipoId).filter(t->Boolean.TRUE.equals(t.getActivo())).orElseThrow(()->new IllegalArgumentException("Selecciona un plan activo."));
        var fin=VigenciaMembresia.vencimiento(inicio,tipo.getDuracionDias());
        return new ResumenRegistro(cliente.getNombre(),tipo.getNombre(),tipo.getDuracionDias(),inicio,fin,entrenador.getNombre());
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarEntrenadores() {
        return usuarioRepository.findAll()
                .stream()
                .filter(usuario -> usuario.getRol() == Rol.ENTRENADOR
                        && usuario.isActivo())
                .toList();
    }

    @Transactional
    public Membresia registrarMembresia(
            Long clienteId,
            Long entrenadorId,
            TipoMembresia tipo,
            LocalDate fechaInicio) {

        if (clienteId == null) throw new IllegalArgumentException("Debe seleccionar un cliente.");
        if (entrenadorId == null) throw new IllegalArgumentException("Debe seleccionar un entrenador.");
        if (tipo == null) throw new IllegalArgumentException("Debe seleccionar un tipo de membresía.");
        if (fechaInicio == null) throw new IllegalArgumentException("Debe ingresar la fecha de inicio.");
        com.ironhousegym.domain.FechaInicioMembresia.validar(fechaInicio);
        obtenerClienteActivo(clienteId);
        // Compatibilidad del API anterior: resuelve el catálogo y utiliza la misma regla de días.
        var catalogo = tipoMembresiaCatalogoRepository.findByNombreIgnoreCase(tipo.getEtiqueta())
                .orElseThrow(() -> new IllegalArgumentException("El plan no existe en el catálogo de membresías."));
        return registrarDesdeCatalogo(clienteId, entrenadorId, catalogo.getId(), fechaInicio);
    }

    public List<TipoMembresiaCatalogo> listarTiposActivos(){
        return tipoMembresiaCatalogoRepository.findByActivoTrueOrderByIdAsc();
    }
    public List<TipoMembresiaCatalogo> listarTiposTodos(){return tipoMembresiaCatalogoRepository.findAllByOrderByIdAsc();}
    @Transactional
    public Membresia registrarDesdeCatalogo(Long clienteId,Long entrenadorId,Long tipoId,LocalDate inicio){
        if(tipoId==null || clienteId==null || entrenadorId==null || inicio==null)
            throw new IllegalArgumentException("Completa cliente, entrenador, tipo y fecha.");
        com.ironhousegym.domain.FechaInicioMembresia.validar(inicio);
        var cliente=obtenerClienteActivo(clienteId);
        var entrenador=usuarioRepository.findById(entrenadorId).filter(u->u.getRol()==Rol.ENTRENADOR && u.isActivo())
            .orElseThrow(()->new IllegalArgumentException("Selecciona un entrenador activo."));
        var tipo=tipoMembresiaCatalogoRepository.findById(tipoId).filter(t->Boolean.TRUE.equals(t.getActivo()))
            .orElseThrow(()->new IllegalArgumentException("Selecciona un tipo de membresía activo."));
        LocalDate fin = VigenciaMembresia.vencimiento(inicio, tipo.getDuracionDias());
        LocalDate hoy = com.ironhousegym.domain.FechaInicioMembresia.hoy();
        for (var existente : membresiaRepository.findAllByOrderByIdDesc()) {
            if (!existente.getCliente().getId().equals(clienteId)
                    || existente.getEstado()!=EstadoMembresia.VIGENTE) continue;
            var desde = existente.getFechaInicio();
            var hasta = existente.getFechaVencimiento();
            if (desde == null || hasta == null) {
                throw new IllegalArgumentException("La membresía anterior tiene fechas incompletas. Solicita su revisión antes de contratar otro periodo.");
            }
            if (!desde.isAfter(hoy) && !hasta.isBefore(hoy)) {
                throw new IllegalArgumentException("El cliente mantiene una membresía vigente. Espera su finalización antes de registrar otra.");
            }
            if (desde.isAfter(hoy) && !inicio.isAfter(hasta) && !fin.isBefore(desde)) {
                throw new IllegalArgumentException("El periodo elegido se superpone con una membresía futura ya contratada.");
            }
        }
        if (membresiaRepository.findAllByOrderByIdDesc().stream().anyMatch(existente ->
                existente.getCliente().getId().equals(clienteId)
                && existente.getTipoCatalogo().getId().equals(tipoId)
                && existente.getFechaInicio().equals(inicio)
                && existente.getFechaVencimiento().equals(fin)
                && existente.getEstado()!=EstadoMembresia.DADA_DE_BAJA)) {
            throw new IllegalArgumentException("Ya existe una membresía de ese cliente, plan y período.");
        }
        Membresia m=new Membresia();m.setCodigo(generarCodigo());m.setCliente(cliente);m.setEntrenador(entrenador);m.setTipoCatalogo(tipo);
        m.conservarCondiciones("CONTRATACION");
        java.util.Arrays.stream(TipoMembresia.values()).filter(t->t.getEtiqueta().equalsIgnoreCase(tipo.getNombre())).findFirst().ifPresent(m::setTipo);
        m.setFechaInicio(inicio);m.setFechaRegistro(com.ironhousegym.domain.FechaInicioMembresia.hoy());m.setFechaVencimiento(fin);
        m.setEstado(m.getFechaVencimiento().isBefore(com.ironhousegym.domain.FechaInicioMembresia.hoy())?EstadoMembresia.VENCIDA:EstadoMembresia.VIGENTE);
        vincularContratacion(cliente,entrenador);
        Membresia guardada = membresiaRepository.save(m);
        movimientos.registrar("MEMBRESIA_REGISTRADA", "Membresía " + m.getCodigo() + "; cliente " + cliente.getCodigo() + "; entrenador " + entrenador.getCodigo());
        return guardada;
    }
    @Transactional
    public void asignarEntrenador(Long clienteId,Long entrenadorId,String correoActor){
        cambiarAsignacion(clienteId,entrenadorId,correoActor,true);
    }
    @Transactional
    public void reasignarEntrenador(Long clienteId,Long entrenadorId,String correoActor){
        cambiarAsignacion(clienteId,entrenadorId,correoActor,false);
    }
    @Transactional(readOnly=true)
    public java.util.Optional<Usuario> entrenadorActual(Long clienteId){
        var actual=asignaciones.findByCliente_IdAndFechaHastaIsNull(clienteId);
        if(actual.isPresent())return java.util.Optional.of(actual.get().getEntrenador());
        return vigentesCliente(clienteId).stream().map(Membresia::getEntrenador).findFirst();
    }
    private List<Membresia> vigentesCliente(Long clienteId){
        LocalDate hoy=com.ironhousegym.domain.FechaInicioMembresia.hoy();
        return membresiaRepository.findAllByOrderByIdDesc().stream()
                .filter(m->m.getCliente().getId().equals(clienteId)&&m.getEstado()==EstadoMembresia.VIGENTE
                    &&m.getFechaVencimiento()!=null&&!m.getFechaVencimiento().isBefore(hoy)).toList();
    }
    private void guardarAsignacion(Usuario cliente,Usuario entrenador,String actor){
        var nueva=new com.ironhousegym.entity.AsignacionCliente();nueva.setCliente(cliente);nueva.setEntrenador(entrenador);
        nueva.setActor(actor);nueva.setFechaDesde(java.time.LocalDateTime.now(java.time.ZoneId.of("America/Lima")));asignaciones.save(nueva);
    }
    private void vincularContratacion(Usuario cliente,Usuario entrenador){
        var actual=asignaciones.findByCliente_IdAndFechaHastaIsNull(cliente.getId());
        if(actual.isPresent()){
            if(!actual.get().getEntrenador().getId().equals(entrenador.getId()))throw new IllegalArgumentException("El cliente ya tiene otro entrenador asignado. Usa Reasignar entrenador antes de contratar el nuevo periodo.");
            return;
        }
        var auth=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        guardarAsignacion(cliente,entrenador,auth==null?"Sistema":auth.getName());
    }
    private void cambiarAsignacion(Long clienteId,Long entrenadorId,String correoActor,boolean inicial){
        var actor=usuarioRepository.findByCorreo(correoActor).filter(u->u.isActivo()&&u.getRol()==Rol.RECEPCION)
                .orElseThrow(()->new org.springframework.security.access.AccessDeniedException("Solo Recepción puede asignar o reasignar entrenadores."));
        if(clienteId==null||entrenadorId==null)throw new IllegalArgumentException("Selecciona cliente y entrenador.");
        var cliente=obtenerClienteActivo(clienteId);
        var entrenador=usuarioRepository.findById(entrenadorId).filter(u->u.isActivo()&&u.getRol()==Rol.ENTRENADOR)
                .orElseThrow(()->new IllegalArgumentException("Selecciona un entrenador activo."));
        var historica=asignaciones.findByCliente_IdAndFechaHastaIsNull(clienteId);var vigentes=vigentesCliente(clienteId);
        boolean existe=historica.isPresent()||!vigentes.isEmpty();
        if(inicial&&existe)throw new IllegalArgumentException("El cliente ya tiene entrenador asignado. Usa Reasignar entrenador.");
        if(!inicial&&!existe)throw new IllegalArgumentException("El cliente no tiene entrenador previo. Usa Asignar entrenador.");
        var anteriores=new java.util.LinkedHashSet<Long>();
        historica.ifPresent(a->anteriores.add(a.getEntrenador().getId()));vigentes.forEach(m->anteriores.add(m.getEntrenador().getId()));
        if(existe&&anteriores.size()==1&&anteriores.contains(entrenadorId))throw new IllegalArgumentException("Seleccionaste al entrenador actual; no existe cambio.");
        historica.ifPresent(a->{a.setFechaHasta(java.time.LocalDateTime.now(java.time.ZoneId.of("America/Lima")));asignaciones.saveAndFlush(a);});
        int modificadas=0;
        for(var m:vigentes){
            var actual=membresiaRepository.bloquearParaBaja(m.getId()).orElseThrow();
            if(actual.getEstado()==EstadoMembresia.VIGENTE&&!actual.getFechaVencimiento().isBefore(com.ironhousegym.domain.FechaInicioMembresia.hoy())){
                actual.setEntrenador(entrenador);membresiaRepository.save(actual);modificadas++;
            }
        }
        guardarAsignacion(cliente,entrenador,actor.getCorreo());
        movimientos.registrarComo(actor.getCorreo(),inicial?"ENTRENADOR_ASIGNADO":"ENTRENADOR_REASIGNADO",
                "Cliente "+cliente.getCodigo()+"; anteriores "+anteriores+"; nuevo entrenador "+entrenador.getCodigo()+"; membresías vigentes actualizadas: "+modificadas);
    }

    private Usuario obtenerClienteActivo(Long id) {
        var cliente=usuarioRepository.bloquearCliente(id).orElseThrow(()->new IllegalArgumentException("No se encontró el cliente seleccionado."));
        if(cliente.getRol()!=Rol.CLIENTE||!cliente.isActivo())throw new IllegalArgumentException("El usuario seleccionado no es un cliente activo.");
        return cliente;
    }

    private String generarCodigo() {
        String codigo;
        do { codigo=String.format(java.util.Locale.ROOT,"MEM-%03d",membresiaRepository.siguienteNumeroCodigo()); }
        while(membresiaRepository.existsByCodigo(codigo));
        return codigo;
    }
}
