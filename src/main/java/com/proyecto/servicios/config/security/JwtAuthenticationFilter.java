package com.proyecto.servicios.config.security;

import com.proyecto.servicios.service.SesionService;
import com.proyecto.servicios.util.HashUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Extrae el JWT, verifica su firma y consulta a {@link SesionService} si la sesión sigue activa.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String SESION_REVOCADA = "SESION_REVOCADA_O_EXPIRADA";

    private static final String CUERPO_SESION_REVOCADA =
            "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"" + SESION_REVOCADA + "\"}";

    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;
    private final SesionService sesionService;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider,
                                   UserDetailsService userDetailsService,
                                   SesionService sesionService) {
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
        this.sesionService = sesionService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = getJwtFromRequest(request);

        if (StringUtils.hasText(token)) {
            Optional<Claims> claims = tokenProvider.parseClaims(token)
                    .filter(tokenProvider::esTokenDeAcceso);

            if (claims.isPresent()) {
                if (!sesionService.validarSesion(HashUtil.sha256Hex(token))) {
                    responderSesionRevocada(response);
                    return;
                }
                autenticar(request, claims.get().getSubject());
            }
        }

        filterChain.doFilter(request, response);
    }

    private void autenticar(HttpServletRequest request, String username) {
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
        if (userDetails != null && userDetails.isEnabled()) {
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
    }

    private void responderSesionRevocada(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(CUERPO_SESION_REVOCADA);
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
