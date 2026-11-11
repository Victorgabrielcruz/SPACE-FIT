package com.spacefit.identity.domain.recovery;

import com.spacefit.identity.domain.DomainValidationException;
import java.security.SecureRandom;
import java.util.Arrays;

/** Ephemeral secret; never a persistence DTO or a loggable String. */
public final class RecoveryCode implements AutoCloseable {
    private final char[] value;
    private boolean closed;
    public RecoveryCode(char[] value) {
        if(value==null || value.length!=8) throw new DomainValidationException("Eight decimal digits required");
        for(char c:value) if(c<'0'||c>'9') throw new DomainValidationException("Eight decimal digits required");
        this.value=value.clone();
    }
    public static RecoveryCode generate(SecureRandom random) {
        char[] value=new char[8];
        try {for(int i=0;i<value.length;i++) value[i]=(char)('0'+random.nextInt(10));return new RecoveryCode(value);}
        finally {Arrays.fill(value,'\0');}
    }
    public char[] copy() {if(closed) throw new IllegalStateException("Recovery secret closed");return value.clone();}
    @Override public void close() {Arrays.fill(value,'\0');closed=true;}
    @Override public String toString() {return "RecoveryCode[REDACTED]";}
}
