package model.rsa;

import java.io.Serializable;
import java.math.BigInteger;

/**
 * Classe que representa una clau privada RSA.
 * Conté l'exponent privat (d) i el mòdul (n) necessaris
 * per al desxifrat de dades.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class RSAPrivateKey implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final BigInteger d;
    private final BigInteger n;
    
    /**
     * Constructor per crear una clau privada RSA.
     * 
     * @param d L'exponent privat
     * @param n El mòdul (n = p * q)
     */
    public RSAPrivateKey(BigInteger d, BigInteger n) {
        this.d = d;
        this.n = n;
    }
    
    /**
     * Obté l'exponent privat.
     * 
     * @return L'exponent privat (d)
     */
    public BigInteger getD() {
        return d;
    }
    
    /**
     * Obté el mòdul.
     * 
     * @return El mòdul (n = p * q)
     */
    public BigInteger getN() {
        return n;
    }
    
    @Override
    public String toString() {
        return String.format("Private Key (d=%s, n=%s)", d.toString(16), n.toString(16));
    }
}
