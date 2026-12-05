
package pe.bodegafrancisco.mantenimiento;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

class BackupServiceTest {

    @TempDir
    Path temporal;

    private BackupService servicio;
    private Path respaldos;

    @BeforeEach
    void configurar() {

        Path base = temporal.resolve("bodega_test");

        DriverManagerDataSource dataSource =
                new DriverManagerDataSource();

        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:file:" +
                base.toString().replace("\\", "/"));
        dataSource.setUsername("sa");
        dataSource.setPassword("");

        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        jdbc.execute("""
                CREATE TABLE producto (
                    id INT PRIMARY KEY,
                    nombre VARCHAR(100)
                )
                """);

        jdbc.update(
                "INSERT INTO producto VALUES (?, ?)",
                1, "Producto de prueba");

        respaldos = temporal.resolve("backups");

        servicio = new BackupService(
                jdbc, respaldos.toString(), 30);
    }

    @Test
    void debeGenerarRespaldoCorrectamente() throws Exception {

        Path archivo = servicio.generarRespaldo();

        assertTrue(Files.exists(archivo));
        assertTrue(Files.size(archivo) > 0);
        assertTrue(archivo.toString().endsWith(".zip"));

        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            assertTrue(zip.stream().anyMatch(
                    entrada -> entrada.getName()
                            .endsWith(".mv.db")));
        }
    }

    @Test
    void debeEliminarRespaldosAntiguos() throws Exception {

        Path archivo = servicio.generarRespaldo();

        Files.setLastModifiedTime(
                archivo,
                FileTime.from(Instant.now()
                        .minus(31, ChronoUnit.DAYS)));

        int eliminados = servicio.eliminarRespaldosAntiguos();

        assertEquals(1, eliminados);
        assertFalse(Files.exists(archivo));
    }

    @Test
    void debeConservarRespaldosRecientes() throws Exception {

        Path archivo = servicio.generarRespaldo();

        int eliminados = servicio.eliminarRespaldosAntiguos();

        assertEquals(0, eliminados);
        assertTrue(Files.exists(archivo));
    }

    @Test
    void noDebeEliminarArchivosAjenos() throws Exception {

        Files.createDirectories(respaldos);

        Path archivo = respaldos.resolve("documento.txt");

        Files.writeString(archivo, "Archivo de prueba");

        Files.setLastModifiedTime(
                archivo,
                FileTime.from(Instant.now()
                        .minus(40, ChronoUnit.DAYS)));

        assertEquals(0, servicio.eliminarRespaldosAntiguos());
        assertTrue(Files.exists(archivo));
    }
}
