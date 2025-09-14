package model.rsa;

import java.math.BigInteger;
import java.io.Serializable;

/**
 * Classe que representa un parell de claus RSA (pública i privada).
 * Conté tant la clau pública com la clau privada generades a partir
 * dels mateixos paràmetres p, q, i e.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class RSAKeyPair implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final RSAPublicKey publicKey;
    private final RSAPrivateKey privateKey;
    private final int keySize;
    private final long generationTime;
    
    /**
     * Constructor que genera un parell de claus a partir dels paràmetres RSA.
     * 
     * @param p El primer nombre primer
     * @param q El segon nombre primer
     * @param e L'exponent públic
     */
    public RSAKeyPair(BigInteger p, BigInteger q, BigInteger e) {
        long startTime = System.currentTimeMillis();
        
        BigInteger n = p.multiply(q);
        BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
        BigInteger d = e.modInverse(phi);
        
        this.publicKey = new RSAPublicKey(e, n);
        this.privateKey = new RSAPrivateKey(d, n);
        this.keySize = n.bitLength();
        this.generationTime = System.currentTimeMillis() - startTime;
    }
    
    /**
     * Constructor per reconstruir un parell de claus a partir de claus separades.
     * 
     * @param publicKey La clau pública
     * @param privateKey La clau privada
     */
    public RSAKeyPair(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
        this.publicKey = publicKey;
        this.privateKey = privateKey;
        this.keySize = publicKey.getN().bitLength();
        this.generationTime = 0; // Desconegut per a claus reconstruïdes
    }
    
    /**
     * Obté la clau pública del parell.
     * 
     * @return La clau pública
     */
    public RSAPublicKey getPublicKey() {
        return publicKey;
    }
    
    /**
     * Obté la clau privada del parell.
     * 
     * @return La clau privada
     */
    public RSAPrivateKey getPrivateKey() {
        return privateKey;
    }
    
    /**
     * Obté la mida de la clau en bits.
     * 
     * @return La mida de la clau en bits
     */
    public int getKeySize() {
        return keySize;
    }
    
    /**
     * Obté el temps que va trigar a generar-se el parell de claus.
     * 
     * @return El temps de generació en mil·lisegons
     */
    public long getGenerationTime() {
        return generationTime;
    }
    
    @Override
    public String toString() {
        return String.format("RSAKeyPair{keySize=%d bits, generationTime=%d ms}", keySize, generationTime);
    }
}

