package br.com.digidatasistemas.starterPackage.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static br.com.digidatasistemas.starterPackage.constants.MessageConstants.*;

@Component
@ConditionalOnProperty(name = "admin.bootstrap.enabled", havingValue = "true")
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    private final Environment environment;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Serializa a verificação e a inclusão, inclusive entre servidores diferentes.
        db.execute("LOCK TABLE usuario IN SHARE ROW EXCLUSIVE MODE");
        if (Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS (SELECT 1 FROM usuario)", Boolean.class))) {
            return;
        }

        String cpf = environment.getProperty("ADMIN_CPF", "").strip();
        String nome = environment.getProperty("ADMIN_NOME", "Administrador").strip();
        String senha = environment.getProperty("ADMIN_SENHA", "");
        if (!cpf.matches("[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2}")
                || nome.isBlank() || nome.length() > 150 || senha.isBlank()
                || senha.length() < 8 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(MSG_ADMIN_CONFIG_INVALIDA);
        }
        int inserted = db.update("""
                INSERT INTO usuario (cpf, nome, senha, perfil_id, ativo)
                SELECT ?, ?, ?, id, true FROM perfil WHERE chave = 'ADMIN' AND ativo
                """, cpf.replaceAll("[.-]", ""), nome, encoder.encode(senha));
        if (inserted != 1) {
            throw new IllegalStateException(MSG_ADMIN_PERFIL_AUSENTE);
        }
    }
}
