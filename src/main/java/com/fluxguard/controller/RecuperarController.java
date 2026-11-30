package com.fluxguard.controller;

import com.fluxguard.dto.ApiResponse;
import com.fluxguard.dto.ReenvioRequest;
import com.fluxguard.dto.RestablecerRequest;
import com.fluxguard.model.Usuario;
import com.fluxguard.repository.UsuarioRepository;
import com.fluxguard.service.Contrasenas;
import com.fluxguard.service.CorreoService;
import com.fluxguard.service.LimiteSolicitudes;
import com.fluxguard.service.SesionService;
import com.fluxguard.service.Tokens;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * "Olvidé mi contraseña": se pide un enlace con el correo y en restablecer.html se elige la contraseña nueva.
 * La respuesta al pedir el enlace es la misma exista o no la cuenta, para no revelar qué correos están registrados.
 * El enlace vence en una hora, sirve una sola vez y, al usarlo, se cierran todas las sesiones abiertas.
 */
@RestController
@RequestMapping("/api/auth")
public class RecuperarController {

    private static final Logger log = LoggerFactory.getLogger(RecuperarController.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    static final int MINUTOS_VIGENCIA = 60;
    private static final Duration ESPERA_REENVIO = Duration.ofSeconds(60);
    private static final String ENVIADO =
            "Si hay una cuenta con ese correo, te enviamos un enlace para cambiar tu contraseña. Revisa tu bandeja de entrada (y la carpeta de spam).";
    private static final String ENLACE_INVALIDO = "El enlace no es válido o ya se usó. Pide uno nuevo en \"Olvidé mi contraseña\".";
    private static final String MUCHOS_INTENTOS = "Hiciste muchas solicitudes. Espera un rato y vuelve a intentarlo.";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final CorreoService correoService;
    private final SesionService sesionService;
    private final LimiteSolicitudes limite;
    private final String appBaseUrl;

    public RecuperarController(UsuarioRepository usuarioRepository,
                               PasswordEncoder passwordEncoder,
                               CorreoService correoService,
                               SesionService sesionService,
                               LimiteSolicitudes limite,
                               @Value("${app.base-url:${APP_BASE_URL:http://localhost:8080}}") String appBaseUrl) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.correoService = correoService;
        this.sesionService = sesionService;
        this.limite = limite;
        this.appBaseUrl = appBaseUrl.trim().replaceAll("/+$", "");
    }

    @PostMapping("/olvide")
    public ResponseEntity<ApiResponse<Void>> olvide(@RequestBody ReenvioRequest request, HttpServletRequest http) {
        String email = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";
        if (email.isEmpty() || email.length() > 150 || !EMAIL_PATTERN.matcher(email).matches()) {
            return error(HttpStatus.BAD_REQUEST, "Escribe un correo electrónico válido.");
        }
        // Por IP frena a quien pruebe muchos correos; por correo, a quien quiera llenarle la bandeja a alguien
        if (!limite.permitir("olvide:" + ip(http), 10, Duration.ofHours(1))
                || !limite.permitir("olvide-correo:" + email, 5, Duration.ofHours(1))) {
            return error(HttpStatus.TOO_MANY_REQUESTS, MUCHOS_INTENTOS);
        }

        Optional<Usuario> optionalUsuario = usuarioRepository.findByCorreo(email);
        if (optionalUsuario.isEmpty() || enviadoHacePoco(optionalUsuario.get())) {
            return ResponseEntity.ok(ApiResponse.ok(ENVIADO));
        }

        Usuario usuario = optionalUsuario.get();
        String token = Tokens.nuevo();
        LocalDateTime ahora = LocalDateTime.now();
        usuario.setTokenRestablecerHash(Tokens.sha256(token));
        usuario.setRestablecerExpira(ahora.plusMinutes(MINUTOS_VIGENCIA));
        usuario.setRestablecerEnviadoEn(ahora);
        usuarioRepository.save(usuario);
        try {
            correoService.enviarRestablecerContrasena(usuario.getCorreo(), usuario.getNombre(),
                    appBaseUrl + "/restablecer.html?token=" + token, MINUTOS_VIGENCIA);
        } catch (RestClientException e) {
            log.warn("No se pudo enviar el enlace para cambiar la contraseña: {}", e.getMessage());
            return error(HttpStatus.BAD_GATEWAY, "No pudimos enviar el correo. Intenta de nuevo en unos momentos.");
        }
        return ResponseEntity.ok(ApiResponse.ok(ENVIADO));
    }

    @PostMapping("/restablecer")
    public ResponseEntity<ApiResponse<Void>> restablecer(@RequestBody RestablecerRequest request, HttpServletRequest http) {
        if (!limite.permitir("restablecer:" + ip(http), 10, Duration.ofMinutes(15))) {
            return error(HttpStatus.TOO_MANY_REQUESTS, MUCHOS_INTENTOS);
        }
        String token = request.getToken() != null ? request.getToken().trim() : "";
        String contrasena = request.getContrasena() != null ? request.getContrasena() : "";
        if (token.isEmpty() || token.length() > 100) {
            return error(HttpStatus.BAD_REQUEST, ENLACE_INVALIDO);
        }

        Optional<Usuario> optionalUsuario = usuarioRepository.findByTokenRestablecerHash(Tokens.sha256(token));
        if (optionalUsuario.isEmpty()) {
            return error(HttpStatus.BAD_REQUEST, ENLACE_INVALIDO);
        }
        Usuario usuario = optionalUsuario.get();
        if (usuario.getRestablecerExpira() == null || LocalDateTime.now().isAfter(usuario.getRestablecerExpira())) {
            return error(HttpStatus.BAD_REQUEST, "El enlace venció. Pide uno nuevo en \"Olvidé mi contraseña\".");
        }
        if (!Contrasenas.esSegura(contrasena)) {
            return error(HttpStatus.BAD_REQUEST, Contrasenas.REGLA);
        }

        usuario.setPasswordHash(passwordEncoder.encode(contrasena));
        usuario.setTokenRestablecerHash(null);
        usuario.setRestablecerExpira(null);
        // Abrir el enlace demuestra que el correo es suyo, igual que el de verificación
        usuario.setVerificado(true);
        usuarioRepository.save(usuario);
        // Quien tuviera la sesión abierta con la contraseña anterior ya no podrá seguir
        sesionService.cerrarTodas(usuario);
        return ResponseEntity.ok(ApiResponse.ok("Listo, cambiamos tu contraseña. Ya puedes iniciar sesión con la nueva."));
    }

    private static boolean enviadoHacePoco(Usuario usuario) {
        return usuario.getRestablecerEnviadoEn() != null
                && Duration.between(usuario.getRestablecerEnviadoEn(), LocalDateTime.now()).compareTo(ESPERA_REENVIO) < 0;
    }

    /** IP real del cliente. En Render la app está detrás de un proxy que la manda en X-Forwarded-For. */
    private static String ip(HttpServletRequest http) {
        String reenviada = http.getHeader("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            return reenviada.split(",")[0].trim();
        }
        return http.getRemoteAddr();
    }

    private static ResponseEntity<ApiResponse<Void>> error(HttpStatus estado, String mensaje) {
        return ResponseEntity.status(estado).body(ApiResponse.error(mensaje));
    }
}
