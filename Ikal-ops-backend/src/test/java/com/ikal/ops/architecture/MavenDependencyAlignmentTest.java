package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

class MavenDependencyAlignmentTest {

    @Test
    void pomContainsKnowledgeBaseFoundationDependencies() throws Exception {
        Set<String> dependencies = dependencyCoordinates();

        assertThat(dependencies)
                .contains(
                        "org.springframework.boot:spring-boot-starter-actuator",
                        "org.springframework.boot:spring-boot-starter-cache",
                        "org.springframework.boot:spring-boot-starter-data-jpa",
                        "org.springframework.boot:spring-boot-starter-data-redis",
                        "org.springframework.boot:spring-boot-starter-oauth2-resource-server",
                        "org.springframework.boot:spring-boot-starter-security",
                        "org.springframework.boot:spring-boot-starter-validation",
                        "org.springframework.boot:spring-boot-starter-web",
                        "org.flywaydb:flyway-core",
                        "org.flywaydb:flyway-database-postgresql",
                        "org.postgresql:postgresql",
                        "org.springdoc:springdoc-openapi-starter-webmvc-ui",
                        "org.mapstruct:mapstruct",
                        "org.springframework.boot:spring-boot-starter-test",
                        "org.springframework.security:spring-security-test",
                        "org.mockito:mockito-junit-jupiter",
                        "org.testcontainers:testcontainers",
                        "org.testcontainers:postgresql",
                        "org.testcontainers:junit-jupiter");
    }

    @Test
    void pomContainsFlywayMavenPluginForLocalMigrationCommands() throws Exception {
        assertThat(pluginCoordinates()).contains("org.flywaydb:flyway-maven-plugin");
    }

    private static Set<String> dependencyCoordinates() throws Exception {
        return coordinates("dependency");
    }

    private static Set<String> pluginCoordinates() throws Exception {
        return coordinates("plugin");
    }

    private static Set<String> coordinates(String elementName) throws Exception {
        Document document = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(Path.of("pom.xml").toFile());
        NodeList dependencyNodes = document.getElementsByTagName(elementName);
        Set<String> coordinates = new HashSet<>();

        for (int i = 0; i < dependencyNodes.getLength(); i++) {
            Element dependency = (Element) dependencyNodes.item(i);
            coordinates.add(text(dependency, "groupId") + ":" + text(dependency, "artifactId"));
        }

        return coordinates;
    }

    private static String text(Element element, String tagName) {
        return element.getElementsByTagName(tagName).item(0).getTextContent();
    }
}
