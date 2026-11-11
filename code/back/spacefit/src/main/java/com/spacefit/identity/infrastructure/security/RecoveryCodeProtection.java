package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.domain.recovery.RecoveryCode;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.nio.CharBuffer;
import java.security.SecureRandom;
import java.util.Arrays;

/** Reuses configured salted BCrypt12; low entropy is not turned into a high-entropy secret. */
@Component
public class RecoveryCodeProtection {
    private final PasswordEncoder encoder;
    private final SecureRandom random=new SecureRandom();
    public RecoveryCodeProtection(PasswordEncoder encoder){this.encoder=encoder;}
    public RecoveryCode generateDistinct(String previous) {
        for(int i=0;i<16;i++) {
            RecoveryCode code=RecoveryCode.generate(random);
            try {if(previous==null||!matches(code,previous))return code;}
            catch(RuntimeException|Error failure){code.close();throw failure;}
            code.close();
        }
        throw new IllegalStateException("Recovery secret generation failed safely");
    }
    public String protect(RecoveryCode code) {
        char[] raw=code.copy();try{return encoder.encode(CharBuffer.wrap(raw));}finally{Arrays.fill(raw,'\0');}
    }
    public boolean matches(RecoveryCode code,String encoded) {
        char[] raw=code.copy();try{return encoder.matches(CharBuffer.wrap(raw),encoded);}finally{Arrays.fill(raw,'\0');}
    }
}
