package com.ironhousegym.service;

import com.ironhousegym.entity.*;
import com.ironhousegym.repository.*;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultas paginadas; no realiza escrituras ni modifica los criterios de contratación. */
@Service @Transactional(readOnly=true)
public class ConsultaListadosService {
    private final UsuarioRepository usuarios;
    private final MembresiaRepository membresias;
    private final SolicitudBajaRepository solicitudes;
    private final TipoMembresiaCatalogoRepository tipos;
    public ConsultaListadosService(UsuarioRepository usuarios,MembresiaRepository membresias,
            SolicitudBajaRepository solicitudes,TipoMembresiaCatalogoRepository tipos){
        this.usuarios=usuarios;this.membresias=membresias;this.solicitudes=solicitudes;this.tipos=tipos;
    }
    private Pageable page(int pagina,int tamano,Sort sort){
        if(pagina<0||pagina>100000||tamano<1||tamano>100)throw new IllegalArgumentException("Selecciona una página válida y entre 1 y 100 resultados.");
        return PageRequest.of(pagina,tamano,sort);
    }
    private String patron(String buscar){
        String q=buscar==null?"":buscar.trim().toLowerCase(Locale.ROOT);
        if(q.length()>150)throw new IllegalArgumentException("La búsqueda admite hasta 150 caracteres.");
        return "%"+q.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
    }
    private Boolean activo(String filtro){
        if("ACTIVO".equalsIgnoreCase(filtro))return Boolean.TRUE;
        if("INACTIVO".equalsIgnoreCase(filtro))return Boolean.FALSE;
        return null;
    }
    private Rol rol(String filtro){try{return filtro==null?null:Rol.valueOf(filtro.trim().toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){return null;}}
    private Specification<Usuario> personas(String buscar,Rol rol,Boolean activo){
        String p=patron(buscar);
        return (root,query,b)->{
            var condiciones=new ArrayList<Predicate>();
            condiciones.add(b.or(b.like(b.lower(root.get("nombre")),p,'!'),b.like(b.lower(root.get("correo")),p,'!'),b.like(b.lower(root.get("documento")),p,'!'),b.like(b.lower(root.get("codigo")),p,'!')));
            if(rol!=null)condiciones.add(b.equal(root.get("rol"),rol));
            if(activo!=null)condiciones.add(b.equal(root.get("activo"),activo));
            return b.and(condiciones.toArray(Predicate[]::new));
        };
    }
    public Page<Usuario> usuarios(String buscar,String rol,String estado,int pagina,int tamano){
        return usuarios.findAll(personas(buscar,rol(rol),activo(estado)),page(pagina,tamano,Sort.by("id")));
    }
    public Page<Usuario> clientes(String buscar,String estado,int pagina,int tamano){
        return usuarios.findAll(personas(buscar,Rol.CLIENTE,activo(estado)),page(pagina,tamano,Sort.by(Sort.Order.asc("nombre").ignoreCase(),Sort.Order.asc("id"))));
    }
    public List<Usuario> clientesFormulario(Long seleccionado) {
        var lista=new ArrayList<>(clientes("","ACTIVO",0,10).getContent());
        if(seleccionado!=null&&lista.stream().noneMatch(u->u.getId().equals(seleccionado)))
            usuarios.findById(seleccionado).filter(u->u.getRol()==Rol.CLIENTE&&u.isActivo()).ifPresent(lista::add);
        return lista;
    }
    private void periodo(LocalDate desde,LocalDate hasta){if(desde!=null&&hasta!=null&&desde.isAfter(hasta))throw new IllegalArgumentException("La fecha desde no puede ser posterior a hasta.");}
    public Page<Membresia> membresias(String buscar,EstadoMembresia estado,LocalDate desde,LocalDate hasta,Long tipoId,int pagina,int tamano){
        periodo(desde,hasta);String p=patron(buscar);LocalDate hoy=com.ironhousegym.domain.FechaInicioMembresia.hoy();
        Specification<Membresia> filtro=(root,query,b)->{
            var condiciones=new ArrayList<Predicate>();
            condiciones.add(b.or(b.like(b.lower(root.get("cliente").get("nombre")),p,'!'),b.like(b.lower(root.get("cliente").get("documento")),p,'!'),b.like(b.lower(root.get("codigo")),p,'!')));
            if(estado==EstadoMembresia.VENCIDA)condiciones.add(b.or(b.equal(root.get("estado"),estado),b.and(b.equal(root.get("estado"),EstadoMembresia.VIGENTE),b.lessThan(root.get("fechaVencimiento"),hoy))));
            else if(estado!=null){condiciones.add(b.equal(root.get("estado"),estado));if(estado==EstadoMembresia.VIGENTE)condiciones.add(b.greaterThanOrEqualTo(root.get("fechaVencimiento"),hoy));}
            if(desde!=null)condiciones.add(b.greaterThanOrEqualTo(root.get("fechaInicio"),desde));
            if(hasta!=null)condiciones.add(b.lessThanOrEqualTo(root.get("fechaInicio"),hasta));
            if(tipoId!=null)condiciones.add(b.equal(root.get("tipoCatalogo").get("id"),tipoId));
            return b.and(condiciones.toArray(Predicate[]::new));
        };
        return membresias.findAll(filtro,page(pagina,tamano,Sort.by(Sort.Direction.DESC,"id")));
    }
    public Page<SolicitudBaja> solicitudes(String buscar,EstadoSolicitudBaja estado,LocalDate desde,LocalDate hasta,int pagina,int tamano){
        periodo(desde,hasta);String p=patron(buscar);
        Specification<SolicitudBaja> filtro=(root,query,b)->{
            var condiciones=new ArrayList<Predicate>();
            condiciones.add(b.or(b.like(b.lower(root.get("codigo")),p,'!'),b.like(b.lower(root.get("membresia").get("cliente").get("nombre")),p,'!'),b.like(b.lower(root.get("membresia").get("codigo")),p,'!')));
            if(estado!=null)condiciones.add(b.equal(root.get("estado"),estado));
            if(desde!=null)condiciones.add(b.greaterThanOrEqualTo(root.get("fechaRegistro"),desde));
            if(hasta!=null)condiciones.add(b.lessThanOrEqualTo(root.get("fechaRegistro"),hasta));
            return b.and(condiciones.toArray(Predicate[]::new));
        };
        return solicitudes.findAll(filtro,page(pagina,tamano,Sort.by(Sort.Direction.DESC,"id")));
    }
    public Page<TipoMembresiaCatalogo> tipos(String buscar,boolean soloActivos,int pagina,int tamano){
        String p=patron(buscar);
        Specification<TipoMembresiaCatalogo> filtro=(root,query,b)->{
            var nombre=b.like(b.lower(root.get("nombre")),p,'!');
            return soloActivos?b.and(nombre,b.isTrue(root.get("activo"))):nombre;
        };
        return tipos.findAll(filtro,page(pagina,tamano,Sort.by("id")));
    }
}
