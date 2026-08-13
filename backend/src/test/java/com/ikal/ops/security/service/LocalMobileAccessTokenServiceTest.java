package com.ikal.ops.security.service;
import static org.assertj.core.api.Assertions.assertThat;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
class LocalMobileAccessTokenServiceTest { @Test void roundTripsSignedCredential() { var clock=Clock.fixed(Instant.parse("2030-01-01T00:00:00Z"), ZoneOffset.UTC); var service=new LocalMobileAccessTokenService(true,"01234567890123456789012345678901",Duration.ofMinutes(15),clock); var id=UUID.randomUUID(); assertThat(service.verify(service.issue(id).token())).get().extracting(LocalMobileAccessTokenService.VerifiedAccessCredential::userId).isEqualTo(id); } }
