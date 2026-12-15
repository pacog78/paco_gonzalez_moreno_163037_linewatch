package paco.gonzalez.linewatch;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import paco.gonzalez.linewatch.calidad.ControlCalidadService;
import paco.gonzalez.linewatch.carga.CargadorEstacionesService;
import paco.gonzalez.linewatch.coordinacion.CoordinadorLineaService;
import paco.gonzalez.linewatch.estaciones.EstacionTrabajoTask;

import paco.gonzalez.linewatch.modelo.Modelo.*;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@SpringBootApplication
public class LineWatchApplication implements CommandLineRunner {
	
	private final CargadorEstacionesService cargadorService;
	private final ControlCalidadService controlCalidadService;
	private final ExecutorService executorService;

	@Value("${linewatch.turno.totalRondas}") 
	private int totalRondas;	

	// Inyección de dependencias por constructor garantizada por Spring Boot 
	
	public LineWatchApplication(CargadorEstacionesService cargadorService, ControlCalidadService controlCalidadService, ExecutorService executorService) {
		this.cargadorService = cargadorService;
		this.controlCalidadService = controlCalidadService;
		this.executorService = executorService;
	}
	
	public static void main(String[] args) {
		new SpringApplicationBuilder(LineWatchApplication.class)
		.web(WebApplicationType.NONE)
		.run(args); 
	}
	

	@Override 
	public void run(String... args) throws Exception {
		
		System.out.println("====================================================");
		System.out.println(" INICIANDO SISTEMA DE LÍNEA DE PRODUCCIÓN LINEWATCH");
		System.out.println("====================================================\n");
		
		List<ConfiguracionEstacion> estaciones = cargadorService.cargarEstaciones();
		int numEstaciones = estaciones.size();

		CountDownLatch latchPuestaAPunto = new CountDownLatch(numEstaciones);
		CoordinadorLineaService coordinador = new CoordinadorLineaService();
		
		for (ConfiguracionEstacion config : estaciones) {
			coordinador.getPhaser().register();
			EstacionTrabajoTask task = new EstacionTrabajoTask( config, latchPuestaAPunto, coordinador, controlCalidadService, totalRondas); executorService.submit(task); 
		}
		
		for (int ronda = 0; ronda < totalRondas; ronda++) {
			coordinador.getPhaser().arriveAndAwaitAdvance(); 
		}
		
		System.out.println("\n====================================================");
		System.out.println(" RESUMEN FINAL DEL TURNO DE PRODUCCIÓN");
		System.out.println("====================================================");
		
		executorService.shutdown();
		if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
			executorService.shutdownNow();
		}
		
		System.out.println("\nHistórico Acumulado por Estación:");
		
		for (ConfiguracionEstacion est : estaciones) {
			HistorialEstacion h = coordinador.getHistorialEstacion(est.nombre());
			System.out.printf(" - %-16s | Mediciones: %2d | Media: %6.2f | Desv: %5.2f | Defectos: %d%n", h.estacion(), h.numMediciones(), h.mediaAcumulada(), h.desviacionAcumulada(), h.totalDefectos());
			}
		
		System.out.printf("%nNotificaciones Calidad: Entregadas = %d | No Entregadas (Timeout) = %d%n", controlCalidadService.getEntregadas(), controlCalidadService.getNoEntregadas());
		System.out.println("Línea de producción finalizada correctamente.");
	}	
}
