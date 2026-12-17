package com.appgastos.backend.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class CifradoPushTest {

    @Test
    @DisplayName("da byte a byte el ejemplo de la seccion 5 del RFC 8291")
    void ejemploDelRfc() throws Exception {
        String publica = "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8";
        KeyPair efimera = new KeyPair(
                CifradoPush.clavePublica(CifradoPush.deBase64(publica)),
                CifradoPush.clavePrivada("yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw"));

        byte[] cuerpo = CifradoPush.cifrar(
                "When I grow up, I want to be a watermelon".getBytes(StandardCharsets.US_ASCII),
                CifradoPush.deBase64("BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4"),
                CifradoPush.deBase64("BTBZMqHH6r4Tts7J_aSIgg"),
                efimera,
                CifradoPush.deBase64("DGv6ra1nlYgDCS1FRnbzlw"));

        assertThat(Base64.getUrlEncoder().withoutPadding().encodeToString(cuerpo)).isEqualTo(
                "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27ml"
                + "mlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPT"
                + "pK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN");
    }

    @Test
    @DisplayName("solo acepta endpoints https de los servicios push conocidos")
    void endpoints() {
        assertThat(PushService.endpointValido("https://fcm.googleapis.com/fcm/send/abc")).isTrue();
        assertThat(PushService.endpointValido("https://updates.push.services.mozilla.com/wpush/v2/abc")).isTrue();
        assertThat(PushService.endpointValido("https://web.push.apple.com/abc")).isTrue();
        assertThat(PushService.endpointValido("http://fcm.googleapis.com/abc")).isFalse();
        assertThat(PushService.endpointValido("https://localhost/abc")).isFalse();
        assertThat(PushService.endpointValido("https://fcm.googleapis.com.malo.com/abc")).isFalse();
        assertThat(PushService.endpointValido("https://fcm.googleapis.com@malo.com/abc")).isFalse();
        assertThat(PushService.endpointValido("no es una url")).isFalse();
    }
}
