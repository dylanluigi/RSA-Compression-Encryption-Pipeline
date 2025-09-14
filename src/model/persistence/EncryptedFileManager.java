package model.persistence;

import model.data.EncryptedData;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Gestor per a l'emmagatzematge i recúperació de fitxers xifrats.
 * Proporciona funcionalitats per guardar, carregar i gestionar fitxers xifrats
 * en ubicacions gestionades i personalitzades.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class EncryptedFileManager {
    private static final String ENCRYPTED_FILES_DIRECTORY = "encrypted_files";
    private static final String ENCRYPTED_FILE_EXTENSION = ".enc";
    
    /**
     * Constructor que crea el directori de fitxers xifrats si no existeix.
     */
    public EncryptedFileManager() {
        createEncryptedFilesDirectory();
    }
    
    /**
     * Guarda dades xifrades en un fitxer al camí especificat.
     * 
     * @param encryptedData Les dades xifrades a guardar
     * @param filePath El camí on guardar el fitxer
     * @throws IOException Si hi ha errors en escriure el fitxer
     */
    public void saveEncryptedFile(EncryptedData encryptedData, String filePath) throws IOException {
        Path outputPath = Paths.get(filePath);
        
        if (!filePath.endsWith(ENCRYPTED_FILE_EXTENSION)) {
            outputPath = Paths.get(filePath + ENCRYPTED_FILE_EXTENSION);
        }
        
        try (FileOutputStream fos = new FileOutputStream(outputPath.toFile());
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(encryptedData);
        }
    }
    
    /**
     * Carrega dades xifrades des d'un fitxer al camí especificat.
     * 
     * @param filePath El camí del fitxer a carregar
     * @return Les dades xifrades carregades
     * @throws IOException Si hi ha errors en llegir el fitxer
     * @throws ClassNotFoundException Si no es pot deserialitzar l'objecte
     */
    public EncryptedData loadEncryptedFile(String filePath) throws IOException, ClassNotFoundException {
        Path inputPath = Paths.get(filePath);
        
        if (!Files.exists(inputPath)) {
            throw new FileNotFoundException("Encrypted file not found: " + filePath);
        }
        
        try (FileInputStream fis = new FileInputStream(inputPath.toFile());
             ObjectInputStream ois = new ObjectInputStream(fis)) {
            return (EncryptedData) ois.readObject();
        }
    }
    
    /**
     * Guarda dades xifrades en la ubicació gestionada per defecte.
     * 
     * @param encryptedData Les dades xifrades a guardar
     * @param filename El nom del fitxer (sense extensió)
     * @throws IOException Si hi ha errors en escriure el fitxer
     */
    public void saveToManagedLocation(EncryptedData encryptedData, String filename) throws IOException {
        String sanitizedName = sanitizeFilename(filename);
        Path outputPath = Paths.get(ENCRYPTED_FILES_DIRECTORY, sanitizedName + ENCRYPTED_FILE_EXTENSION);
        
        try (FileOutputStream fos = new FileOutputStream(outputPath.toFile());
             ObjectOutputStream oos = new ObjectOutputStream(fos)) {
            oos.writeObject(encryptedData);
        }
    }
    
    /**
     * Carrega dades xifrades des de la ubicació gestionada.
     * 
     * @param filename El nom del fitxer (sense extensió)
     * @return Les dades xifrades carregades
     * @throws IOException Si hi ha errors en llegir el fitxer
     * @throws ClassNotFoundException Si no es pot deserialitzar l'objecte
     */
    public EncryptedData loadFromManagedLocation(String filename) throws IOException, ClassNotFoundException {
        String sanitizedName = sanitizeFilename(filename);
        Path inputPath = Paths.get(ENCRYPTED_FILES_DIRECTORY, sanitizedName + ENCRYPTED_FILE_EXTENSION);
        
        if (!Files.exists(inputPath)) {
            throw new FileNotFoundException("Encrypted file not found: " + filename);
        }
        
        try (FileInputStream fis = new FileInputStream(inputPath.toFile());
             ObjectInputStream ois = new ObjectInputStream(fis)) {
            return (EncryptedData) ois.readObject();
        }
    }
    
    /**
     * Llista tots els fitxers xifrats en la ubicació gestionada.
     * 
     * @return Un array amb els noms dels fitxers (sense extensió)
     */
    public String[] listManagedFiles() {
        File encryptedDir = new File(ENCRYPTED_FILES_DIRECTORY);
        String[] files = encryptedDir.list((dir, name) -> name.endsWith(ENCRYPTED_FILE_EXTENSION));
        
        if (files == null) {
            return new String[0];
        }
        
        for (int i = 0; i < files.length; i++) {
            files[i] = files[i].replace(ENCRYPTED_FILE_EXTENSION, "");
        }
        
        return files;
    }
    
    /**
     * Elimina un fitxer xifrat de la ubicació gestionada.
     * 
     * @param filename El nom del fitxer a eliminar (sense extensió)
     * @throws IOException Si hi ha errors en eliminar el fitxer
     */
    public void deleteManagedFile(String filename) throws IOException {
        String sanitizedName = sanitizeFilename(filename);
        Path filePath = Paths.get(ENCRYPTED_FILES_DIRECTORY, sanitizedName + ENCRYPTED_FILE_EXTENSION);
        Files.deleteIfExists(filePath);
    }
    
    /**
     * Obté la mida d'un fitxer xifrat en la ubicació gestionada.
     * 
     * @param filename El nom del fitxer (sense extensió)
     * @return La mida del fitxer en bytes
     * @throws IOException Si hi ha errors en llegir la informació del fitxer
     */
    public long getManagedFileSize(String filename) throws IOException {
        String sanitizedName = sanitizeFilename(filename);
        Path filePath = Paths.get(ENCRYPTED_FILES_DIRECTORY, sanitizedName + ENCRYPTED_FILE_EXTENSION);
        
        if (!Files.exists(filePath)) {
            throw new FileNotFoundException("File not found: " + filename);
        }
        
        return Files.size(filePath);
    }
    
    /**
     * Crea el directori de fitxers xifrats si no existeix.
     */
    private void createEncryptedFilesDirectory() {
        File encryptedDir = new File(ENCRYPTED_FILES_DIRECTORY);
        if (!encryptedDir.exists()) {
            encryptedDir.mkdirs();
        }
    }
    
    /**
     * Sanititza un nom de fitxer eliminant caràcters no vàlids.
     * 
     * @param filename El nom de fitxer a sanititzar
     * @return El nom de fitxer sanititzat
     */
    private String sanitizeFilename(String filename) {
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}