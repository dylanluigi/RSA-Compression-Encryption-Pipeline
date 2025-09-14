package model.persistence;

import model.rsa.RSAKeyPair;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;

/**
 * Gestor per a l'emmagatzematge segur de claus RSA.
 * Proporciona funcionalitats per guardar, carregar i gestionar parells de claus
 * amb xifrat per contrasenya.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class KeyManager {
    private static final String KEYS_DIRECTORY = "keys";
    private static final String KEY_FILE_EXTENSION = ".key";
    private static final String PUBLIC_KEY_EXTENSION = ".pub";
    private static final String PRIVATE_KEY_EXTENSION = ".priv";
    private static final String ALGORITHM = "AES";
    
    /**
     * Constructor que crea el directori de claus si no existeix.
     */
    public KeyManager() {
        createKeysDirectory();
    }
    
    /**
     * Guarda un parell de claus xifrat amb contrasenya.
     * 
     * @param alias L'alîas per identificar el parell de claus
     * @param keyPair El parell de claus a guardar
     * @param password La contrasenya per xifrar les claus
     * @throws Exception Si hi ha errors en guardar les claus
     */
    public void saveKeyPair(String alias, RSAKeyPair keyPair, String password) throws Exception {
        Path keyPath = getKeyPath(alias);
        
        byte[] keyData = serializeKeyPair(keyPair);
        byte[] encryptedData = encryptData(keyData, password);
        
        Files.write(keyPath, encryptedData);
    }
    
    /**
     * Carrega un parell de claus xifrat amb contrasenya.
     * 
     * @param alias L'alîas del parell de claus
     * @param password La contrasenya per desxifrar les claus
     * @return El parell de claus carregat
     * @throws Exception Si hi ha errors en carregar les claus
     */
    public RSAKeyPair loadKeyPair(String alias, String password) throws Exception {
        Path keyPath = getKeyPath(alias);
        
        if (!Files.exists(keyPath)) {
            throw new FileNotFoundException("Key file not found: " + alias);
        }
        
        byte[] encryptedData = Files.readAllBytes(keyPath);
        byte[] keyData = decryptData(encryptedData, password);
        
        return deserializeKeyPair(keyData);
    }
    
    /**
     * Comprova si existeix un parell de claus amb l'alîas especificat.
     * 
     * @param alias L'alîas a comprovar
     * @return true si existeix el parell de claus
     */
    public boolean keyExists(String alias) {
        return Files.exists(getKeyPath(alias));
    }
    
    /**
     * Elimina un parell de claus.
     * 
     * @param alias L'alîas del parell de claus a eliminar
     * @return true si s'ha eliminat el fitxer
     * @throws IOException Si hi ha errors en eliminar el fitxer
     */
    public boolean deleteKey(String alias) throws IOException {
        Path keyPath = getKeyPath(alias);
        return Files.deleteIfExists(keyPath);
    }
    
    /**
     * Llista tots els alîas de claus guardades.
     * 
     * @return Un array amb els alîas de les claus
     */
    public String[] listKeys() {
        File keysDir = new File(KEYS_DIRECTORY);
        String[] files = keysDir.list((dir, name) -> name.endsWith(KEY_FILE_EXTENSION));
        
        if (files == null) {
            return new String[0];
        }
        
        for (int i = 0; i < files.length; i++) {
            files[i] = files[i].replace(KEY_FILE_EXTENSION, "");
        }
        
        return files;
    }
    
    /**
     * Crea el directori de claus si no existeix.
     */
    private void createKeysDirectory() {
        File keysDir = new File(KEYS_DIRECTORY);
        if (!keysDir.exists()) {
            keysDir.mkdirs();
        }
    }
    
    /**
     * Obté el camí del fitxer de clau combinada.
     * 
     * @param alias L'alîas de la clau
     * @return El camí del fitxer
     */
    private Path getKeyPath(String alias) {
        return Paths.get(KEYS_DIRECTORY, alias + KEY_FILE_EXTENSION);
    }
    
    /**
     * Obté el camí del fitxer de clau pública.
     * 
     * @param alias L'alîas de la clau
     * @return El camí del fitxer de clau pública
     */
    private Path getPublicKeyPath(String alias) {
        return Paths.get(KEYS_DIRECTORY, alias + PUBLIC_KEY_EXTENSION);
    }
    
    /**
     * Obté el camí del fitxer de clau privada.
     * 
     * @param alias L'alîas de la clau
     * @return El camí del fitxer de clau privada
     */
    private Path getPrivateKeyPath(String alias) {
        return Paths.get(KEYS_DIRECTORY, alias + PRIVATE_KEY_EXTENSION);
    }
    
    /**
     * Serialitza un parell de claus a bytes.
     * 
     * @param keyPair El parell de claus a serialitzar
     * @return Els bytes serialitzats
     * @throws IOException Si hi ha errors en la serialització
     */
    private byte[] serializeKeyPair(RSAKeyPair keyPair) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(keyPair);
        oos.close();
        return baos.toByteArray();
    }
    
    /**
     * Deserialitza un parell de claus des de bytes.
     * 
     * @param data Els bytes a deserialitzar
     * @return El parell de claus deserialitzat
     * @throws IOException Si hi ha errors en la deserialització
     * @throws ClassNotFoundException Si no es troba la classe
     */
    private RSAKeyPair deserializeKeyPair(byte[] data) throws IOException, ClassNotFoundException {
        ByteArrayInputStream bais = new ByteArrayInputStream(data);
        ObjectInputStream ois = new ObjectInputStream(bais);
        RSAKeyPair keyPair = (RSAKeyPair) ois.readObject();
        ois.close();
        return keyPair;
    }
    
    /**
     * Guarda el parell de claus en fitxers separats (clau pública i privada).
     * 
     * @param alias L'alîas per identificar el parell de claus
     * @param keyPair El parell de claus a guardar
     * @param password La contrasenya per xifrar la clau privada
     * @throws Exception Si hi ha errors en guardar les claus
     */
    public void saveKeyPairSeparately(String alias, RSAKeyPair keyPair, String password) throws Exception {
        // Save public key (unencrypted - it's meant to be shared)
        byte[] publicKeyData = serializePublicKey(keyPair.getPublicKey());
        Files.write(getPublicKeyPath(alias), publicKeyData);
        
        // Save private key (encrypted with password)
        byte[] privateKeyData = serializePrivateKey(keyPair.getPrivateKey());
        byte[] encryptedPrivateKey = encryptData(privateKeyData, password);
        Files.write(getPrivateKeyPath(alias), encryptedPrivateKey);
    }
    
    /**
     * Carrega un parell de claus des de fitxers separats.
     * 
     * @param alias L'alîas del parell de claus
     * @param password La contrasenya per desxifrar la clau privada
     * @return El parell de claus carregat
     * @throws Exception Si hi ha errors en carregar les claus
     */
    public RSAKeyPair loadKeyPairFromSeparateFiles(String alias, String password) throws Exception {
        // Load public key (unencrypted)
        byte[] publicKeyData = Files.readAllBytes(getPublicKeyPath(alias));
        model.rsa.RSAPublicKey publicKey = deserializePublicKey(publicKeyData);
        
        // Load private key (encrypted)
        byte[] encryptedPrivateKey = Files.readAllBytes(getPrivateKeyPath(alias));
        byte[] privateKeyData = decryptData(encryptedPrivateKey, password);
        model.rsa.RSAPrivateKey privateKey = deserializePrivateKey(privateKeyData);
        
        // Reconstruct the key pair
        return new RSAKeyPair(publicKey, privateKey);
    }
    
    /**
     * Comprova si existeixen fitxers de claus separats per a l'alîas especificat.
     * 
     * @param alias L'alîas a comprovar
     * @return true si existeixen els fitxers de clau pública i privada
     */
    public boolean separateKeysExist(String alias) {
        return Files.exists(getPublicKeyPath(alias)) && Files.exists(getPrivateKeyPath(alias));
    }
    
    /**
     * Llista tots els alîas de claus guardades (suporta ambdos formats).
     * 
     * @return Una llista amb els alîas de les claus guardades
     */
    public List<String> listSavedKeys() {
        List<String> keyAliases = new ArrayList<>();
        
        try {
            Path keysDir = Paths.get(KEYS_DIRECTORY);
            if (!Files.exists(keysDir)) {
                return keyAliases; // Return empty list if directory doesn't exist
            }
            
            // Check for combined .key files
            Files.list(keysDir)
                .filter(path -> path.toString().endsWith(KEY_FILE_EXTENSION))
                .forEach(path -> {
                    String fileName = path.getFileName().toString();
                    String alias = fileName.substring(0, fileName.length() - KEY_FILE_EXTENSION.length());
                    if (!keyAliases.contains(alias)) {
                        keyAliases.add(alias);
                    }
                });
            
            // Check for separate .pub/.priv files
            Files.list(keysDir)
                .filter(path -> path.toString().endsWith(PUBLIC_KEY_EXTENSION))
                .forEach(path -> {
                    String fileName = path.getFileName().toString();
                    String alias = fileName.substring(0, fileName.length() - PUBLIC_KEY_EXTENSION.length());
                    // Only add if corresponding private key exists
                    if (Files.exists(getPrivateKeyPath(alias)) && !keyAliases.contains(alias)) {
                        keyAliases.add(alias);
                    }
                });
                
        } catch (IOException e) {
            System.err.println("Error listing saved keys: " + e.getMessage());
        }
        
        return keyAliases;
    }
    
    /**
     * Obté informació detallada sobre una clau guardada.
     * 
     * @param alias L'alîas de la clau
     * @return La informació de la clau o null si no existeix
     */
    public KeyInfo getKeyInfo(String alias) {
        try {
            Path keyPath = getKeyPath(alias);
            Path publicKeyPath = getPublicKeyPath(alias);
            Path privateKeyPath = getPrivateKeyPath(alias);
            
            boolean hasCombo = Files.exists(keyPath);
            boolean hasSeparate = Files.exists(publicKeyPath) && Files.exists(privateKeyPath);
            
            if (!hasCombo && !hasSeparate) {
                return null;
            }
            
            // Get file creation time
            long createdTime = 0;
            String fileFormat = "";
            
            if (hasSeparate) {
                createdTime = Files.getLastModifiedTime(publicKeyPath).toMillis();
                fileFormat = "Separats (.pub/.priv)";
            } else if (hasCombo) {
                createdTime = Files.getLastModifiedTime(keyPath).toMillis();
                fileFormat = "Combinat (.key)";
            }
            
            // Try to load the key to get key size (without password for public info)
            int keySize = 0;
            if (hasSeparate) {
                try {
                    byte[] publicKeyData = Files.readAllBytes(publicKeyPath);
                    model.rsa.RSAPublicKey publicKey = deserializePublicKey(publicKeyData);
                    keySize = publicKey.getN().bitLength();
                } catch (Exception e) {
                    keySize = 0; // Unable to determine
                }
            }
            
            return new KeyInfo(alias, keySize, createdTime, fileFormat);
            
        } catch (IOException e) {
            return null;
        }
    }
    
    /**
     * Classe interna per mantenir informació sobre les claus.
     */
    public static class KeyInfo {
        public final String alias;
        public final int keySize;
        public final long createdTime;
        public final String format;
        
        public KeyInfo(String alias, int keySize, long createdTime, String format) {
            this.alias = alias;
            this.keySize = keySize;
            this.createdTime = createdTime;
            this.format = format;
        }
    }
    
    
    /**
     * Xifra dades amb una contrasenya utilitzant AES.
     * 
     * @param data Les dades a xifrar
     * @param password La contrasenya per al xifrat
     * @return Les dades xifrades
     * @throws Exception Si hi ha errors en el xifrat
     */
    private byte[] encryptData(byte[] data, String password) throws Exception {
        SecretKeySpec secretKey = createSecretKey(password);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return cipher.doFinal(data);
    }
    
    /**
     * Desxifra dades amb una contrasenya utilitzant AES.
     * 
     * @param encryptedData Les dades xifrades
     * @param password La contrasenya per al desxifrat
     * @return Les dades desxifrades
     * @throws Exception Si hi ha errors en el desxifrat
     */
    private byte[] decryptData(byte[] encryptedData, String password) throws Exception {
        SecretKeySpec secretKey = createSecretKey(password);
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        return cipher.doFinal(encryptedData);
    }
    
    /**
     * Crea una clau secreta AES a partir d'una contrasenya.
     * 
     * @param password La contrasenya base
     * @return La clau secreta generada
     * @throws Exception Si hi ha errors en la generació de la clau
     */
    private SecretKeySpec createSecretKey(String password) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(password.getBytes("UTF-8"));
        byte[] key = Arrays.copyOf(hash, 16);
        return new SecretKeySpec(key, ALGORITHM);
    }
    
    /**
     * Serialitza una clau pública a bytes.
     * 
     * @param publicKey La clau pública a serialitzar
     * @return Els bytes serialitzats
     * @throws IOException Si hi ha errors en la serialització
     */
    private byte[] serializePublicKey(model.rsa.RSAPublicKey publicKey) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(publicKey);
        oos.close();
        return baos.toByteArray();
    }
    
    /**
     * Serialitza una clau privada a bytes.
     * 
     * @param privateKey La clau privada a serialitzar
     * @return Els bytes serialitzats
     * @throws IOException Si hi ha errors en la serialització
     */
    private byte[] serializePrivateKey(model.rsa.RSAPrivateKey privateKey) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(privateKey);
        oos.close();
        return baos.toByteArray();
    }
    
    /**
     * Deserialitza una clau pública des de bytes.
     * 
     * @param data Els bytes a deserialitzar
     * @return La clau pública deserialitzada
     * @throws IOException Si hi ha errors en la deserialització
     * @throws ClassNotFoundException Si no es troba la classe
     */
    private model.rsa.RSAPublicKey deserializePublicKey(byte[] data) throws IOException, ClassNotFoundException {
        ByteArrayInputStream bais = new ByteArrayInputStream(data);
        ObjectInputStream ois = new ObjectInputStream(bais);
        model.rsa.RSAPublicKey publicKey = (model.rsa.RSAPublicKey) ois.readObject();
        ois.close();
        return publicKey;
    }
    
    /**
     * Deserialitza una clau privada des de bytes.
     * 
     * @param data Els bytes a deserialitzar
     * @return La clau privada deserialitzada
     * @throws IOException Si hi ha errors en la deserialització
     * @throws ClassNotFoundException Si no es troba la classe
     */
    private model.rsa.RSAPrivateKey deserializePrivateKey(byte[] data) throws IOException, ClassNotFoundException {
        ByteArrayInputStream bais = new ByteArrayInputStream(data);
        ObjectInputStream ois = new ObjectInputStream(bais);
        model.rsa.RSAPrivateKey privateKey = (model.rsa.RSAPrivateKey) ois.readObject();
        ois.close();
        return privateKey;
    }
}