package com.ironhousegym.controller;
import com.ironhousegym.validation.PoliticaPassword;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController
public class PoliticaPasswordController {
 public record Resultado(boolean valida,String mensaje){}
 @PostMapping("/seguridad/validar-password")
 public ResponseEntity<Resultado> validar(@RequestParam String password){
  String error=PoliticaPassword.error(password);
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Resultado(error==null,error==null?"La contraseña cumple los requisitos de seguridad":error));
 }
}
