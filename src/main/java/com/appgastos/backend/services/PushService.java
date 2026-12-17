package com.appgastos.backend.services;

import com.appgastos.backend.dto.Aviso;
import com.appgastos.backend.models.SuscripcionPush;
import com.appgastos.backend.repositories.SuscripcionPushRepository;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/** Manda una notificacion a un navegador a traves de su servicio push, firmada con las claves VAPID. */
@Service
@RequiredArgsConstructor
public class PushService {

    /**
     * Servicios push de Chrome, Firefox, Safari y Edge. El endpoint lo manda el cliente:
     * sin esta lista, cualquiera con una cuenta haria que el servidor llame a la URL que quiera.
     */
    private static final List<String> SERVICIOS = List.of("fcm.googleapis.com",
            ".push.services.mozilla.com", ".push.apple.com", ".notify.windows.com");

    private final SuscripcionPushRepository repository;
    private final JsonMapper json = new JsonMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${vapid.public-key}")
    private String clavePublica;

    @Value("${vapid.private-key}")
    private String clavePrivada;

    @Value("${vapid.subject}")
    private String contacto;

    /** Null si faltan las claves: la app funciona igual, pero sin avisos. */
    public String clavePublica() {
        return clavePublica.isBlank() || clavePrivada.isBlank() ? null : clavePublica;
    }

    static boolean endpointValido(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            return "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getPort() == -1
                    && SERVICIOS.stream().anyMatch(s -> s.startsWith(".") ? uri.getHost().endsWith(s) : uri.getHost().equals(s));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** @return si el servicio push lo acepto. Nunca lanza: un dispositivo roto no corta los avisos de los demas. */
    public boolean enviar(SuscripcionPush destino, Aviso aviso) {
        try {
            URI uri = URI.create(destino.getEndpoint());
            HttpRequest pedido = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Encoding", "aes128gcm")
                    .header("TTL", "86400")
                    .header("Authorization", "vapid t=" + token(uri) + ", k=" + clavePublica)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(
                            CifradoPush.cifrar(contenido(aviso), destino.getP256dh(), destino.getAuth())))
                    .build();
            int estado = http.send(pedido, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (estado / 100 == 2) return true;

            if (estado == 404 || estado == 410) {
                // El navegador dio de baja la suscripcion (cerro sesion, desinstalo, saco el permiso).
                repository.deleteById(destino.getId());
            } else {
                System.err.println("El servicio push " + uri.getHost() + " respondio " + estado);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            System.err.println("No se pudo enviar el aviso " + destino.getId() + ": " + e);
        }
        return false;
    }

    private String token(URI uri) throws GeneralSecurityException {
        return Jwts.builder()
                .audience().single("https://" + uri.getHost())
                .expiration(Date.from(Instant.now().plus(Duration.ofHours(12))))
                .subject(contacto)
                .signWith(CifradoPush.clavePrivada(clavePrivada), Jwts.SIG.ES256)
                .compact();
    }

    /** Formato del service worker de Angular, que muestra el aviso y abre la pantalla al tocarlo. */
    private byte[] contenido(Aviso aviso) {
        return json.writeValueAsBytes(Map.of("notification", Map.of(
                "title", aviso.titulo(),
                "body", aviso.cuerpo(),
                "icon", "/assets/icons/icon-192x192.png",
                "data", Map.of("onActionClick", Map.of("default",
                        Map.of("operation", "navigateLastFocusedOrOpen", "url", aviso.url()))))));
    }
}
