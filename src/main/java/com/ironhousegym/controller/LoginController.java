package com.ironhousegym.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpSession;
@Controller
public class LoginController {
 private final com.ironhousegym.service.PausaLoginService pausas;
 public LoginController(com.ironhousegym.service.PausaLoginService pausas){this.pausas=pausas;}
 @GetMapping("/login")
 public String mostrarLogin(Model model,HttpSession session,jakarta.servlet.http.HttpServletResponse response){
  response.setHeader("Cache-Control","no-store");
  long segundos=pausas.restantes(session);model.addAttribute("pausaSegundos",segundos);
  model.addAttribute("pausaTexto",String.format(java.util.Locale.ROOT,"%02d:%02d",segundos/60,segundos%60));
  model.addAttribute("minutosBloqueo",com.ironhousegym.service.IntentosAccesoService.MINUTOS_BLOQUEO);
  Object error=session.getAttribute("errorFormularioLogin");
  if(error instanceof String){model.addAttribute("errorFormularioLogin",error);session.removeAttribute("errorFormularioLogin");}
  return "login";
 }
 @GetMapping("/login/espera") @org.springframework.web.bind.annotation.ResponseBody
 public java.util.Map<String,Long> espera(jakarta.servlet.http.HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response){
  response.setHeader("Cache-Control","no-store");
  return java.util.Map.of("segundosRestantes",pausas.restantes(request.getSession(false)));
 }
}
