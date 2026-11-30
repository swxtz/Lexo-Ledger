package com.swxtz.lexoledger;

import org.springframework.boot.SpringApplication;

public class TestLexoLedgerApplication {

    public static void main(String[] args) {
        SpringApplication.from(LexoLedgerApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
