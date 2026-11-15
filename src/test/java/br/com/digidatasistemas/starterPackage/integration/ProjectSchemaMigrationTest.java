package br.com.digidatasistemas.starterPackage.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectSchemaMigrationTest {

    @Test
    void deveCriarSchemasIndependentesComDadosEHistoricoForaDePublic() throws Exception {
        String url = "jdbc:h2:mem:schemas-projeto;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        for (String schema : new String[]{"starter_package", "outro_projeto"}) {
            var flyway = Flyway.configure()
                    .dataSource(url, "sa", "")
                    .locations("classpath:db/project-migration")
                    .schemas(schema)
                    .defaultSchema(schema)
                    .createSchemas(true)
                    .load();
            assertEquals(1, flyway.migrate().migrationsExecuted);
            assertEquals(0, flyway.migrate().migrationsExecuted);
            flyway.validate();

            try (var connection = DriverManager.getConnection(url, "sa", "");
                 var statement = connection.createStatement()) {
                try (var result = statement.executeQuery("SELECT COUNT(*) FROM " + schema + ".recurso")) {
                    assertTrue(result.next());
                    assertEquals(5, result.getInt(1));
                }
                try (var result = statement.executeQuery("SELECT nome, senha, perfil_id, ativo FROM " + schema + ".usuario")) {
                    assertFalse(result.next());
                }
                try (var result = statement.executeQuery("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = 'public'")) {
                    assertTrue(result.next());
                    assertEquals(0, result.getInt(1));
                }
            }
        }
    }
}
