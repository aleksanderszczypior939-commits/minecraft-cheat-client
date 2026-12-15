package pl.lumen.client.core;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.*;

/**
 * Decides whether restricted modules may run. They may in single-player, on a server on
 * this computer, and on private-network servers the user explicitly authorized.
 * Public internet addresses can never be authorized.
 */
public final class SafetyGate {
    public enum State { NO_WORLD, SINGLEPLAYER, TEST_SERVER, BLOCKED }

    private final Set<String> authorized = new LinkedHashSet<>();
    private State state = State.NO_WORLD;

    public State state() { return state; }

    public boolean allowsRestricted() {
        return state == State.SINGLEPLAYER || state == State.TEST_SERVER;
    }

    public Set<String> authorized() { return Collections.unmodifiableSet(authorized); }

    public static String normalize(String address) {
        String a = address.trim().toLowerCase(Locale.ROOT);
        if (a.endsWith(".")) a = a.substring(0, a.length() - 1);
        return a;
    }

    public boolean authorize(String address) {
        String a = normalize(address);
        return !a.isEmpty() && authorized.add(a);
    }

    public boolean revoke(String address) {
        return authorized.remove(normalize(address));
    }

    public void leaveWorld() { state = State.NO_WORLD; }

    public void enterSingleplayer() { state = State.SINGLEPLAYER; }

    /**
     * @param address the address as typed in the server list
     * @param remote the address the socket is really connected to, or null if unknown
     */
    public void enterServer(String address, InetAddress remote) {
        if (remote != null && remote.isLoopbackAddress()) state = State.TEST_SERVER;
        else if (remote != null && isPrivate(remote) && authorized.contains(normalize(address))) state = State.TEST_SERVER;
        else state = State.BLOCKED;
    }

    public static boolean isPrivate(InetAddress address) {
        if (address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress()) return true;
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) {
            // 100.64.0.0/10, used by private VPNs such as Tailscale
            return (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64;
        }
        // IPv6 unique local addresses fc00::/7
        return address instanceof Inet6Address && (b[0] & 0xfe) == 0xfc;
    }
}
