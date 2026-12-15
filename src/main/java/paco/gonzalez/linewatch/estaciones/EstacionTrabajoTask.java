package paco.gonzalez.linewatch.estaciones;

import paco.gonzalez.linewatch.calidad.ControlCalidadService;
import paco.gonzalez.linewatch.coordinacion.CoordinadorLineaService;

import paco.gonzalez.linewatch.modelo.Modelo.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

public class EstacionTrabajoTask implements Runnable {
	
	private final ConfiguracionEstacion config;
	private final CountDownLatch latchPuestaAPunto;
	private final CoordinadorLineaService coordinador;
	private final ControlCalidadService controlCalidad;
	private final int totalRondasTurno;

	public EstacionTrabajoTask (ConfiguracionEstacion config, CountDownLatch latchPuestaAPunto, CoordinadorLineaService coordinador, ControlCalidadService controlCalidad, int totalRondasTurno) {
		this.config = config;
		this.latchPuestaAPunto = latchPuestaAPunto;
		this.coordinador = coordinador;
		this.controlCalidad = controlCalidad;
		this.totalRondasTurno = totalRondasTurno; 
	}
	
	@Override 
	public void run() {
		try {

			System.out.printf("[%s] Iniciando puesta a punto...%n", config.nombre());
			Thread.sleep(ThreadLocalRandom.current().nextInt(200, 500));
			latchPuestaAPunto.countDown();
			latchPuestaAPunto.await();

			
			for (int ronda = 0; ronda < totalRondasTurno; ronda++) {

				if (ronda > 0 && ThreadLocalRandom.current().nextDouble() < 0.15) { 
					System.out.printf(" [PARADA TÉCNICA] Estación '%s' entra en mantenimiento.%n", config.nombre());
					
					coordinador.getPhaser().arriveAndDeregister();
					int rondasInactiva = ThreadLocalRandom.current().nextInt(1, 3);
					Thread.sleep(rondasInactiva * 300L);

					coordinador.getPhaser().register();
					System.out.printf(" [REINCORPORACIÓN] Estación '%s' vuelve a estar activa.%n", config.nombre());
					continue;
				}

				Thread.sleep(ThreadLocalRandom.current().nextInt(100, 300));
				double puntoMedio = (config.valorMin() + config.valorMax()) / 2.0;
				double variacionGaussiana = ThreadLocalRandom.current().nextGaussian() * (config.valorMax() - config.valorMin()) / 4.0;
				double valorLeido = puntoMedio + variacionGaussiana;
						
				HistorialEstacion historial = coordinador.getHistorialEstacion(config.nombre());
				boolean fueraDeRango = valorLeido < config.valorMin() || valorLeido > config.valorMax();
				boolean superaSigma = false; 
				
				if (historial.numMediciones() > 2 && historial.desviacionAcumulada() > 0) { 
					double desviacion = Math.abs(valorLeido - historial.mediaAcumulada()) / historial.desviacionAcumulada(); 
					superaSigma = desviacion > config.umbralSigma(); 
				}
				
				boolean defectuosa = fueraDeRango || superaSigma;
				MedicionRonda medicion = new MedicionRonda(config.nombre(), ronda, valorLeido, defectuosa);
				coordinador.registrarMedicion(medicion);
				
				if (defectuosa) {
					System.out.printf(" [DEFECTO DETECTADO] %s en ronda %d: %.2f (Rango válido: %.1f - %.1f)%n", config.nombre(), ronda, valorLeido, config.valorMin(), config.valorMax());
					
					controlCalidad.notificarDefecto(ronda, config.nombre());
				} 
				
				coordinador.getPhaser().arriveAndAwaitAdvance();
			}
			
			coordinador.getPhaser().arriveAndDeregister();
			
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			coordinador.getPhaser().arriveAndDeregister(); 
		}
	}
}
