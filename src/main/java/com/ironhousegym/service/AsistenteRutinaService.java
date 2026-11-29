package com.ironhousegym.service;

import com.ironhousegym.dto.*;
import com.ironhousegym.entity.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

/** Validación del asistente; las reglas y escrituras siguen en los servicios existentes. */
@Service
public class AsistenteRutinaService {
    private final EntrenamientoService entrenamiento;
    private final EvaluacionClienteService evaluaciones;
    private final CatalogoEjercicioService catalogo;
    private final JsonMapper json;
    public AsistenteRutinaService(EntrenamientoService e,EvaluacionClienteService v,CatalogoEjercicioService c,JsonMapper j) {
        entrenamiento=e;evaluaciones=v;catalogo=c;json=j;
    }
    public RutinaForm copiar(RutinaForm f) {
        return json.readValue(json.writeValueAsString(f),RutinaForm.class);
    }
    private String limpio(String s) { return s==null?"":s.trim(); }
    public Map<String,String> validarIdentidad(RutinaForm f) {
        Map<String,String> errores=new LinkedHashMap<>();
        if(limpio(f.getTitulo()).isEmpty())errores.put("titulo","Escribe el nombre de la rutina.");
        else if(f.getTitulo().length()>100)errores.put("titulo","Usa hasta 100 caracteres.");
        if(f.getObjetivo()!=null&&f.getObjetivo().length()>500)errores.put("objetivo","Usa hasta 500 caracteres.");
        return errores;
    }
    public Map<String,String> validarPrograma(Usuario actor,Long cliente,RutinaForm f) {
        Map<String,String> errores=new LinkedHashMap<>();
        if(f.getEvaluacionId()==null)errores.put("evaluacionId","Selecciona una evaluación.");
        else try { evaluaciones.autorizada(f.getEvaluacionId(),cliente,actor); }
        catch(IllegalArgumentException ex) { errores.put("evaluacionId","Selecciona una evaluación registrada."); }
        try { ProgramaBExperience.validar(f.getPrograma()); }
        catch(IllegalArgumentException ex) { errores.put("programa","Selecciona un programa B-Experience."); }
        return errores;
    }
    public Map<String,String> validarSesiones(RutinaForm f) {
        Map<String,String> errores=new LinkedHashMap<>();Set<String> nombres=new HashSet<>();
        if(f.getSesiones().isEmpty())errores.put("sesiones","Agrega al menos una sesión.");
        if(f.getSesiones().size()>50)errores.put("sesiones","El máximo es 50 sesiones.");
        for(int i=0;i<f.getSesiones().size();i++) {
            String n=limpio(f.getSesiones().get(i).getNombre());String key="sesiones["+i+"].nombre";
            if(n.isEmpty())errores.put(key,"Escribe el nombre de la sesión.");
            else if(n.length()>100)errores.put(key,"Usa hasta 100 caracteres.");
            else if(!nombres.add(com.ironhousegym.validation.DatosEntrenamiento.clave(n)))errores.put(key,"Usa un nombre diferente para esta sesión.");
        }
        return errores;
    }
    public Map<String,String> validarEjercicios(Usuario actor,SesionPlanForm sesion,boolean completa) {
        Map<String,String> errores=new LinkedHashMap<>();
        if(completa&&sesion.getEjercicios().isEmpty())errores.put("ejercicios","Agrega al menos un ejercicio.");
        Set<Long> ids=catalogo.buscar("",actor.getCorreo()).stream().map(EjercicioCatalogo::getId).collect(java.util.stream.Collectors.toSet());
        for(int i=0;i<sesion.getEjercicios().size();i++) {
            var x=sesion.getEjercicios().get(i);String p="ejercicios["+i+"].";
            if(!completa && ejercicioVacio(x))continue;
            if(x.getCatalogoId()==null||!ids.contains(x.getCatalogoId()))errores.put(p+"catalogoId","Selecciona un ejercicio del catálogo.");
            rango(errores,p+"series",x.getSeries(),1,50,"Ingresa de 1 a 50 series.");
            rango(errores,p+"repeticiones",x.getRepeticiones(),1,1000,"Ingresa de 1 a 1000 repeticiones.");
            rango(errores,p+"descansoSegundos",x.getDescansoSegundos(),0,1800,"Ingresa de 0 a 1800 segundos.");
            if(x.getInstrucciones()!=null&&x.getInstrucciones().length()>2000)errores.put(p+"instrucciones","Usa hasta 2000 caracteres.");
        }
        return errores;
    }
    private void rango(Map<String,String> errores,String campo,Integer valor,int min,int max,String mensaje) {
        if(valor==null||valor<min||valor>max)errores.put(campo,mensaje);
    }
    private boolean ejercicioVacio(EjercicioPlanForm ejercicio) {
        return ejercicio.getCatalogoId()==null && ejercicio.getSeries()==null
                && ejercicio.getRepeticiones()==null && ejercicio.getDescansoSegundos()==null
                && (ejercicio.getInstrucciones()==null || ejercicio.getInstrucciones().isBlank());
    }
    public record OrdenSesion(Integer indiceOriginal,String nombre) { }
    public void ordenar(RutinaForm f,PasoRutinaForm entrada) {
        var anteriores=f.getSesiones();List<SesionPlanForm> nuevas=new ArrayList<>();
        if(entrada.getSesionesJson()!=null&&!entrada.getSesionesJson().isBlank()) {
            if(entrada.getSesionesJson().length()>30000)throw new IllegalArgumentException("Revisa la organización de las sesiones.");
            OrdenSesion[] orden;
            try { orden=json.readerFor(OrdenSesion[].class)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .with(tools.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .without(tools.jackson.databind.DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                    .readValue(entrada.getSesionesJson()); }
            catch(Exception ex) { throw new IllegalArgumentException("No se pudo leer el orden de sesiones."); }
            if(orden==null||orden.length>50)throw new IllegalArgumentException("El máximo es 50 sesiones.");
            Set<Integer> usados=new HashSet<>();
            for(var fila:orden) {
                if(fila==null)throw new IllegalArgumentException("Revisa las sesiones.");
                Integer i=fila.indiceOriginal();
                if(i!=null&&(i<0||i>=anteriores.size()||!usados.add(i)))throw new IllegalArgumentException("Revisa el orden de las sesiones.");
                var s=i==null?new SesionPlanForm():anteriores.get(i);s.setNombre(fila.nombre());nuevas.add(s);
            }
        } else {
            if(entrada.getSesiones().size()>50)throw new IllegalArgumentException("El máximo es 50 sesiones.");
            for(int i=0;i<entrada.getSesiones().size();i++) {
                var s=i<anteriores.size()?anteriores.get(i):new SesionPlanForm();s.setNombre(entrada.getSesiones().get(i).getNombre());nuevas.add(s);
            }
        }
        f.setSesiones(nuevas);
    }
    public String huella(RutinaForm f) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(json.writeValueAsString(f).getBytes(StandardCharsets.UTF_8))); }
        catch(java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    /** Guardado y publicación atómicos: un fallo no deja un borrador parcial nuevo. */
    @Transactional
    public Rutina guardar(Usuario actor,Long cliente,RutinaForm datos,boolean publicar) {
        var copia=copiar(datos);copia.setPublicar(false);
        if(!publicar)for(var sesion:copia.getSesiones())
            sesion.getEjercicios().removeIf(this::ejercicioVacio);
        var r=entrenamiento.guardarRutina(actor,cliente,copia);
        if(publicar)entrenamiento.publicar(actor,r.getId());
        return r;
    }
}
