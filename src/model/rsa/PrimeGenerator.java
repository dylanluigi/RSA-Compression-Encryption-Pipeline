package model.rsa;

import java.math.BigInteger;
import java.security.SecureRandom;

/**
 * Generador de nombres primers per a l'algoritme RSA.
 * Utilitza l'algoritme de Miller-Rabin per generar nombres primers
 * criptogràficament segurs.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class PrimeGenerator {
    private final SecureRandom random;
    private final int certainty;
    
    /**
     * Constructor per defecte amb certesa alta (100).
     */
    public PrimeGenerator() {
        this.random = new SecureRandom();
        this.certainty = 100;
    }
    
    /**
     * Constructor amb certesa personalitzada.
     * 
     * @param certainty El nivell de certesa per als tests de primalitat
     */
    public PrimeGenerator(int certainty) {
        this.random = new SecureRandom();
        this.certainty = certainty;
    }
    
    /**
     * Genera un nombre primer amb la longitud de bits especificada.
     * 
     * @param bitLength La longitud en bits del primer a generar
     * @return Un nombre primer probable
     */
    public BigInteger generatePrime(int bitLength) {
        return BigInteger.probablePrime(bitLength, random);
    }
    
    /**
     * Genera un parell de nombres primers diferents.
     * 
     * @param bitLength La longitud en bits dels primers a generar
     * @return Un array amb dos nombres primers diferents
     */
    public BigInteger[] generatePrimePair(int bitLength) {
        BigInteger p = generatePrime(bitLength);
        BigInteger q;
        
        do {
            q = generatePrime(bitLength);
        } while (p.equals(q));
        
        return new BigInteger[]{p, q};
    }
    
    /**
     * Comprova si un nombre és probablement primer.
     * 
     * @param number El nombre a comprovar
     * @return true si el nombre és probablement primer
     */
    public boolean isPrime(BigInteger number) {
        return number.isProbablePrime(certainty);
    }
    
    /**
     * Genera un nombre coprimer amb phi (funció d'Euler).
     * Primer intenta utilitzar l'exponent estàndard 65537.
     * 
     * @param phi El valor de la funció d'Euler
     * @return Un nombre coprimer amb phi
     */
    public BigInteger generateCoPrime(BigInteger phi) {
        BigInteger e = new BigInteger("65537");
        
        if (phi.gcd(e).equals(BigInteger.ONE) && e.compareTo(phi) < 0) {
            return e;
        }
        
        do {
            e = new BigInteger(phi.bitLength() - 1, random);
        } while (!phi.gcd(e).equals(BigInteger.ONE) || e.compareTo(phi) >= 0 || e.compareTo(BigInteger.ONE) <= 0);
        
        return e;
    }
}