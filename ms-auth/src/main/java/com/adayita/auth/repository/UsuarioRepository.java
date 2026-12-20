package com.adayita.auth.repository;

import com.adayita.auth.model.Rol;
import com.adayita.auth.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from Usuario u order by u.id")
    List<Usuario> bloquearUsuarios();

    long countByRolAndActivoTrue(Rol rol);

    Optional<Usuario> findOptionalByEmailIgnoreCase(String email);

    Usuario findByUsername(String username);

    Optional<Usuario> findOptionalByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findAllByActivoTrueOrderByIdAsc();

    List<Usuario> findAllByActivoFalseOrderByIdAsc();
}