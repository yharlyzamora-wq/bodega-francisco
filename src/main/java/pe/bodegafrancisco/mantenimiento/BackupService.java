
package pe.bodegafrancisco.mantenimiento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class BackupService {

    private static final Logger log =
            LoggerFactory.getLogger(BackupService.class);

    private final JdbcTemplate jdbcTemplate;
    private final Path directorio;
    private final int diasRetencion;

    public BackupService(
            JdbcTemplate jdbcTemplate,
            @Value("${bodega.backup.directory:./backups}")
            String directorio,
            @Value("${bodega.backup.retention-days:30}")
            int diasRetencion) {

        this.jdbcTemplate = jdbcTemplate;
        this.directorio = Path.of(directorio)
                .toAbsolutePath().normalize();
        this.diasRetencion = diasRetencion;

        if (diasRetencion < 1) {
            throw new IllegalArgumentException(
                    "La retención debe ser mayor a cero");
        }
    }

    public synchronized Path generarRespaldo() throws IOException {

        Files.createDirectories(directorio);

        String fecha = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"));

        String identificador = UUID.randomUUID()
                .toString().substring(0, 8);

        Path archivo = directorio.resolve(
                "backup_" + fecha + "_" + identificador + ".zip");

        Path temporal = directorio.resolve(
                archivo.getFileName() + ".tmp");

        String ruta = temporal.toString()
                .replace("\\", "/")
                .replace("'", "''");

        log.info("Iniciando respaldo de la base de datos H2");

        try {
            jdbcTemplate.execute("BACKUP TO '" + ruta + "'");

            if (!Files.exists(temporal)
                    || Files.size(temporal) == 0) {
                throw new IOException("El respaldo está vacío");
            }

            Files.move(temporal, archivo);

            log.info("Respaldo generado correctamente: {}",
                    archivo.getFileName());

            log.info("Tamaño del respaldo: {} bytes",
                    Files.size(archivo));

            return archivo;

        } catch (IOException | RuntimeException e) {
            log.error("Error al generar el respaldo", e);
            throw e;
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    public synchronized int eliminarRespaldosAntiguos()
            throws IOException {

        if (!Files.isDirectory(directorio)) {
            return 0;
        }

        Instant limite = Instant.now()
                .minus(diasRetencion, ChronoUnit.DAYS);

        int eliminados = 0;

        try (var archivos = Files.list(directorio)) {

            for (Path archivo : archivos.toList()) {

                String nombre = archivo.getFileName().toString();

                if (Files.isRegularFile(
                        archivo, java.nio.file.LinkOption.NOFOLLOW_LINKS)
                        && nombre.matches(
                        "backup_\\d{4}-\\d{2}-\\d{2}_\\d{6}_[a-f0-9]{8}\\.zip")
                        && Files.getLastModifiedTime(archivo)
                        .toInstant().isBefore(limite)) {

                    Files.delete(archivo);
                    eliminados++;

                    log.info("Respaldo antiguo eliminado: {}", nombre);
                }
            }
        }

        log.info("Limpieza finalizada. Archivos eliminados: {}",
                eliminados);

        return eliminados;
    }
}
