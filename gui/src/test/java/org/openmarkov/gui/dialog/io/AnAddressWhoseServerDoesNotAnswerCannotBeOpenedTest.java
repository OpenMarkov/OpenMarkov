/*
 * Copyright (c) CISIAD, UNED, Spain, 2026. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */
package org.openmarkov.gui.dialog.io;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openmarkov.core.exception.ProbNetParserException;
import org.openmarkov.core.testTags.TestSpeed;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A web address whose server cannot be reached is reported as a file that cannot be opened, with the address and the
 * reason.
 *
 * @author Manuel Arias
 */
@Tag(TestSpeed.FAST)
class AnAddressWhoseServerDoesNotAnswerCannotBeOpenedTest {

    @Test void aServerThatDoesNotAnswerIsAFileThatCannotBeOpened() throws Exception {
        int closedPort;
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            closedPort = server.getLocalPort();
        }
        String address = "http://127.0.0.1:" + closedPort + "/BN-asia.pgmx";

        ProbNetParserException.CannotOpenFile refused = assertThrows(ProbNetParserException.CannotOpenFile.class,
                () -> NetsIO.openNetworkURL(URI.create(address).toURL()));

        assertTrue(refused.toString().contains(address), refused.toString());
    }

    @Test void theMessageSaysThatTheServerCannotBeFound() throws Exception {
        URL address = URI.create("https://one.invalid/BN-asia.pgmx").toURL();

        IOException refused = assertThrows(IOException.class, () -> Redirections.finalAddressOf(address, url -> {
            throw new UnknownHostException(url.getHost());
        }));

        assertEquals("The server one.invalid cannot be found", refused.getMessage());
    }
}
