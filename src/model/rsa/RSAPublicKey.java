package model.rsa;

import java.io.Serializable;
import java.math.BigInteger;

/**
 * Classe que representa una clau pública RSA.
 * Conté l'exponent públic (e) i el mòdul (n) necessaris
 * per al xifrat de dades.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class RSAPublicKey implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private final BigInteger e;
    private final BigInteger n;
    
    /**
     * Constructor per crear una clau pública RSA.
     * 
     * @param e L'exponent públic
     * @param n El mòdul (n = p * q)
     */
    public RSAPublicKey(BigInteger e, BigInteger n) {
        this.e = e;
        this.n = n;
    }
    
    /**
     * Obté l'exponent públic.
     * 
     * @return L'exponent públic (e)
     */
    public BigInteger getE() {
        return e;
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
        return String.format("Public Key (e=%s, n=%s)", e.toString(16), n.toString(16));
    }
}
