package com.picacomic.fregata.b;

import com.picacomic.fregata.MyApplication;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import okhttp3.Dns;

/* JADX INFO: compiled from: HttpDns.java */
/* JADX INFO: loaded from: classes.dex */
public class b implements Dns {
    @Override // okhttp3.Dns
    public List<InetAddress> lookup(String str) throws UnknownHostException {
        com.picacomic.fregata.utils.f.aA("DNS lookup hostname: " + str);
        if (MyApplication.by() == null) {
            return Dns.SYSTEM.lookup(str);
        }
        try {
            if (!usesServerAddresses(str)) return Dns.SYSTEM.lookup(str);
            String[] addresses = com.picacomic.fregata.utils.e.ao(MyApplication.by());
            List<InetAddress> resolved = new ArrayList<>();
            if (addresses != null) {
                for (String address : addresses) {
                    if (address == null || address.trim().isEmpty()) continue;
                    try {
                        resolved.add(InetAddress.getByName(address.trim()));
                    } catch (UnknownHostException ignored) {
                        // A stale entry must not hide the remaining usable addresses.
                    }
                }
            }
            if (!resolved.isEmpty()) return resolved;
        } catch (RuntimeException ignored) {
            // Missing or invalid saved settings should use ordinary DNS.
        }
        return Dns.SYSTEM.lookup(str);
    }

    private boolean usesServerAddresses(String hostname) {
        String host = hostname.toLowerCase(Locale.ROOT);
        if (host.equals("picaapi.picacomic.com") || host.matches("storage[0-9]+\\.picacomic\\.com")) {
            return true;
        }
        String imageServer = com.picacomic.fregata.utils.e.S(MyApplication.by());
        if (imageServer == null) return false;
        try {
            return hostname.equalsIgnoreCase(URI.create(imageServer).getHost());
        } catch (IllegalArgumentException ignored) {
            return false;
        }
    }
}
