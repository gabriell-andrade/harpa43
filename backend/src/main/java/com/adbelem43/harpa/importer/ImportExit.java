package com.adbelem43.harpa.importer;

import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Encerra o processo com o código dado (substituível em teste). Só existe no perfil {@code import}. */
@Component
@Profile("import")
public class ImportExit {

    public void exit(ApplicationContext context, int code) {
        int springCode = SpringApplication.exit(context, () -> code);
        System.exit(springCode);
    }
}
