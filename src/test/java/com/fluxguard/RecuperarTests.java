package com.fluxguard;

import com.fluxguard.controller.RecuperarController;
import com.fluxguard.dto.ApiResponse;
import com.fluxguard.dto.ReenvioRequest;
import com.fluxguard.dto.RestablecerRequest;
import com.fluxguard.model.Usuario;
import com.fluxguard.repository.SesionRepository;
import com.fluxguard.repository.UsuarioRepository;
import com.fluxguard.service.CorreoService;
import com.fluxguard.service.LimiteSolicitudes;
import com.fluxguard.service.SesionService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestClientException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecuperarTests {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioRepository usuarioRepository;
    private SesionRepository sesionRepository;
    private CorreoService correoService;
    private RecuperarController recuperar;
    private HttpServletRequest http;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario("Ana", "Lopez", "ana@fluxguard.io", encoder.encode("Segura#123"));
        usuario.setId("u1");
        usuario.setVerificado(true);

        usuarioRepository = mock(UsuarioRepository.class);
        sesionRepository = mock(SesionRepository.class);
        correoService = mock(CorreoService.class);
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioRepository.findByCorreo("ana@fluxguard.io")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.findByTokenRestablecerHash(anyString())).thenAnswer(inv ->
                Optional.of(usuario).filter(u -> inv.getArgument(0).equals(u.getTokenRestablecerHash())));
        http = mock(HttpServletRequest.class);
        when(http.getRemoteAddr()).thenReturn("10.0.0.1");

        recuperar = new RecuperarController(usuarioRepository, encoder, correoService,
                new SesionService(sesionRepository, usuarioRepository), new LimiteSolicitudes(), "https://fluxguard.test/");
    }

    private ResponseEntity<ApiResponse<Void>> olvide(String correo) {
        ReenvioRequest request = new ReenvioRequest();
        request.setEmail(correo);
        return recuperar.olvide(request, http);
    }

    private ResponseEntity<ApiResponse<Void>> restablecer(String token, String contrasena) {
        RestablecerRequest request = new RestablecerRequest();
        request.setToken(token);
        request.setContrasena(contrasena);
        return recuperar.restablecer(request, http);
    }

    /** Pide el enlace y devuelve el token que viene en el correo. */
    private String tokenDelCorreo() {
        assertEquals(200, olvide(" Ana@FluxGuard.io ").getStatusCode().value());
        ArgumentCaptor<String> enlace = ArgumentCaptor.forClass(String.class);
        verify(correoService).enviarRestablecerContrasena(eq("ana@fluxguard.io"), eq("Ana"), enlace.capture(), eq(60));
        assertTrue(enlace.getValue().startsWith("https://fluxguard.test/restablecer.html?token="));
        return enlace.getValue().substring(enlace.getValue().indexOf("token=") + "token=".length());
    }

    @Test
    void conElEnlaceDelCorreoSeEligeUnaContrasenaNuevaYSeCierranLasSesiones() {
        String token = tokenDelCorreo();
        assertNotEquals(token, usuario.getTokenRestablecerHash());

        ResponseEntity<ApiResponse<Void>> r = restablecer(token, "Nueva#4567");

        assertEquals(200, r.getStatusCode().value());
        assertTrue(encoder.matches("Nueva#4567", usuario.getPasswordHash()));
        assertNull(usuario.getTokenRestablecerHash());
        verify(sesionRepository).deleteByUsuarioId("u1");
        // El enlace solo sirve una vez
        assertEquals(400, restablecer(token, "Otra#45678").getStatusCode().value());
        assertTrue(encoder.matches("Nueva#4567", usuario.getPasswordHash()));
    }

    @Test
    void responderLoMismoExistaONoLaCuenta() {
        ResponseEntity<ApiResponse<Void>> existe = olvide("ana@fluxguard.io");
        ResponseEntity<ApiResponse<Void>> noExiste = olvide("nadie@fluxguard.io");

        assertEquals(existe.getStatusCode(), noExiste.getStatusCode());
        assertEquals(existe.getBody().getMessage(), noExiste.getBody().getMessage());
        verify(correoService, times(1)).enviarRestablecerContrasena(any(), any(), any(), anyInt());
        assertEquals(400, olvide("no-es-correo").getStatusCode().value());
    }

    @Test
    void noMandaOtroCorreoSiSePidioHacePoco() {
        tokenDelCorreo();
        assertEquals(200, olvide("ana@fluxguard.io").getStatusCode().value());
        verify(correoService, times(1)).enviarRestablecerContrasena(any(), any(), any(), anyInt());
    }

    @Test
    void frenaAQuienPideMuchosEnlaces() {
        for (int i = 0; i < 10; i++) {
            olvide("persona" + i + "@fluxguard.io");
        }
        assertEquals(429, olvide("otra@fluxguard.io").getStatusCode().value());
    }

    @Test
    void elEnlaceVencidoOFalsoNoCambiaNada() {
        String token = tokenDelCorreo();
        String hash = usuario.getPasswordHash();

        assertEquals(400, restablecer("token-inventado", "Nueva#4567").getStatusCode().value());
        assertEquals(400, restablecer(token, "debil").getStatusCode().value());
        usuario.setRestablecerExpira(LocalDateTime.now().minusMinutes(1));
        assertEquals(400, restablecer(token, "Nueva#4567").getStatusCode().value());

        assertEquals(hash, usuario.getPasswordHash());
        verify(sesionRepository, never()).deleteByUsuarioId(any());
    }

    @Test
    void avisaSiNoSePudoMandarElCorreo() {
        doThrow(new RestClientException("caído")).when(correoService)
                .enviarRestablecerContrasena(any(), any(), any(), anyInt());

        assertEquals(502, olvide("ana@fluxguard.io").getStatusCode().value());
    }
}
