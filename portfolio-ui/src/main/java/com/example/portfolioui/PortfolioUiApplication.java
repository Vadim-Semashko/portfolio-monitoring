package com.example.portfolioui;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
@StyleSheet("styles.css")
public class PortfolioUiApplication implements AppShellConfigurator {

    static void main(String[] args) {
        SpringApplication.run(PortfolioUiApplication.class, args);
    }
}
