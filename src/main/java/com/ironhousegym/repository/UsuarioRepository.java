
package com.ironhousegym.repository;
import java.util.List;
import com.ironhousegym.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, org.springframework.data.jpa.repository.JpaSpecificationExecutor<Usuario> {

    Optional<Usuario> findByCorreo(String correo);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from Usuario u where u.correo = :correo")
    Optional<Usuario> buscarParaAutenticacion(@org.springframework.data.repository.query.Param("correo") String correo);

    boolean existsByCorreo(String correo);

    boolean existsByDocumento(String documento);

    boolean existsByCodigo(String codigo);

    List<Usuario> findByNombreContainingIgnoreCaseOrCorreoContainingIgnoreCase(String nombre, String correo);
    Optional<Usuario> findByDocumentoIgnoreCase(String documento);
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from Usuario u where u.id=:id")
    Optional<Usuario> bloquearCliente(@org.springframework.data.repository.query.Param("id") Long id);
    @org.springframework.data.jpa.repository.Query(value="select nextval(pg_get_serial_sequence('public.usuarios','id'))",nativeQuery=true)
    Long siguienteNumeroCodigo();

}
