package paco.gonzalez.linewatch.calidad;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import paco.gonzalez.linewatch.modelo.Modelo.*;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class ControlCalidadService {

	private final Semaphore semaforoCalidad;
	private final long timeoutMs;
	private final AtomicLong entregadas = new AtomicLong(0);
	private final AtomicLong noEntregadas = new AtomicLong(0);

	public ControlCalidadService(
			@Value("${linewatch.calidad.concurrenciaMax}")
			int concurrenciaMax,
			@Value("${linewatch.calidad.timeoutMs}") long timeoutMs) {
		
		this.semaforoCalidad = new Semaphore(concurrenciaMax, true);
		this.timeoutMs = timeoutMs;
	}
	
	public Notificacion notificarDefecto(int numeroRonda, String estacion) {
		boolean adquirido = false;
		try {

			adquirido = semaforoCalidad.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
			
			if (adquirido) {
				Thread.sleep(100); 
				entregadas.incrementAndGet(); 
				System.out.printf(" [CALIDAD OK] Ronda %d - Notificación de '%s' procesada correctamente.%n", numeroRonda, estacion);
				return new Notificacion(numeroRonda, estacion, true); 
				} else { 
					
					noEntregadas.incrementAndGet();
					System.out.printf(" [CALIDAD TIMEOUT] Ronda %d - Notificación de '%s' NO entregada (interfaz saturada).%n", numeroRonda, estacion);
					return new Notificacion(numeroRonda, estacion, false); 
					}
			
			} catch (InterruptedException e) { 
				Thread.currentThread().interrupt();
				noEntregadas.incrementAndGet();
				return new Notificacion(numeroRonda, estacion, false);
				} finally { 
					if (adquirido) { 
						semaforoCalidad.release(); 
						} 
					} 
		} 
	
	public long getEntregadas() { 
		return entregadas.get(); 
	} 
	
	public long getNoEntregadas() { 
		return noEntregadas.get(); 
	}	
	

}

