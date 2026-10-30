package com.ironhousegym.service;
import com.ironhousegym.entity.Movimiento;
import com.ironhousegym.repository.MovimientoRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class MovimientoService {
 private final MovimientoRepository repository;
 public MovimientoService(MovimientoRepository repository){this.repository=repository;}
 @Transactional public void registrar(String accion,String detalle){
 var auth=SecurityContextHolder.getContext().getAuthentication();
 repository.save(new Movimiento(auth==null?"Sistema":auth.getName(),accion,detalle));
 }
}
