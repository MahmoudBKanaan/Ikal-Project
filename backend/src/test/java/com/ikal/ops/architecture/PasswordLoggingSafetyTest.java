package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PasswordLoggingSafetyTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");

    @Test
    void applicationLoggingNeverPassesExceptionMessagesOrRequestObjects() throws IOException {
        String loggingSources;
        try (var paths = Files.walk(MAIN_JAVA)) {
            loggingSources = paths
                    .filter(path -> path.toString().endsWith(".java"))
                    .map(PasswordLoggingSafetyTest::read)
                    .map(source -> source.replaceAll("(?s)/\\*.*?\\*/", "")
                            .replaceAll("(?m)//.*$", ""))
                .filter(source -> source.matches("(?s).*\\blog\\.(trace|debug|info|warn|error)\\s*\\(.*"))
                    .reduce("", (left, right) -> left + "\n" + right);
        }

        assertThat(loggingSources)
                .contains("SensitiveLogSanitizer.redactAuthenticationSecrets(logMessage)")
                .contains("exception.getClass().getName()")
                .doesNotContain("request.getParameter")
                .doesNotContain("request.getReader")
                .doesNotContain("exception.getMessage()")
                .doesNotContain("request, exception")
                .doesNotContain("otpVerification")
                .doesNotContain("otpRequest")
                .doesNotContain("accessToken")
                .doesNotContain("refreshToken")
                .doesNotContain("idToken")
                .doesNotContain("Authorization")
                .doesNotContain("cardNumber")
                .doesNotContain("paymentRequest")
                .doesNotContain("paymentDetails")
                .doesNotContain("jobApplicationRequest")
                .doesNotContain("resumeContent")
                .doesNotContain("coverLetter")
                .doesNotContain("documentContent")
                .doesNotContain("attachmentData")
                .doesNotContain("extractedText")
                .doesNotContain("requestDto")
                .doesNotContain("loginRequest");
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect logging source " + path, exception);
        }
    }
}
