package com.appgastos.backend.config;

import com.appgastos.backend.repositories.PersonaRepository;
import com.appgastos.backend.services.AvisosService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final PersonaRepository personaRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            Long personaId = jwtService.validateAndGetPersonaId(token);
            if (personaId != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                personaRepository.findConHogarById(personaId).ifPresent(persona -> {
                    var auth = new UsernamePasswordAuthenticationToken(
                            persona, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
                    SecurityContextHolder.getContext().setAuthentication(auth);

                    // Una escritura por dia y persona; de aca sale el aviso de inactividad.
                    LocalDate hoy = LocalDate.now(AvisosService.ZONA);
                    if (!hoy.equals(persona.getUltimoIngreso())) {
                        personaRepository.anotarIngreso(personaId, hoy);
                    }
                });
            }
        }
        chain.doFilter(request, response);
    }
}
