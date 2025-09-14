package model.data;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Classe que representa les dades d'un fitxer amb informació associada.
 * Inclou les dades del fitxer, metadades i funcionalitats per a la verificació d'integritat.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class FileData implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final String fileName;
    private final String filePath;
    private final byte[] data;
    private final long fileSize;
    private final String checksum;
    private final long timestamp;
    
    /**
     * Constructor que crea FileData a partir d'un fitxer existent.
     * 
     * @param file El fitxer a llegir
     * @throws IOException Si hi ha errors en llegir el fitxer
     */
    public FileData(File file) throws IOException {
        this.fileName = file.getName();
        this.filePath = file.getAbsolutePath();
        this.data = Files.readAllBytes(file.toPath());
        this.fileSize = file.length();
        this.checksum = calculateChecksum(this.data);
        this.timestamp = System.currentTimeMillis();
    }
    
    /**
     * Constructor que crea FileData a partir de dades en memòria.
     * 
     * @param fileName El nom del fitxer
     * @param data Les dades del fitxer
     */
    public FileData(String fileName, byte[] data) {
        this.fileName = fileName;
        this.filePath = null;
        this.data = data.clone();
        this.fileSize = data.length;
        this.checksum = calculateChecksum(this.data);
        this.timestamp = System.currentTimeMillis();
    }
    
    /**
     * Obté el nom del fitxer.
     * 
     * @return El nom del fitxer
     */
    public String getFileName() {
        return fileName;
    }
    
    /**
     * Obté el camí del fitxer.
     * 
     * @return El camí del fitxer o null si no prové d'un fitxer
     */
    public String getFilePath() {
        return filePath;
    }
    
    /**
     * Obté les dades del fitxer.
     * 
     * @return Una còpia de les dades del fitxer
     */
    public byte[] getData() {
        return data.clone();
    }
    
    /**
     * Obté la mida del fitxer.
     * 
     * @return La mida del fitxer en bytes
     */
    public long getFileSize() {
        return fileSize;
    }
    
    /**
     * Obté el checksum SHA-256 del fitxer.
     * 
     * @return El checksum del fitxer
     */
    public String getChecksum() {
        return checksum;
    }
    
    /**
     * Obté la marca de temps de creació.
     * 
     * @return La marca de temps en mil·lisegons
     */
    public long getTimestamp() {
        return timestamp;
    }
    
    /**
     * Guarda les dades en un fitxer especificat pel camí.
     * 
     * @param outputPath El camí on guardar el fitxer
     * @throws IOException Si hi ha errors en escriure el fitxer
     */
    public void saveToFile(String outputPath) throws IOException {
        Path path = Paths.get(outputPath);
        Files.write(path, data);
    }
    
    /**
     * Guarda les dades en un fitxer especificat.
     * 
     * @param outputFile El fitxer on guardar les dades
     * @throws IOException Si hi ha errors en escriure el fitxer
     */
    public void saveToFile(File outputFile) throws IOException {
        Files.write(outputFile.toPath(), data);
    }
    
    /**
     * Verifica la integritat de les dades comparant el checksum.
     * 
     * @return true si la integritat és correcta
     */
    public boolean verifyIntegrity() {
        return checksum.equals(calculateChecksum(data));
    }
    
    /**
     * Calcula el checksum SHA-256 de les dades.
     * 
     * @param data Les dades per calcular el checksum
     * @return El checksum en format hexadecimal
     */
    private String calculateChecksum(byte[] data) {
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
            
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
    
    @Override
    public String toString() {
        return String.format("FileData{fileName='%s', size=%d bytes, checksum='%s'}", 
                           fileName, fileSize, checksum.substring(0, 8) + "...");
    }
}