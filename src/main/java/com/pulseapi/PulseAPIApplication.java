package com.pulseapi;

import com.pulseapi.service.FusoHorarioService;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PulseAPIApplication {

	public static void main(String[] args) {
		// Horário de Brasília até o fuso configurado ser lido do banco.
		FusoHorarioService.aplicarPadrao();

		SpringApplication.run(PulseAPIApplication.class, args);
	}

}
