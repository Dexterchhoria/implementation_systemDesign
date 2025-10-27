/**
 * Base62 Encoder/Decoder
 * Uses: a-z (26) + A-Z (26) + 0-9 (10) = 62 characters
 * URL-safe and case-sensitive
 */
public class Base62Encoder {
    private static final String CHARSET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int BASE = CHARSET.length();
    
    /**
     * Encode a number to Base62 string
     * @param num The number to encode
     * @return Base62 encoded string
     */
    public static String encode(long num) {
        if (num == 0) {
            return String.valueOf(CHARSET.charAt(0));
        }
        
        StringBuilder sb = new StringBuilder();
        while (num > 0) {
            int remainder = (int) (num % BASE);
            sb.append(CHARSET.charAt(remainder));
            num = num / BASE;
        }
        
        return sb.reverse().toString();
    }
    
    /**
     * Decode a Base62 string to number
     * @param str The Base62 string
     * @return Decoded number
     */
    public static long decode(String str) {
        long num = 0;
        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);
            int value = CHARSET.indexOf(c);
            if (value == -1) {
                throw new IllegalArgumentException("Invalid character: " + c);
            }
            num = num * BASE + value;
        }
        return num;
    }
    
    /**
     * Calculate maximum URLs for given code length
     * @param length Code length
     * @return Maximum number of URLs
     */
    public static long maxUrls(int length) {
        return (long) Math.pow(BASE, length);
    }
}
