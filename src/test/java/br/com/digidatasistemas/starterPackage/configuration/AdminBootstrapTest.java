package br.com.digidatasistemas.starterPackage.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AdminBootstrapTest {
    private final JdbcTemplate db = mock(JdbcTemplate.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final MockEnvironment env = new MockEnvironment();
    private final AdminBootstrap runner = new AdminBootstrap(db, encoder, env);

    @Test
    void disabledByDefault() {
        new ApplicationContextRunner().withUserConfiguration(AdminBootstrap.class)
                .run(ctx -> assertThat(ctx).doesNotHaveBean(AdminBootstrap.class));
    }

    @Test
    void existingUsersSkipEvenInvalidConfiguration() {
        when(db.queryForObject(anyString(), eq(Boolean.class))).thenReturn(true);
        runner.run(null);
        var order = inOrder(db);
        order.verify(db).execute(startsWith("LOCK TABLE usuario"));
        order.verify(db).queryForObject(anyString(), eq(Boolean.class));
        verifyNoMoreInteractions(db, encoder);
    }

    @Test
    void insertsOnlyEncodedPasswordAndRequiresActiveProfile() {
        String password = java.util.UUID.randomUUID().toString();
        env.setProperty("ADMIN_CPF", "123.456.789-01");
        env.setProperty("ADMIN_SENHA", password);
        when(encoder.encode(password)).thenReturn("hash");
        when(db.update(contains("chave = 'ADMIN' AND ativo"), eq("12345678901"),
                eq("Administrador"), eq("hash"))).thenReturn(1, 0);
        runner.run(null);
        assertThrows(IllegalStateException.class, () -> runner.run(null));
    }

    @ParameterizedTest
    @CsvSource({"123,Teste,8", "12345678901,Teste,3", "12345678901,Teste,37",
            "12345678901,' ',8", "12345678901,Teste,0"})
    void rejectsInvalidConfiguration(String cpf, String name, int length) {
        env.setProperty("ADMIN_CPF", cpf);
        env.setProperty("ADMIN_NOME", name);
        env.setProperty("ADMIN_SENHA", "á".repeat(length));
        assertThrows(IllegalStateException.class, () -> runner.run(null));
        verifyNoInteractions(encoder);
    }
}
