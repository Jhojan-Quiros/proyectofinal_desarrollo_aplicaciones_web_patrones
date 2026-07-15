package com.autorespuestos.demo.service;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Bucket;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.StorageClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@Service
public class FirebaseStorageService {
    @Value("${firebase.bucket-name:}")
    private String bucketName;

    @Value("${firebase.credentials.path:}")
    private String credentialsPath;

    @Value("${firebase.storage.path:repuestos}")
    private String storagePath;

    private final ResourceLoader resourceLoader;

    public FirebaseStorageService(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    public String subirImagen(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            return "";
        }
        if (bucketName == null || bucketName.isBlank() || credentialsPath == null || credentialsPath.isBlank()) {
            throw new IllegalArgumentException("Firebase no está configurado. Define firebase.bucket-name y FIREBASE_CREDENTIALS_PATH.");
        }
        if (archivo.getContentType() == null || !archivo.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException("Solo se permiten archivos de imagen");
        }

        try {
            inicializarFirebase();
            String token = UUID.randomUUID().toString();
            String extension = obtenerExtension(archivo.getOriginalFilename());
            String nombreObjeto = storagePath.replaceAll("^/+|/+$", "") + "/" + UUID.randomUUID() + extension;
            Bucket bucket = StorageClient.getInstance().bucket(bucketName);
            BlobInfo blobInfo = BlobInfo.newBuilder(bucket.getName(), nombreObjeto)
                    .setContentType(archivo.getContentType())
                    .setMetadata(Map.of("firebaseStorageDownloadTokens", token))
                    .build();
            bucket.getStorage().create(blobInfo, archivo.getBytes());
            String objetoCodificado = URLEncoder.encode(nombreObjeto, StandardCharsets.UTF_8).replace("+", "%20");
            return "https://firebasestorage.googleapis.com/v0/b/" + bucketName + "/o/" + objetoCodificado + "?alt=media&token=" + token;
        } catch (IOException ex) {
            throw new IllegalArgumentException("No se pudo subir la imagen a Firebase");
        }
    }

    private void inicializarFirebase() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) {
            return;
        }
        Resource credentials = resourceLoader.getResource(credentialsPath);
        if (!credentials.exists()) {
            throw new IOException("No se encontró el archivo de credenciales de Firebase");
        }
        try (InputStream serviceAccount = credentials.getInputStream()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .setStorageBucket(bucketName)
                    .build();
            FirebaseApp.initializeApp(options);
        }
    }

    private String obtenerExtension(String nombreArchivo) {
        if (nombreArchivo == null || !nombreArchivo.contains(".")) {
            return "";
        }
        return nombreArchivo.substring(nombreArchivo.lastIndexOf("."));
    }
}
