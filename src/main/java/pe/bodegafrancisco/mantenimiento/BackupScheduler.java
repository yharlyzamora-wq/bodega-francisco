
package pe.bodegafrancisco.mantenimiento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BackupScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(BackupScheduler.class);

    private final BackupService backupService;

    public BackupScheduler(BackupService backupService) {
        this.backupService = backupService;
    }

    @Scheduled(
        cron = "${bodega.backup.cron:0 0 */4 * * *}",
        zone = "${bodega.backup.zone:America/Lima}"
    )
    public void ejecutarMantenimiento() {

        log.info("Iniciando mantenimiento programado");

        try {
            backupService.generarRespaldo();
            backupService.eliminarRespaldosAntiguos();

            log.info("Mantenimiento finalizado correctamente");

        } catch (Exception e) {
            log.error("Error durante el mantenimiento programado", e);
        }
    }
}
