package com.ikal.ops.brand.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class BrandContactProfileTest {

    private static final UUID COMPANY = UUID.randomUUID();
    private static final UUID BRAND = UUID.randomUUID();
    private static final UUID ACTOR = UUID.randomUUID();

    @Test
    void storesNormalizedSaudiDestinations() {
        BrandContactProfile profile = contact(
                " +966172268400 ",
                " Hello.LUQMA@Ikal.SA ",
                "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
                "https://www.instagram.com/luqma.ikal",
                "https://www.tiktok.com/@luqma.ikal",
                "https://www.snapchat.com/add/luqma.ikal");

        assertThat(profile.getIkalCompanyId()).isEqualTo(COMPANY);
        assertThat(profile.getBrandId()).isEqualTo(BRAND);
        assertThat(profile.getPhone()).isEqualTo("+966172268400");
        assertThat(profile.getEmail()).isEqualTo("hello.luqma@ikal.sa");
        assertThat(profile.getGoogleMapsUrl()).contains("google.com/maps");
        assertThat(profile.getInstagramUrl()).contains("instagram.com/luqma.ikal");
        assertThat(profile.getCreatedBy()).isEqualTo(ACTOR);
    }

    @Test
    void rejectsPlaceholderAndUnsafeDestinations() {
        assertThatThrownBy(() -> contact(
                        "+15555550100",
                        "hello.luqma@ikal.sa",
                        "https://www.google.com/maps",
                        "https://www.instagram.com/luqma.ikal",
                        "https://www.tiktok.com/@luqma.ikal",
                        "https://www.snapchat.com/add/luqma.ikal"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("phone");
        assertThatThrownBy(() -> contact(
                        "+966172268400",
                        "not-an-email",
                        "https://www.google.com/maps",
                        "https://www.instagram.com/luqma.ikal",
                        "https://www.tiktok.com/@luqma.ikal",
                        "https://www.snapchat.com/add/luqma.ikal"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("email");
        assertThatThrownBy(() -> contact(
                        "+966172268400",
                        "hello.luqma@ikal.sa",
                        "https://example.com/maps",
                        "https://www.instagram.com/luqma.ikal",
                        "https://www.tiktok.com/@luqma.ikal",
                        "https://www.snapchat.com/add/luqma.ikal"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("googleMapsUrl");
        assertThatThrownBy(() -> contact(
                        "+966172268400",
                        "hello.luqma@ikal.sa",
                        "https://www.google.com/search?q=luqma",
                        "https://www.instagram.com/luqma.ikal",
                        "https://www.tiktok.com/@luqma.ikal",
                        "https://www.snapchat.com/add/luqma.ikal"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Google Maps");
        assertThatThrownBy(() -> contact(
                        "+966172268400",
                        "hello.luqma@ikal.sa",
                        "https://www.google.com/maps",
                        "http://www.instagram.com/luqma.ikal",
                        "https://www.tiktok.com/@luqma.ikal",
                        "https://www.snapchat.com/add/luqma.ikal"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("instagramUrl");
    }

    private static BrandContactProfile contact(
            String phone,
            String email,
            String maps,
            String instagram,
            String tiktok,
            String snapchat) {
        return new BrandContactProfile(
                COMPANY, BRAND, phone, email, maps, instagram, tiktok, snapchat, ACTOR);
    }
}
