package com.escala.authservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Map;
import java.util.Properties;

@SpringBootApplication
public class AuthServiceApplication {

	public static void main(String[] args) {
		loadEnv(new File(".env"), System.getenv(), System.getProperties());
		SpringApplication.run(AuthServiceApplication.class, args);
	}

	static void loadEnv(File envFile, Map<String, String> environment, Properties properties) {
		if (envFile.exists()) {
			// Only JVM settings present before parsing take priority over file entries.
			var explicitProperties = properties.stringPropertyNames();
			try (BufferedReader reader = new BufferedReader(new FileReader(envFile))) {
				String line;
				while ((line = reader.readLine()) != null) {
					line = line.trim();
					if (line.isEmpty() || line.startsWith("#")) {
						continue;
					}
					int eqIndex = line.indexOf('=');
					if (eqIndex > 0) {
						String key = line.substring(0, eqIndex).trim();
						if (environment.containsKey(key) || explicitProperties.contains(key)) {
							continue;
						}
						String value = line.substring(eqIndex + 1).trim();
						if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
							value = value.substring(1, value.length() - 1);
						}
						properties.setProperty(key, value);
					}
				}
			} catch (Exception e) {
				System.err.println("Erro ao carregar o arquivo .env: " + e.getMessage());
			}
		}
	}
}
