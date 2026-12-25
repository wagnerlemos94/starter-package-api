package br.com.digidatasistemas.starterPackage.integration;

import br.com.digidatasistemas.starterPackage.controller.dto.request.LoginRequest;
import br.com.digidatasistemas.starterPackage.exception.UnauthorizedException;
import br.com.digidatasistemas.starterPackage.model.Perfil;
import br.com.digidatasistemas.starterPackage.model.Usuario;
import br.com.digidatasistemas.starterPackage.repository.PerfilRepository;
import br.com.digidatasistemas.starterPackage.repository.UsuarioRepository;
import br.com.digidatasistemas.starterPackage.service.implement.AuthService;
import br.com.digidatasistemas.starterPackage.service.implement.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:session_tests;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS starter_package",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=none"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({AuthService.class, JwtService.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SessionTest {
    @Autowired private AuthService service;
    @Autowired private JwtService jwt;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PerfilRepository perfis;
    @MockitoBean private AuthenticationManager auth;
    private Usuario user;

    @BeforeEach
    void setup() {
        Perfil perfil = perfis.findAll().stream().filter(p -> "ADMIN".equals(p.getChave())).findFirst().orElseThrow();
        user = usuarios.save(Usuario.builder().cpf("0000000000" + usuarios.count())
                .nome("Teste").senha("hash").perfil(perfil).build());
        // O provedor real entrega as permissões inicializadas.
        perfil.setPerfilRecursos(java.util.List.of());
        when(auth.authenticate(any())).thenReturn(new UsernamePasswordAuthenticationToken(user, null));
    }

    @Test
    void rotatesOnceAndRevokesAccessOnLogout() {
        var first = service.login(new LoginRequest(user.getCpf(), "teste"));
        assertTrue(jwt.isTokenValid(first.token(), user));
        var second = service.refresh(first.refreshToken());
        assertFalse(jwt.isTokenValid(first.token(), user));
        assertTrue(jwt.isTokenValid(second.token(), user));
        assertThrows(UnauthorizedException.class, () -> service.refresh(first.refreshToken()));
        service.logout(second.refreshToken());
        service.logout(second.refreshToken());
        assertFalse(jwt.isTokenValid(second.token(), user));
        assertThrows(UnauthorizedException.class, () -> service.refresh(second.refreshToken()));
        assertTrue(jwt.isTokenValid(jwt.generateToken(user), user));
    }

    @Test
    void onlyOneConcurrentRefreshSucceeds() throws Exception {
        var first = service.login(new LoginRequest(user.getCpf(), "teste"));
        var start = new CyclicBarrier(2);
        Callable<String> refresh = () -> {
            start.await(10, TimeUnit.SECONDS);
            try {
                return service.refresh(first.refreshToken()).token();
            } catch (UnauthorizedException rejected) {
                return null;
            }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(refresh);
            var b = pool.submit(refresh);
            String left = a.get(20, TimeUnit.SECONDS);
            String right = b.get(20, TimeUnit.SECONDS);
            assertNotEquals(left == null, right == null);
            assertTrue(jwt.isTokenValid(left != null ? left : right, user));
            assertFalse(jwt.isTokenValid(first.token(), user));
        }
    }

    @Test
    void inactiveAccountCannotRefreshOrUseSession() {
        var first = service.login(new LoginRequest(user.getCpf(), "teste"));
        user.setAtivo(false);
        usuarios.save(user);
        assertThrows(UnauthorizedException.class, () -> service.refresh(first.refreshToken()));
        assertFalse(jwt.isTokenValid(first.token(), user));
    }
}
