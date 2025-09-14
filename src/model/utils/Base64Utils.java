package model.utils;

import java.util.Base64;

/**
 * Utilitats per a la codificació i descodificació Base64.
 * Proporciona mètodes per convertir dades binàries a text Base64
 * i viceversa, incloent variants URL-safe.
 * 
 * @author Dylan Luigi Canning Garcia
 */
public class Base64Utils {
    
    /**
     * Codifica dades en Base64 estàndard.
     * 
     * @param data Les dades a codificar
     * @return La cadena Base64 resultant
     */
    public static String encode(byte[] data) {
        return Base64.getEncoder().encodeToString(data);
    }
    
    /**
     * Descodifica una cadena Base64 estàndard.
     * 
     * @param base64String La cadena Base64 a descodificar
     * @return Les dades descodificades
     */
    public static byte[] decode(String base64String) {
        return Base64.getDecoder().decode(base64String);
    }
    
    /**
     * Codifica dades en Base64 URL-safe sense padding.
     * 
     * @param data Les dades a codificar
     * @return La cadena Base64 URL-safe resultant
     */
    public static String encodeUrlSafe(byte[] data) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(data);
    }
    
    /**
     * Descodifica una cadena Base64 URL-safe.
     * 
     * @param base64String La cadena Base64 URL-safe a descodificar
     * @return Les dades descodificades
     */
    public static byte[] decodeUrlSafe(String base64String) {
        return Base64.getUrlDecoder().decode(base64String);
    }
    
    /**
     * Verifica si una cadena és Base64 vàlid.
     * 
     * @param str La cadena a verificar
     * @return true si la cadena és Base64 vàlid
     */
    public static boolean isValidBase64(String str) {
        try {
            Base64.getDecoder().decode(str);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    
    /**
     * Formata una cadena Base64 amb salts de línia per a millor llegibilitat.
     * 
     * @param base64String La cadena Base64 a formatar
     * @param lineLength La longitud màxima de cada línia
     * @return La cadena Base64 formatada amb salts de línia
     */
    public static String formatBase64(String base64String, int lineLength) {
        if (lineLength <= 0) {
            return base64String;
        }
        
        StringBuilder formatted = new StringBuilder();
        for (int i = 0; i < base64String.length(); i += lineLength) {
            int end = Math.min(i + lineLength, base64String.length());
            formatted.append(base64String, i, end);
            if (end < base64String.length()) {
                formatted.append(System.lineSeparator());
            }
        }
        return formatted.toString();
    }
}