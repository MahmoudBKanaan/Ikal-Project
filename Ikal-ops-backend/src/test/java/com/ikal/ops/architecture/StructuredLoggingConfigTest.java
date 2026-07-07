package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import com.ikal.ops.common.context.RequestContextFilter;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import net.logstash.logback.encoder.LogstashEncoder;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.io.ClassPathResource;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

class StructuredLoggingConfigTest {

    @Test
    void pomIncludesStructuredLoggingEncoderDependency() throws Exception {
        Document pom = DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(Path.of("pom.xml").toFile());

        NodeList artifactIds = pom.getElementsByTagName("artifactId");

        assertThat(textValues(artifactIds)).contains("logstash-logback-encoder");
    }

    @Test
    void logbackSpringConfigUsesJsonConsoleAppender() throws Exception {
        Document logback = parseXml("logback-spring.xml");

        String xml = new String(new ClassPathResource("logback-spring.xml").getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertThat(xml).contains("<appender-ref ref=\"STRUCTURED_CONSOLE\"/>");
        assertThat(xml)
                .contains("net.logstash.logback.encoder.LogstashEncoder")
                .contains("\"application\":\"${applicationName}\"")
                .contains("ShortenedThrowableConverter");
    }

    @Test
    void logstashEncoderWritesRequestIdMdcAsJsonField() throws Exception {
        LogstashEncoder encoder = new LogstashEncoder();
        encoder.start();
        String requestId = "11111111-1111-1111-1111-111111111111";
        byte[] encoded;

        try {
            MDC.put(RequestContextFilter.REQUEST_ID_MDC_KEY, requestId);
            LoggingEvent event = new LoggingEvent();
            event.setLevel(Level.INFO);
            event.setLoggerName("com.ikal.ops.TestLogger");
            event.setThreadName("test-thread");
            event.setMessage("structured logging test");
            event.setTimeStamp(System.currentTimeMillis());
            event.setMDCPropertyMap(Map.of(RequestContextFilter.REQUEST_ID_MDC_KEY, requestId));

            encoded = encoder.encode(event);
        } finally {
            MDC.clear();
            encoder.stop();
        }

        String json = new String(encoded, StandardCharsets.UTF_8);
        assertThat(json)
                .contains("\"message\":\"structured logging test\"")
                .contains("\"level\":\"INFO\"")
                .contains("\"requestId\":\"" + requestId + "\"");
    }

    private Document parseXml(String path) throws Exception {
        ClassPathResource resource = new ClassPathResource(path);
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().parse(resource.getInputStream());
    }

    private java.util.List<String> textValues(NodeList nodes) {
        java.util.List<String> values = new java.util.ArrayList<>();
        for (int index = 0; index < nodes.getLength(); index++) {
            values.add(nodes.item(index).getTextContent());
        }
        return values;
    }
}
