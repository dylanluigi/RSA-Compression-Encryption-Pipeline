package model.utils;

import model.data.FileData;
import model.data.EncryptedData;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Verificador d'integritat de fitxers.
 * Proporciona funcionalitats per verificar la integritat de fitxers
 * mitjançant comparació de hashes SHA-256.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class FileIntegrityChecker {
    
    /**
     * Informe d'integritat que conté els resultats de la verificació.
     */
    public static class IntegrityReport {
        public final boolean isValid;
        public final String originalHash;
        public final String decryptedHash;
        public final long originalSize;
        public final long decryptedSize;
        public final String errorMessage;
        
        /**
         * Constructor de l'informe d'integritat.
         * 
         * @param isValid Si la integritat és vàlida
         * @param originalHash El hash original
         * @param decryptedHash El hash desxifrat
         * @param originalSize La mida original
         * @param decryptedSize La mida desxifrada
         * @param errorMessage El missatge d'error (si n'hi ha)
         */
        public IntegrityReport(boolean isValid, String originalHash, String decryptedHash, 
                             long originalSize, long decryptedSize, String errorMessage) {
            this.isValid = isValid;
            this.originalHash = originalHash;
            this.decryptedHash = decryptedHash;
            this.originalSize = originalSize;
            this.decryptedSize = decryptedSize;
            this.errorMessage = errorMessage;
        }
        
        @Override
        public String toString() {
            if (isValid) {
                return "✅ INTEGRITAT VERIFICADA\n" +
                       "Hash Original: " + originalHash + "\n" +
                       "Hash Desxifrat: " + decryptedHash + "\n" +
                       "Mida: " + originalSize + " bytes";
            } else {
                return "❌ INTEGRITAT FALLIDA\n" +
                       "Hash Original: " + originalHash + "\n" +
                       "Hash Desxifrat: " + decryptedHash + "\n" +
                       "Mida Original: " + originalSize + " bytes\n" +
                       "Mida Desxifrada: " + decryptedSize + " bytes\n" +
                       "Error: " + errorMessage;
            }
        }
    }
    
    /**
     * Comprova la integritat d'un fitxer comparant-lo amb les dades desxifrades.
     * 
     * @param originalFile El fitxer original
     * @param decryptedData Les dades desxifrades
     * @return Un informe d'integritat
     */
    public static IntegrityReport checkFileIntegrity(File originalFile, FileData decryptedData) {
        try {
            byte[] originalBytes = Files.readAllBytes(originalFile.toPath());
            byte[] decryptedBytes = decryptedData.getData();
            
            String originalHash = calculateHash(originalBytes);
            String decryptedHash = calculateHash(decryptedBytes);
            
            boolean isValid = originalHash.equals(decryptedHash) && 
                            originalBytes.length == decryptedBytes.length;
            
            String errorMessage = null;
            if (!isValid) {
                if (originalBytes.length != decryptedBytes.length) {
                    errorMessage = "Desacord de mida: " + originalBytes.length + " vs " + decryptedBytes.length;
                } else {
                    errorMessage = "Desacord de hash - corrupció de dades detectada";
                }
            }
            
            return new IntegrityReport(isValid, originalHash, decryptedHash, 
                                     originalBytes.length, decryptedBytes.length, errorMessage);
            
        } catch (IOException e) {
            return new IntegrityReport(false, "ERROR", "ERROR", 0, 0, 
                                     "Error en llegir fitxers: " + e.getMessage());
        }
    }
    
    /**
     * Comprova la integritat de la compressió/descompressió.
     * 
     * @param original Les dades originals
     * @param decompressed Les dades descomprimides
     * @return Un informe d'integritat
     */
    public static IntegrityReport checkCompressionIntegrity(byte[] original, byte[] decompressed) {
        String originalHash = calculateHash(original);
        String decompressedHash = calculateHash(decompressed);
        
        boolean isValid = originalHash.equals(decompressedHash) && original.length == decompressed.length;
        
        String errorMessage = null;
        if (!isValid) {
            if (original.length != decompressed.length) {
                errorMessage = "Desacord de mida de compressió: " + original.length + " vs " + decompressed.length;
            } else {
                errorMessage = "Desacord de hash de compressió - error de compressió/descompressió";
            }
        }
        
        return new IntegrityReport(isValid, originalHash, decompressedHash, 
                                 original.length, decompressed.length, errorMessage);
    }
    
    /**
     * Calcula el hash SHA-256 de les dades.
     * 
     * @param data Les dades per calcular el hash
     * @return El hash truncat per a visualització
     */
    private static String calculateHash(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            StringBuilder hexString = new StringBuilder();
            
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString().substring(0, 16) + "...";
        } catch (NoSuchAlgorithmException e) {
            return "ERROR: " + e.getMessage();
        }
    }
    
    /**
     * Mostra informació de depuració sobre el contingut d'un fitxer.
     * 
     * @param fileData Les dades del fitxer
     * @param prefix El prefix per als missatges de depuració
     */
    public static void debugFileContents(FileData fileData, String prefix) {
        byte[] data = fileData.getData();
        System.out.println(prefix + " Informació de Depuració:");
        System.out.println("  Mida: " + data.length + " bytes");
        System.out.println("  Primers 20 bytes: " + bytesToHex(data, 0, Math.min(20, data.length)));
        System.out.println("  Últims 20 bytes: " + bytesToHex(data, Math.max(0, data.length - 20), data.length));
        System.out.println("  Hash: " + calculateHash(data));
    }
    
    /**
     * Converteix un rang de bytes a representació hexadecimal.
     * 
     * @param bytes L'array de bytes
     * @param start L'índex d'inici
     * @param end L'índex final
     * @return La representació hexadecimal
     */
    private static String bytesToHex(byte[] bytes, int start, int end) {
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < end; i++) {
            sb.append(String.format("%02X ", bytes[i]));
        }
        return sb.toString().trim();
    }
}