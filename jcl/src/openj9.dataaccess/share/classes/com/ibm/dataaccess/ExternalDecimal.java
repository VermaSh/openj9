package com.ibm.dataaccess;

import com.ibm.dataaccess.CommonData.ExternalDecimalSignLocation;
import com.ibm.dataaccess.CommonData.SignLocation;

public class ExternalDecimal {
    /**
     * Private constructor, class contains only static methods.
     */
    private ExternalDecimal() {
        super();
    }

    /**
     * Checks the validity of a External Decimal, return code indicating the status of the External Decimal.
     *
     * @param byteArray
     *            the source container array
     * @param offset
     *            starting offset of the External Decimal
     * @param precision
     *            precision of the External Decimal. Maximum valid precision is 253
     * @param ignoreHighNibbleForEvenPrecision
     *            if true, ignore to check if the top nibble (first 4 bits) of the input is an invalid sign value in the
     *            case of even precision
     * @param canOverwriteHighNibbleForEvenPrecision
     *            if true, change the high nibble to a zero in case of even precision
     * @return the condition code: 0 All digit codes and the sign valid 1 Sign invalid 2 At least one digit code invalid
     *         3 Sign invalid and at least one digit code invalid
     *
     * @throws NullPointerException
     *             if <code>byteArray</code> is null
     * @throws ArrayIndexOutOfBoundsException
     *             if an invalid array access occurs
     */
    public static int checkExternalDecimal(byte[] byteArray, int offset,
            int precision, boolean ignoreHighNibbleForEvenPrecision,
            boolean canOverwriteHighNibbleForEvenPrecision, ExternalDecimalSignLocation decimalType) {
        if ((offset + (CommonData.getExternalByteCounts(precision, sign_sepate)) > byteArray.length) || (offset < 0))
            throw new ArrayIndexOutOfBoundsException("Array access index out of bounds. " +
                "checkPackedDecimal is trying to access byteArray[" + offset + "] to byteArray[" + (offset + (precision / 2)) + "]" +
                " but valid indices are from 0 to " + (byteArray.length - 1) + ".");
    
        if (precision < 1 || (precision == 1 && (decimalType == ExternalDecimalSignLocation.SEPARATE_TRAILING || decimalType == ExternalDecimalSignLocation.SEPARATE_LEADING)))
            throw new IllegalArgumentException("Illegal Precision.");

        return checkExternalDecimal_(byteArray, offset, precision,
                ignoreHighNibbleForEvenPrecision, canOverwriteHighNibbleForEvenPrecision);
    }

    public static int checkExternalDecimal_(byte[] byteArray, int offset,
        int precision, boolean ignoreHighNibbleForEvenPrecision,
        boolean canOverwriteHighNibbleForEvenPrecision,
        ExternalDecimalSignLocation decimalType) {

        int returnCode = 0;
        int startIndex = offset;
        int endIndex = startIndex + precision - 1;
        boolean isSignEmbedded = false;
        byte signByte = (byte)0xff;
        switch (decimalType) {
            case EMBEDDED_TRAILING:
                isSignEmbedded = true;
            case SEPARATE_TRAILING:
                signByte = byteArray[endIndex];
                break;
            case EMBEDDED_LEADING:
                isSignEmbedded = true;
            case SEPARATE_LEADING:
                signByte = byteArray[startIndex];
                break;
        }

        // Check if zone code and digits are valid
        int i;
        for (i = startIndex; byteArray[i] == (byte) 0x00; i++);

        for (; i <= endIndex && returnCode < 2; i++) {
            if (byteArray[i] == signByte) continue;
            if ((byteArray[i] & (byte)CommonData.LOWER_NIBBLE_MASK & 0xF0) > 0x09
                || (byteArray[i] & (byte)CommonData.HIGHER_NIBBLE_MASK & 0xF0) != 0xF0) {
                returnCode = 2;
            }
        }

        // Check digit nibble embedded in sign byte
        if (returnCode < 2 && isSignEmbedded && (signByte & (byte)CommonData.LOWER_NIBBLE_MASK & 0xF0) > 0x09) {
            returnCode = 2;
        }

        // Compare sign code to prefered and alternate representations
        if ((!isSignEmbedded && signByte != CommonData.EXTERNAL_SIGN_MINUS && signByte != CommonData.EXTERNAL_SIGN_PLUS) // sign separate
            || (isSignEmbedded && (signByte & (byte)CommonData.HIGHER_NIBBLE_MASK & 0xFF) < 0x90)   // sign embedded
            ) {
            ++returnCode;
            }

        return returnCode;
        }
}
