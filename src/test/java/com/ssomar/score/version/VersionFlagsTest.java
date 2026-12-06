package com.ssomar.score.version;

import com.ssomar.score.SCore;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

/** SCore.initVersion() on the version strings of 26.3, 26.4 and a later version. */
class VersionFlagsTest {

    private Server previous;

    private void serverVersion(String version) throws Exception {
        Field f = Bukkit.class.getDeclaredField("server");
        f.setAccessible(true);
        previous = (Server) f.get(null);
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[]{Server.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getVersion": return version;
                case "getName": return "Paper";
                case "getBukkitVersion": return "26-R0.1-SNAPSHOT";
                case "hashCode": return 1;
                case "equals": return proxy == args[0];
                case "toString": return "test server";
                default: return null;
            }
        });
        f.set(null, server);
        SCore.initVersion();
    }

    @AfterEach
    void restore() throws Exception {
        Field f = Bukkit.class.getDeclaredField("server");
        f.setAccessible(true);
        f.set(null, previous);
    }

    @Test
    void paper264() throws Exception {
        serverVersion("26.4-12-abcdef (MC: 26.4)");
        assertTrue(SCore.is26v4());
        assertFalse(SCore.is26v3());
        assertTrue(SCore.is26v4Plus());
        assertTrue(SCore.is26v3Plus());
        assertTrue(SCore.is26v1Plus());
        assertTrue(SCore.is1v21v11Plus());
        assertTrue(SCore.is1v12Plus());
    }

    @Test
    void paper263StaysBelow264() throws Exception {
        serverVersion("26.3-273-abcdef (MC: 26.3)");
        assertTrue(SCore.is26v3());
        assertFalse(SCore.is26v4());
        assertFalse(SCore.is26v4Plus());
        assertTrue(SCore.is26v3Plus());
    }

    @Test
    void laterVersionIsHandledLikeTheNewestKnown() throws Exception {
        serverVersion("26.5-1-abcdef (MC: 26.5)");
        assertFalse(SCore.is26v4());
        assertTrue(SCore.is26v4Plus());
        assertTrue(SCore.is1v12Plus());
    }

    @Test
    void releaseCandidateVersionString() throws Exception {
        // Paper 26.4 RC builds: "(MC: 26.4 Release Candidate 1)"; isVersionBetween threw NumberFormatException and
        // disabled ExecutableItems while it created its default items
        serverVersion("26.4-rc-1-DEV-7ee47d9 (MC: 26.4 Release Candidate 1)");
        assertTrue(SCore.is26v4());
        assertTrue(SCore.isVersionBetween("1.21.4", ""));
        assertTrue(SCore.isVersionBetween("26.4", "26.4"));
        assertFalse(SCore.isVersionBetween("1.12", "1.21.11"));
        assertFalse(SCore.isVersionBetween("26.5", ""));
    }

    @Test
    void isVersionBetweenOnAReleaseString() throws Exception {
        serverVersion("1.21.11-132-abcdef (MC: 1.21.11)");
        assertTrue(SCore.isVersionBetween("1.21.4", "1.21.11"));
        assertTrue(SCore.isVersionBetween("1_20_5.yml", ""));
        assertFalse(SCore.isVersionBetween("26.1", ""));
    }
}
