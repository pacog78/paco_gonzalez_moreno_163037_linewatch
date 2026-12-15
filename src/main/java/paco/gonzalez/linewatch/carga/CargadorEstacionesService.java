package paco.gonzalez.linewatch.carga;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import paco.gonzalez.linewatch.modelo.Modelo.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class CargadorEstacionesService {

	@Value("${linewatch.csv.path}")
	private Resource csvResource;
	 
	public List<ConfiguracionEstacion> cargarEstaciones() {
		
		List<ConfiguracionEstacion> lista = new ArrayList<>();
		
		try (BufferedReader br = new BufferedReader(new InputStreamReader(csvResource.getInputStream(), StandardCharsets.UTF_8))) {
			
			String linea = br.readLine(); 

			while ((linea = br.readLine()) != null) {
				linea = linea.trim(); 
				if (linea.isEmpty()) continue; 

				String[] partes = linea.split("[,;]");
				if (partes.length >= 4) {
					String nombre = partes[0];

					double min = Double.parseDouble(partes[1].trim().replace(',', '.'));
					double max = Double.parseDouble(partes[2].trim().replace(',', '.'));
					double sigma = Double.parseDouble(partes[3].trim().replace(',', '.'));
					lista.add(new ConfiguracionEstacion(nombre, min, max, sigma)); 
					}
			}
			
			System.out.println("[INFO] Fichero estaciones.csv cargado con éxito. Total estaciones: " + lista.size());
		
	
			
	} catch (Exception e) {
		throw new IllegalStateException("Error al cargar y parsear el fichero de estaciones CSV", e);
	  }
		
		if (lista.isEmpty()) {
			System.err.println("[ALERTA] La lista de estaciones está VACÍA. Revisa que 'src/main/resources/estaciones.csv' contenga datos.");
			}
	
	return lista;
	
	}	
}
