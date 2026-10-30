package com.ironhousegym.repository;
import com.ironhousegym.entity.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MovimientoRepository extends JpaRepository<Movimiento,Long>{
 List<Movimiento> findTop100ByOrderByIdDesc();
}
