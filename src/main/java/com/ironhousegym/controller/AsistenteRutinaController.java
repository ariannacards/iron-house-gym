package com.ironhousegym.controller;

import com.ironhousegym.dto.*;
import com.ironhousegym.entity.*;
import com.ironhousegym.service.*;
import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasRole('ENTRENADOR')")
@RequestMapping("/planificacion/{clienteId}/asistente")
public class AsistenteRutinaController {
    private static final String CLAVE=AsistenteRutinaController.class.getName();
    private final EntrenamientoService entrenamiento;
    private final EvaluacionClienteService evaluaciones;
    private final CatalogoEjercicioService catalogo;
    private final AsistenteRutinaService servicio;
    public AsistenteRutinaController(EntrenamientoService e,EvaluacionClienteService v,CatalogoEjercicioService c,AsistenteRutinaService s) {
        entrenamiento=e;evaluaciones=v;catalogo=c;servicio=s;
    }
    static final class Estado {
        Long actor,cliente,origen;RutinaForm datos;int maximo=1;String guardado;boolean terminado;
    }
    @InitBinder("entrada")
    void campos(WebDataBinder b) {
        b.setAutoGrowCollectionLimit(200);
        b.setAllowedFields("titulo","objetivo","evaluacionId","programa","sesionesJson","sesiones[*].nombre",
                "ejercicios[*].catalogoId","ejercicios[*].series","ejercicios[*].repeticiones","ejercicios[*].descansoSegundos","ejercicios[*].instrucciones");
    }
    @SuppressWarnings("unchecked")
    private Map<String,Estado> estados(HttpSession session) {
        Object a=session.getAttribute(CLAVE);
        if(a instanceof Map<?,?>)return (Map<String,Estado>)a;
        var mapa=new LinkedHashMap<String,Estado>();session.setAttribute(CLAVE,mapa);return mapa;
    }
    private Usuario actor(Authentication a) {return entrenamiento.actor(a.getName(),Rol.ENTRENADOR);}
    private Estado exigir(HttpSession s,String token,Long cliente,Usuario actor) {
        var estado=estados(s).get(token);
        if(estado==null)throw new ResponseStatusException(HttpStatus.CONFLICT,"El asistente caducó. Vuelve a Mis clientes.");
        if(!Objects.equals(estado.actor,actor.getId())||!Objects.equals(estado.cliente,cliente))throw new AccessDeniedException("No tienes acceso a esta planificación.");
        entrenamiento.clienteAsignado(actor,cliente);
        if(estado.datos.getId()!=null&&!estado.terminado) {
            var rutina=entrenamiento.rutinaEntrenador(actor,estado.datos.getId());
            if(!"BORRADOR".equals(rutina.getEstado()))throw new ResponseStatusException(HttpStatus.CONFLICT,"La rutina ya se publicó. Consulta su detalle.");
        }
        return estado;
    }
    private String ruta(Long c,String token,int paso) {return "/planificacion/"+c+"/asistente/"+token+"/paso/"+paso;}
    @GetMapping
    public String iniciar(@PathVariable Long clienteId,@RequestParam(required=false)Long rutinaId,Authentication a,HttpSession s) {
        synchronized(s) {
            var entrenador=actor(a);entrenamiento.clienteAsignado(entrenador,clienteId);
            for(var item:estados(s).entrySet()) {
                var e=item.getValue();
                if(!e.terminado&&Objects.equals(e.actor,entrenador.getId())&&Objects.equals(e.cliente,clienteId)&&Objects.equals(e.origen,rutinaId))return "redirect:"+ruta(clienteId,item.getKey(),1);
            }
            if(estados(s).values().stream().filter(e->!e.terminado).count()>=10)throw new ResponseStatusException(HttpStatus.CONFLICT,"Cierra un asistente antes de abrir otro.");
            var e=new Estado();e.actor=entrenador.getId();e.cliente=clienteId;e.origen=rutinaId;e.datos=new RutinaForm();
            if(rutinaId!=null) {
                var r=entrenamiento.rutinaEntrenador(entrenador,rutinaId);
                if(!r.getCliente().getId().equals(clienteId))throw new AccessDeniedException("No tienes acceso a esta rutina.");
                if(!"BORRADOR".equals(r.getEstado()))return "redirect:/rutinas/"+rutinaId;
                e.datos=servicio.copiar(entrenamiento.formulario(r));
            }
            String token=UUID.randomUUID().toString();estados(s).put(token,e);
            return "redirect:"+ruta(clienteId,token,1);
        }
    }
    private PasoRutinaForm entrada(Estado e,int sesion) {
        var f=new PasoRutinaForm();var d=servicio.copiar(e.datos);
        f.setTitulo(d.getTitulo());f.setObjetivo(d.getObjetivo());f.setPrograma(d.getPrograma());f.setEvaluacionId(d.getEvaluacionId());f.setSesiones(d.getSesiones());
        if(sesion>=0&&sesion<d.getSesiones().size())f.setEjercicios(d.getSesiones().get(sesion).getEjercicios());
        return f;
    }
    private String vista(Long c,String token,int paso,int sesion,Estado e,Usuario actor,Model m,Map<String,String> errores) {
        if(paso<1||paso>5)throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        m.addAttribute("cliente",ClienteAsignadoResumen.de(entrenamiento.clienteAsignado(actor,c)));
        m.addAttribute("token",token);m.addAttribute("paso",paso);m.addAttribute("datos",e.datos);m.addAttribute("sesion",sesion);
        m.addAttribute("errores",errores);m.addAttribute("evaluaciones",evaluaciones.listar(c,actor.getCorreo()));m.addAttribute("programas",ProgramaBExperience.values());
        var lista=catalogo.buscar("",actor.getCorreo());m.addAttribute("catalogoEjercicios",lista);
        m.addAttribute("nombreCatalogo",lista.stream().collect(java.util.stream.Collectors.toMap(EjercicioCatalogo::getId,EjercicioCatalogo::getNombre)));
        m.addAttribute("rutinaActualId",entrenamiento.rutinaActualId(entrenamiento.clienteAsignado(actor,c)));
        if(!m.containsAttribute("entrada"))m.addAttribute("entrada",entrada(e,sesion));
        if(sesion>=0&&sesion<e.datos.getSesiones().size())m.addAttribute("sesionDatos",e.datos.getSesiones().get(sesion));
        return "asistente-rutina/paso-"+paso;
    }
    @GetMapping("/{token}/paso/{paso}")
    public String paso(@PathVariable Long clienteId,@PathVariable String token,@PathVariable int paso,@RequestParam(defaultValue="0")int sesion,Authentication a,HttpSession s,Model m) {
        synchronized(s) {
            var actor=actor(a);var e=exigir(s,token,clienteId,actor);
            if(e.terminado)return "redirect:/rutinas";
            if(paso>e.maximo)return "redirect:"+ruta(clienteId,token,e.maximo);
            if(paso==4&&(sesion<0||sesion>=e.datos.getSesiones().size()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona una sesión válida.");
            return vista(clienteId,token,paso,sesion,e,actor,m,Map.of());
        }
    }
    @PostMapping("/{token}/paso/{paso}")
    public String guardar(@PathVariable Long clienteId,@PathVariable String token,@PathVariable int paso,
            @ModelAttribute("entrada")PasoRutinaForm f,BindingResult binding,@RequestParam(defaultValue="continuar")String accion,
            @RequestParam(defaultValue="0")int sesion,@RequestParam(required=false)Integer irSesion,
            @RequestParam(required=false)Integer quitarSesion,@RequestParam(required=false)String moverSesion,
            @RequestParam(required=false)Integer quitarEjercicio,@RequestParam(required=false)String moverEjercicio,@RequestParam(defaultValue="false")boolean confirmar,
            Authentication a,HttpSession s,Model m,RedirectAttributes flash,jakarta.servlet.http.HttpServletRequest request) {
        synchronized(s) {
            var actor=actor(a);var e=exigir(s,token,clienteId,actor);
            if(e.terminado)return "redirect:/rutinas";
            if(paso<1||paso>5||paso>e.maximo)throw new ResponseStatusException(HttpStatus.CONFLICT,"Completa el paso anterior.");
            Map<String,String> errores=new LinkedHashMap<>();
            for(var field:binding.getFieldErrors())errores.putIfAbsent(field.getField(),"Ingresa un número entero válido.");
            var tecnicos=Set.of("_csrf","accion","sesion","irSesion","quitarSesion","moverSesion","quitarEjercicio","moverEjercicio","confirmar","_confirmar","clienteId","token","paso");
            if(Arrays.stream(binding.getSuppressedFields()).anyMatch(x->request.getParameterMap().containsKey(x)&&!tecnicos.contains(x)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"El formulario contiene campos no permitidos.");
            if(!Set.of("continuar","volver","guardar","publicar","agregarSesion","agregarEjercicio").contains(accion)
                    || "publicar".equals(accion)&&paso!=5 || "guardar".equals(accion)&&paso<4)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona una acción válida.");
            if(!errores.isEmpty())return vista(clienteId,token,paso,sesion,e,actor,m,errores);
            boolean volver="volver".equals(accion);
            try {
                if(paso==1) {
                    e.datos.setTitulo(f.getTitulo());e.datos.setObjetivo(f.getObjetivo());
                    errores.putAll(servicio.validarIdentidad(e.datos));
                } else if(paso==2) {
                    e.datos.setEvaluacionId(f.getEvaluacionId());e.datos.setPrograma(f.getPrograma());
                    if(!volver)errores.putAll(servicio.validarPrograma(actor,clienteId,e.datos));
                    if(errores.isEmpty()&&e.datos.getEvaluacionId()!=null&&(e.datos.getObjetivo()==null||e.datos.getObjetivo().isBlank()))e.datos.setObjetivo(evaluaciones.autorizada(e.datos.getEvaluacionId(),clienteId,actor).getObjetivos());
                } else if(paso==3) {
                    servicio.ordenar(e.datos,f);
                    if(quitarSesion!=null) {indice(quitarSesion,e.datos.getSesiones().size());e.datos.getSesiones().remove((int)quitarSesion);return "redirect:"+ruta(clienteId,token,3);}
                    if(moverSesion!=null) {mover(e.datos.getSesiones(),moverSesion);return "redirect:"+ruta(clienteId,token,3);}
                    if("agregarSesion".equals(accion)) {
                        if(e.datos.getSesiones().size()>=50)throw new IllegalArgumentException("El máximo es 50 sesiones.");
                        e.datos.getSesiones().add(new SesionPlanForm());return "redirect:"+ruta(clienteId,token,3);
                    }
                    if(!volver)errores.putAll(servicio.validarSesiones(e.datos));
                } else if(paso==4) {
                    indice(sesion,e.datos.getSesiones().size());var dia=e.datos.getSesiones().get(sesion);dia.setEjercicios(f.getEjercicios());
                    if(quitarEjercicio!=null) {indice(quitarEjercicio,dia.getEjercicios().size());dia.getEjercicios().remove((int)quitarEjercicio);return "redirect:"+ruta(clienteId,token,4)+"?sesion="+sesion;}
                    if(moverEjercicio!=null) {mover(dia.getEjercicios(),moverEjercicio);return "redirect:"+ruta(clienteId,token,4)+"?sesion="+sesion;}
                    if("agregarEjercicio".equals(accion)) {if(dia.getEjercicios().size()>=200)throw new IllegalArgumentException("El máximo es 200 ejercicios por rutina.");dia.getEjercicios().add(new EjercicioPlanForm());return "redirect:"+ruta(clienteId,token,4)+"?sesion="+sesion;}
                    if(!volver)errores.putAll(servicio.validarEjercicios(actor,dia,!"guardar".equals(accion)));
                    if(irSesion!=null) {indice(irSesion,e.datos.getSesiones().size());return "redirect:"+ruta(clienteId,token,4)+"?sesion="+irSesion;}
                }
                if(errores.isEmpty()&&("guardar".equals(accion)||paso==5&&!volver)) {
                    boolean publicar="publicar".equals(accion);
                    if(publicar&&!confirmar)errores.put("confirmar","Confirma que revisaste la rutina.");
                    errores.putAll(validarTodo(e,actor,publicar));
                    if(errores.isEmpty()) {
                        String huella=servicio.huella(e.datos);
                        if(publicar||e.datos.getId()==null||!huella.equals(e.guardado)) {
                            var rutina=servicio.guardar(actor,clienteId,e.datos,publicar);e.datos.setId(rutina.getId());e.guardado=servicio.huella(e.datos);
                        }
                        if(paso==5) {e.terminado=true;flash.addFlashAttribute("mensajeExito",publicar?"Rutina publicada.":"Borrador guardado.");return "redirect:/rutinas";}
                        flash.addFlashAttribute("mensajeExito","Borrador guardado.");return "redirect:"+ruta(clienteId,token,4)+"?sesion="+sesion;
                    }
                }
            } catch(IllegalArgumentException ex) {errores.putIfAbsent(paso==3?"sesiones":paso==4?"ejercicios":"resumen",ex.getMessage());}
            if(!errores.isEmpty())return vista(clienteId,token,paso,sesion,e,actor,m,errores);
            int siguiente=volver?Math.max(1,paso-1):Math.min(5,paso+1);
            if(paso==4&&!volver&&sesion+1<e.datos.getSesiones().size())return "redirect:"+ruta(clienteId,token,4)+"?sesion="+(sesion+1);
            e.maximo=Math.max(e.maximo,siguiente);return "redirect:"+ruta(clienteId,token,siguiente);
        }
    }
    private Map<String,String> validarTodo(Estado e,Usuario actor,boolean publicar) {
        Map<String,String> errores=new LinkedHashMap<>();errores.putAll(servicio.validarIdentidad(e.datos));errores.putAll(servicio.validarPrograma(actor,e.cliente,e.datos));errores.putAll(servicio.validarSesiones(e.datos));
        int total=0;
        for(int i=0;i<e.datos.getSesiones().size();i++) {
            var d=e.datos.getSesiones().get(i);total+=d.getEjercicios().size();
            if(!servicio.validarEjercicios(actor,d,publicar).isEmpty())errores.put("resumen","Revisa los ejercicios de la sesión "+(i+1)+".");
        }
        if(total>200)errores.put("resumen","El máximo es 200 ejercicios por rutina.");
        return errores;
    }
    private void indice(int i,int size) {if(i<0||i>=size)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona una opción válida.");}
    private void mover(List<?> lista,String operacion) {
        String[] p=operacion.split(":");
        try {int i=Integer.parseInt(p[0]);indice(i,lista.size());int j="arriba".equals(p[1])?i-1:"abajo".equals(p[1])?i+1:i;indice(j,lista.size());Collections.swap(lista,i,j);}
        catch(IndexOutOfBoundsException|NumberFormatException ex) {throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Revisa el orden.");}
    }
    @PostMapping("/{token}/cancelar")
    public String cancelar(@PathVariable Long clienteId,@PathVariable String token,Authentication a,HttpSession s) {
        synchronized(s) {var e=exigir(s,token,clienteId,actor(a));e.terminado=true;return "redirect:/planificacion/"+clienteId;}
    }
}
