package com.simanPrueba.fullstack_bakend.servicio;


import com.simanPrueba.fullstack_bakend.entidad.Usuario;
import com.simanPrueba.fullstack_bakend.repositorio.UsuarioRepositorio;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UsuarioServicio implements UserDetailsService {

    private final UsuarioRepositorio usuarioRepositorio;
    @Autowired
    public UsuarioServicio(UsuarioRepositorio usuarioRepositorio) {
        this.usuarioRepositorio = usuarioRepositorio;
    }
    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepositorio.findByCorreo(correo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado con correo: " + correo));

        // Construir authorities: mantener ROLE_<ROL> y añadir permisos por rol
        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        for (var rol : usuario.getRoles()) {
            String roleName = rol.getNombre();
            authorities.add(new SimpleGrantedAuthority("ROLE_" + roleName));

            // Mapeo simple de permisos por rol
            String rn = roleName == null ? "" : roleName.toUpperCase();
            switch (rn) {
                case "ADMIN":
                    authorities.add(new SimpleGrantedAuthority("INVENTARIO_OPERAR"));
                    authorities.add(new SimpleGrantedAuthority("INVENTARIO_CONSULTAR"));
                    break;
                case "OPERADOR":
                    authorities.add(new SimpleGrantedAuthority("INVENTARIO_OPERAR"));
                    authorities.add(new SimpleGrantedAuthority("INVENTARIO_CONSULTAR"));
                    break;
                // agregar más mapeos según sea necesario
                default:
                    break;
            }
        }

        return org.springframework.security.core.userdetails.User
                .builder()
                .username(usuario.getCorreo())
                .password(usuario.getContrasenia())
                .authorities(authorities)
                .accountLocked(false)
                .disabled(!usuario.getActivo())
                .build();
    }
}
