package paco.gonzalez.linewatch.modelo;

public class Modelo {
	
	public record ConfiguracionEstacion( 
			String nombre, 
			double valorMin, 
			double valorMax, 
			double umbralSigma 
	) {} 
	
	public record MedicionRonda( 
			String estacion, 
			int numeroRonda, 
			double valor, 
			boolean defectuosa 
	) {} 
	
	public record EstadisticaRonda( 
			int numeroRonda, 
			int estacionesActivas, 
			int totalDefectosRonda 
	) {} 
	
	public record HistorialEstacion( 
			String estacion, 
			long numMediciones, 
			double mediaAcumulada, 
			double desviacionAcumulada,
			long totalDefectos 
	) {} 
	
	public record Notificacion( 
			int numeroRonda, 
			String estacion, 
			boolean entregada 
	) {}
	
}
