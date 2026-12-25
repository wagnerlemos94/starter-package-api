package br.com.digidatasistemas.starterPackage.service.implement;

import br.com.digidatasistemas.starterPackage.controller.dto.request.LoginRequest;
import br.com.digidatasistemas.starterPackage.controller.dto.response.LoginResponse;
import br.com.digidatasistemas.starterPackage.exception.BusinessException;
import br.com.digidatasistemas.starterPackage.exception.UnauthorizedException;
import br.com.digidatasistemas.starterPackage.model.Usuario;
import br.com.digidatasistemas.starterPackage.model.Session;
import br.com.digidatasistemas.starterPackage.service.IAuthService;
import br.com.digidatasistemas.starterPackage.service.IJwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import java.util.*;
import java.security.SecureRandom;
import java.time.Duration;
import lombok.SneakyThrows;
import org.springframework.transaction.annotation.Transactional;
import br.com.digidatasistemas.starterPackage.repository.SessionRepository;
import br.com.digidatasistemas.starterPackage.controller.dto.response.SessionResponse;

import static br.com.digidatasistemas.starterPackage.constants.MessageConstants.*;

@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {

    private final AuthenticationManager authenticationManager;
    private final IJwtService jwtService;

    private final SessionRepository sessions;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Transactional
    public LoginResponse login(LoginRequest request) {

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.cpf(),
                            request.password()
                    )
            );
        } catch (DisabledException e) {
            throw new UnauthorizedException(MSG_USUARIO_INATIVO);
        } catch (AuthenticationException e) {
            throw new UnauthorizedException(MSG_USUARIO_OU_SENHA_INVALIDOS);
        }

        Usuario usuario = (Usuario) authentication.getPrincipal();

        Map<String, List<String>> resources = new HashMap<>();

        if(!usuario.getPerfil().getAtivo()){
            throw new BusinessException(MSG_PERFIL_INATIVO);
        }

        usuario.getPerfil().getPerfilRecursos().forEach(profileResource -> {
            String name = profileResource.getRecurso().getChave();
            if(profileResource.getRecurso().getAtivo()){
                List<String> permissions = new ArrayList<>();
                profileResource.getPermissoes().forEach(permission -> {
                    if(permission.getAtivo()){
                        permissions.add(permission.getChave());
                    }
                });
                resources.put(name, permissions);
            }
        });

        SessionResponse session = issue(usuario, null);
        return new LoginResponse(
                session.token(),
                session.expiresInToken(),
                usuario.getNome(),
                usuario.getCpf(),
                resources,
                session.refreshToken()
        );
    }

    @SneakyThrows(java.security.NoSuchAlgorithmException.class)
    private String hash(String token) {
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Transactional
    public SessionResponse refresh(String refreshToken) {
        return issue(null, hash(refreshToken));
    }

    private SessionResponse issue(Usuario usuario, String previous) {
        UUID id = UUID.randomUUID();
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        long now = System.currentTimeMillis();
        long expiry = now + Duration.ofDays(30).toMillis();
        String cpf;
        if (previous == null) {
            sessions.deleteExpired(now);
            sessions.save(new Session(id, hash(token), usuario, expiry));
            cpf = usuario.getCpf();
            if (!sessions.active(id, cpf, now)) throw new UnauthorizedException(MSG_TOKEN_INVALIDO);
        } else {
            if (sessions.rotate(previous, id, hash(token), now) != 1) {
                throw new UnauthorizedException(MSG_TOKEN_INVALIDO);
            }
            var account = sessions.findActiveAccount(id)
                    .orElseThrow(() -> new UnauthorizedException(MSG_TOKEN_INVALIDO));
            cpf = account.getCpf();
            expiry = account.getExpiry();
        }
        long ttl = Math.min(jwtService.getExpirationMillis(), expiry - now);
        return new SessionResponse(jwtService.generateSessionToken(cpf, id, ttl), ttl, cpf, token);
    }

    @Transactional
    public void logout(String refreshToken) {
        sessions.revoke(hash(refreshToken));
    }
}
