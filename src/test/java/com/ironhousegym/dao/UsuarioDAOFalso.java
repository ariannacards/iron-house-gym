package com.ironhousegym.dao;
import com.ironhousegym.entity.Usuario;
import org.springframework.dao.DataAccessResourceFailureException;
import java.util.*;
public class UsuarioDAOFalso implements UsuarioDAO {
 private final Map<String,Usuario> usuarios=new HashMap<>();
 private boolean fallo;
 public void simularFallo(){fallo=true;}
 @Override public Optional<Usuario> findByCorreo(String correo){
  if(fallo)throw new DataAccessResourceFailureException("Fallo de almacenamiento simulado");
  return Optional.ofNullable(usuarios.get(correo));
 }
 @Override public Usuario save(Usuario usuario){usuarios.put(usuario.getCorreo(),usuario);return usuario;}
}
