
package com.ironhousegym.service;

import com.ironhousegym.entity.EstadoMembresia;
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

    public MembresiaService(
            MembresiaRepository membresiaRepository,
            UsuarioRepository usuarioRepository,
            TipoMembresiaCatalogoRepository tipoMembresiaCatalogoRepository) {

        this.membresiaRepository = membresiaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tipoMembresiaCatalogoRepository = tipoMembresiaCatalogoRepository;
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

        if (clienteId == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un cliente.");
        }

        if (entrenadorId == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un entrenador.");
        }

        if (tipo == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un tipo de membresía.");
        }

        if (fechaInicio == null) {
            throw new IllegalArgumentException(
                    "Debe ingresar la fecha de inicio.");
        }

        if (fechaInicio.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "La fecha de inicio no puede ser futura.");
        }

        Usuario cliente = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el cliente seleccionado."));

        if (cliente.getRol() != Rol.CLIENTE || !cliente.isActivo()) {
            throw new IllegalArgumentException(
                    "El usuario seleccionado no es un cliente activo.");
        }

        Usuario entrenador = usuarioRepository.findById(entrenadorId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el entrenador seleccionado."));

        if (entrenador.getRol() != Rol.ENTRENADOR
                || !entrenador.isActivo()) {
            throw new IllegalArgumentException(
                    "El usuario seleccionado no es un entrenador activo.");
        }

        TipoMembresiaCatalogo tipoCatalogo = tipoMembresiaCatalogoRepository
                .findByNombreIgnoreCase(tipo.getEtiqueta())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El plan " + tipo.getEtiqueta()
                                + " no existe en el catálogo de membresías."));

        if (!Boolean.TRUE.equals(tipoCatalogo.getActivo())) {
            throw new IllegalArgumentException(
                    "El plan seleccionado no está activo.");
        }

        LocalDate fechaVencimiento = fechaInicio.plusMonths(tipo.getMeses());

        Membresia membresia = new Membresia();
        membresia.setCodigo(generarCodigo());
        membresia.setCliente(cliente);
        membresia.setEntrenador(entrenador);
        membresia.setTipo(tipo);
        membresia.setTipoCatalogo(tipoCatalogo);
        membresia.setFechaInicio(fechaInicio);
        membresia.setFechaRegistro(LocalDate.now());
        membresia.setFechaVencimiento(fechaVencimiento);

        if (fechaVencimiento.isBefore(LocalDate.now())) {
            membresia.setEstado(EstadoMembresia.VENCIDA);
        } else {
            membresia.setEstado(EstadoMembresia.VIGENTE);
        }

        return membresiaRepository.save(membresia);
    }

    public List<TipoMembresiaCatalogo> listarTiposActivos(){
        return tipoMembresiaCatalogoRepository.findByActivoTrueOrderByIdAsc();
    }
    @Transactional
    public Membresia registrarDesdeCatalogo(Long clienteId,Long entrenadorId,Long tipoId,LocalDate inicio){
        if(tipoId==null || clienteId==null || entrenadorId==null || inicio==null)
            throw new IllegalArgumentException("Completa cliente, entrenador, tipo y fecha.");
        if(inicio.isAfter(LocalDate.now())) throw new IllegalArgumentException("La fecha de inicio no puede ser futura.");
        var cliente=usuarioRepository.findById(clienteId).filter(u->u.getRol()==Rol.CLIENTE && u.isActivo())
            .orElseThrow(()->new IllegalArgumentException("Selecciona un cliente activo."));
        var entrenador=usuarioRepository.findById(entrenadorId).filter(u->u.getRol()==Rol.ENTRENADOR && u.isActivo())
            .orElseThrow(()->new IllegalArgumentException("Selecciona un entrenador activo."));
        var tipo=tipoMembresiaCatalogoRepository.findById(tipoId).filter(t->Boolean.TRUE.equals(t.getActivo()))
            .orElseThrow(()->new IllegalArgumentException("Selecciona un tipo de membresía activo."));
        Membresia m=new Membresia();m.setCodigo(generarCodigo());m.setCliente(cliente);m.setEntrenador(entrenador);m.setTipoCatalogo(tipo);
        java.util.Arrays.stream(TipoMembresia.values()).filter(t->t.getEtiqueta().equalsIgnoreCase(tipo.getNombre())).findFirst().ifPresent(m::setTipo);
        m.setFechaInicio(inicio);m.setFechaRegistro(LocalDate.now());m.setFechaVencimiento(inicio.plusDays(tipo.getDuracionDias()));
        m.setEstado(m.getFechaVencimiento().isBefore(LocalDate.now())?EstadoMembresia.VENCIDA:EstadoMembresia.VIGENTE);
        return membresiaRepository.save(m);
    }
    private String generarCodigo() {
        long numero = 1;

        while (true) {
            String codigo = String.format("MEM-%03d", numero);

            if (!membresiaRepository.existsByCodigo(codigo)) {
                return codigo;
            }

            numero++;
        }
    }
}
