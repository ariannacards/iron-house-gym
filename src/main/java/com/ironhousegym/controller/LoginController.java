package com.ironhousegym.controller;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpSession;
@Controller
public class LoginController {
 @GetMapping("/login")
 public String mostrarLogin(Model model,HttpSession session){
  Object error=session.getAttribute("errorFormularioLogin");
  if(error instanceof String){model.addAttribute("errorFormularioLogin",error);session.removeAttribute("errorFormularioLogin");}
  return "login";
 }
}
