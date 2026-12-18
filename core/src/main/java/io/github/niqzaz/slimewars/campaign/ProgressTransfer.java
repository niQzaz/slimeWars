package io.github.niqzaz.slimewars.campaign;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.CRC32;

/** Explicit offline transfer. CRC detects accidental truncation, not authentication. */
public final class ProgressTransfer {
    static final String PREFIX="SLIMEWARS-1:";
    static final int MAX_LENGTH=4096;
    private ProgressTransfer() {}

    public static String encode(CampaignProgress progress) {
        String payload=ProgressCodec.encode(progress);
        return PREFIX+checksum(payload)+":"+payload;
    }

    static ProgressCodec.Load decode(String code) {
        if (code==null || code.length()>MAX_LENGTH) return invalid();
        String value=code.trim();
        if(!value.startsWith(PREFIX)) return invalid();
        int sep=PREFIX.length()+8;
        if(value.length()<=sep || value.charAt(sep)!=':') return invalid();
        String payload=value.substring(sep+1);
        if(!value.substring(PREFIX.length(),sep).equals(checksum(payload)) || payload.isEmpty())
            return invalid();
        return ProgressCodec.decode(payload);
    }

    private static ProgressCodec.Load invalid() {
        return new ProgressCodec.Load(new CampaignProgress(),ProgressCodec.Status.CORRUPT);
    }
    private static String checksum(String value) {
        CRC32 crc=new CRC32();
        crc.update(value.getBytes(StandardCharsets.UTF_8));
        return String.format(Locale.ROOT,"%08x",crc.getValue());
    }
}
