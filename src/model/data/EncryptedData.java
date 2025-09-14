package model.data;

import model.rsa.RSAPublicKey;
import model.rsa.RSAPrivateKey;

import java.io.Serializable;
import java.util.Base64;

/**
 * Classe que representa dades xifrades juntament amb la seva informació associada.
 * Conté les dades xifrades, informació de compressió, mètriques i metadades.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class EncryptedData implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final String originalFileName;
    private final byte[] encryptedContent;
    private final byte[] compressedBeforeEncryption;
    private final String compressionAlgorithm;
    private final RSAPublicKey publicKeyUsed;
    private final long encryptionTimestamp;
    private final long originalSize;
    private final long compressedSize;
    private final long encryptedSize;
    private final boolean wasCompressed;
    private final ProcessingMetrics metrics;
    
    /**
     * Constructor per crear una instància d'EncryptedData.
     * 
     * @param originalFileName El nom del fitxer original
     * @param originalData Les dades originals
     * @param compressedData Les dades comprimides (pot ser null)
     * @param encryptedContent El contingut xifrat
     * @param compressionAlgorithm L'algoritme de compressió utilitzat
     * @param publicKeyUsed La clau pública utilitzada per xifrar
     * @param metrics Les mètriques de processament
     */
    public EncryptedData(String originalFileName, 
                        byte[] originalData,
                        byte[] compressedData, 
                        byte[] encryptedContent,
                        String compressionAlgorithm,
                        RSAPublicKey publicKeyUsed,
                        ProcessingMetrics metrics) {
        this.originalFileName = originalFileName;
        this.compressedBeforeEncryption = compressedData != null ? compressedData.clone() : null;
        this.encryptedContent = encryptedContent.clone();
        this.compressionAlgorithm = compressionAlgorithm;
        this.publicKeyUsed = publicKeyUsed;
        this.encryptionTimestamp = System.currentTimeMillis();
        this.originalSize = originalData.length;
        this.compressedSize = compressedData != null ? compressedData.length : originalData.length;
        this.encryptedSize = encryptedContent.length;
        this.wasCompressed = compressedData != null && !compressionAlgorithm.equals("None");
        this.metrics = metrics;
    }
    
    /**
     * Obté el nom del fitxer original.
     * 
     * @return El nom del fitxer original
     */
    public String getOriginalFileName() {
        return originalFileName;
    }
    
    /**
     * Obté el contingut xifrat.
     * 
     * @return Una còpia del contingut xifrat
     */
    public byte[] getEncryptedContent() {
        return encryptedContent.clone();
    }
    
    /**
     * Obté les dades comprimides abans del xifrat.
     * 
     * @return Una còpia de les dades comprimides o null si no es van comprimir
     */
    public byte[] getCompressedBeforeEncryption() {
        return compressedBeforeEncryption != null ? compressedBeforeEncryption.clone() : null;
    }
    
    /**
     * Obté l'algoritme de compressió utilitzat.
     * 
     * @return El nom de l'algoritme de compressió
     */
    public String getCompressionAlgorithm() {
        return compressionAlgorithm;
    }
    
    /**
     * Obté la clau pública utilitzada per al xifrat.
     * 
     * @return La clau pública utilitzada
     */
    public RSAPublicKey getPublicKeyUsed() {
        return publicKeyUsed;
    }
    
    /**
     * Obté la marca de temps del xifrat.
     * 
     * @return La marca de temps en mil·lisegons
     */
    public long getEncryptionTimestamp() {
        return encryptionTimestamp;
    }
    
    /**
     * Obté la mida original de les dades.
     * 
     * @return La mida original en bytes
     */
    public long getOriginalSize() {
        return originalSize;
    }
    
    /**
     * Obté la mida de les dades comprimides.
     * 
     * @return La mida comprimida en bytes
     */
    public long getCompressedSize() {
        return compressedSize;
    }
    
    /**
     * Obté la mida de les dades xifrades.
     * 
     * @return La mida xifrada en bytes
     */
    public long getEncryptedSize() {
        return encryptedSize;
    }
    
    /**
     * Indica si les dades van ser comprimides.
     * 
     * @return true si les dades van ser comprimides
     */
    public boolean wasCompressed() {
        return wasCompressed;
    }
    
    /**
     * Obté les mètriques de processament.
     * 
     * @return Les mètriques de processament
     */
    public ProcessingMetrics getMetrics() {
        return metrics;
    }
    
    /**
     * Calcula la ràtio de compressió.
     * 
     * @return La ràtio de compressió (mida comprimida / mida original)
     */
    public double getCompressionRatio() {
        return wasCompressed ? (double) compressedSize / originalSize : 1.0;
    }
    
    /**
     * Calcula l'expansió deguda al xifrat.
     * 
     * @return La ràtio d'expansió del xifrat (mida xifrada / mida comprimida)
     */
    public double getEncryptionExpansion() {
        return (double) encryptedSize / compressedSize;
    }
    
    /**
     * Calcula l'expansió total (compressió + xifrat).
     * 
     * @return La ràtio d'expansió total (mida xifrada / mida original)
     */
    public double getTotalExpansion() {
        return (double) encryptedSize / originalSize;
    }
    
    /**
     * Converteix el contingut xifrat a una cadena Base64.
     * 
     * @return El contingut xifrat codificat en Base64
     */
    public String toBase64() {
        return Base64.getEncoder().encodeToString(encryptedContent);
    }
    
    @Override
    public String toString() {
        return String.format("EncryptedData{" +
                           "fileName='%s', " +
                           "originalSize=%d, " +
                           "compressedSize=%d, " +
                           "encryptedSize=%d, " +
                           "compressionRatio=%.2f, " +
                           "totalExpansion=%.2f, " +
                           "algorithm='%s'}", 
                           originalFileName, originalSize, compressedSize, 
                           encryptedSize, getCompressionRatio(), getTotalExpansion(),
                           compressionAlgorithm);
    }
}