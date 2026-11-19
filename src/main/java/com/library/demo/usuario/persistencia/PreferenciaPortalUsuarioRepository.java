package com.library.demo.usuario.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import com.library.demo.usuario.dominio.PreferenciaPortalUsuario;

public interface PreferenciaPortalUsuarioRepository extends JpaRepository<PreferenciaPortalUsuario, Long> { }
