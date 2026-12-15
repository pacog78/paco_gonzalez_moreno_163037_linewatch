package paco.gonzalez.linewatch.coordinacion;

import org.springframework.stereotype.Service;

import paco.gonzalez.linewatch.modelo.Modelo.*;

import java.util.ArrayList; 
import java.util.Collections; 
import java.util.List; 
import java.util.Map; 
import java.util.concurrent.ConcurrentHashMap; 
import java.util.concurrent.Phaser;

@Service
public class CoordinadorLineaService {

	private final Phaser phaserRondas;
	
	private final Map<String, List<Double>> lecturasHistoricas = new ConcurrentHashMap<>();
	private final Map<String, Long> defectosHistoricos = new ConcurrentHashMap<>();
	
	private final List<MedicionRonda> medicionesRondaActual = Collections.synchronizedList(new ArrayList<>());
	
	public CoordinadorLineaService() {
	
		this.phaserRondas = new Phaser(1) {
			
			@Override 
			protected boolean onAdvance(int phase, int registeredParties) {

				consolidarRonda(phase, registeredParties);
				medicionesRondaActual.clear();

				return super.onAdvance(phase, registeredParties);
			} 
		}; 
	}	

	public Phaser getPhaser() {
		return phaserRondas;
	}
	
	public void registrarMedicion(MedicionRonda medicion) {
		
		medicionesRondaActual.add(medicion);
		lecturasHistoricas.computeIfAbsent(medicion.estacion(), k -> new ArrayList<>()).add(medicion.valor()); 
		if (medicion.defectuosa()) {
			defectosHistoricos.merge(medicion.estacion(), 1L, Long::sum); 
			} 
	}
	
	private void consolidarRonda(int ronda, int estacionesRegistradas) {
		
		int estacionesActivas = estacionesRegistradas - 1;
		long defectosRonda = medicionesRondaActual.stream()
				.filter(MedicionRonda::defectuosa)
				.count();
		EstadisticaRonda estadistica = new EstadisticaRonda(ronda, estacionesActivas, (int) defectosRonda);
		System.out.printf("%n=== [FIN RONDA %d] Estaciones activas: %d | Defectos detectados: %d ===%n%n", ronda, estacionesActivas, defectosRonda);
	}

	public HistorialEstacion getHistorialEstacion(String estacion) {
		List<Double> valores = lecturasHistoricas.getOrDefault(estacion, List.of());
		long numMed = valores.size();
		if (numMed == 0) {
			return new HistorialEstacion(estacion, 0, 0.0, 0.0, 0);
		}
		
		double media = valores.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

		double varianza = valores.stream().mapToDouble(v -> Math.pow(v - media, 2)).average().orElse(0.0);
		double desviacion = Math.sqrt(varianza);
		long totalDefectos = defectosHistoricos.getOrDefault(estacion, 0L);
		return new HistorialEstacion(estacion, numMed, media, desviacion, totalDefectos); 
	}

}
