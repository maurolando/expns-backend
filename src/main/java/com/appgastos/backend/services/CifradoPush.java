package com.appgastos.backend.services;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPrivateKeySpec;
import java.security.spec.ECPublicKeySpec;
import java.util.Arrays;
import java.util.Base64;

/**
 * Cifrado de mensajes Web Push (RFC 8291, aes128gcm). Va a mano porque la libreria
 * de Java arrastra BouncyCastle y jose4j desactualizados; el test usa el ejemplo del RFC.
 */
final class CifradoPush {

    private CifradoPush() {}

    static byte[] cifrar(byte[] mensaje, String p256dh, String auth) throws GeneralSecurityException {
        KeyPairGenerator generador = KeyPairGenerator.getInstance("EC");
        generador.initialize(new ECGenParameterSpec("secp256r1"));
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return cifrar(mensaje, deBase64(p256dh), deBase64(auth), generador.generateKeyPair(), salt);
    }

    static byte[] cifrar(byte[] mensaje, byte[] claveNavegador, byte[] auth, KeyPair efimera, byte[] salt)
            throws GeneralSecurityException {
        byte[] clavePropia = aBytes((ECPublicKey) efimera.getPublic());

        KeyAgreement ecdh = KeyAgreement.getInstance("ECDH");
        ecdh.init(efimera.getPrivate());
        ecdh.doPhase(clavePublica(claveNavegador), true);

        byte[] ikm = hmac(hmac(auth, ecdh.generateSecret()),
                ascii("WebPush: info\0"), claveNavegador, clavePropia, new byte[] {1});
        byte[] prk = hmac(salt, ikm);
        byte[] clave = Arrays.copyOf(hmac(prk, ascii("Content-Encoding: aes128gcm\0"), new byte[] {1}), 16);
        byte[] nonce = Arrays.copyOf(hmac(prk, ascii("Content-Encoding: nonce\0"), new byte[] {1}), 12);

        Cipher aes = Cipher.getInstance("AES/GCM/NoPadding");
        aes.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(clave, "AES"), new GCMParameterSpec(128, nonce));
        byte[] registro = Arrays.copyOf(mensaje, mensaje.length + 1);
        registro[mensaje.length] = 2; // marca de ultimo (y unico) registro
        byte[] cifrado = aes.doFinal(registro);

        return ByteBuffer.allocate(16 + 4 + 1 + clavePropia.length + cifrado.length)
                .put(salt).putInt(4096).put((byte) clavePropia.length).put(clavePropia).put(cifrado)
                .array();
    }

    static ECPrivateKey clavePrivada(String base64) throws GeneralSecurityException {
        return (ECPrivateKey) KeyFactory.getInstance("EC")
                .generatePrivate(new ECPrivateKeySpec(new BigInteger(1, deBase64(base64)), curva()));
    }

    /** Punto sin comprimir: 0x04, X e Y de 32 bytes. */
    static ECPublicKey clavePublica(byte[] punto) throws GeneralSecurityException {
        if (punto.length != 65 || punto[0] != 4) {
            throw new GeneralSecurityException("Clave publica invalida");
        }
        ECPoint xy = new ECPoint(new BigInteger(1, Arrays.copyOfRange(punto, 1, 33)),
                new BigInteger(1, Arrays.copyOfRange(punto, 33, 65)));
        return (ECPublicKey) KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(xy, curva()));
    }

    static byte[] deBase64(String valor) {
        return Base64.getUrlDecoder().decode(valor);
    }

    private static byte[] aBytes(ECPublicKey clave) {
        byte[] punto = new byte[65];
        punto[0] = 4;
        copiar(clave.getW().getAffineX(), punto, 33);
        copiar(clave.getW().getAffineY(), punto, 65);
        return punto;
    }

    /** BigInteger puede traer un cero de signo adelante o menos de 32 bytes: se alinea a la derecha. */
    private static void copiar(BigInteger n, byte[] destino, int fin) {
        byte[] b = n.toByteArray();
        int largo = Math.min(b.length, 32);
        System.arraycopy(b, b.length - largo, destino, fin - largo, largo);
    }

    private static ECParameterSpec curva() throws GeneralSecurityException {
        AlgorithmParameters p = AlgorithmParameters.getInstance("EC");
        p.init(new ECGenParameterSpec("secp256r1"));
        return p.getParameterSpec(ECParameterSpec.class);
    }

    private static byte[] hmac(byte[] clave, byte[]... partes) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(clave, "HmacSHA256"));
        for (byte[] parte : partes) mac.update(parte);
        return mac.doFinal();
    }

    private static byte[] ascii(String texto) {
        return texto.getBytes(StandardCharsets.US_ASCII);
    }
}
