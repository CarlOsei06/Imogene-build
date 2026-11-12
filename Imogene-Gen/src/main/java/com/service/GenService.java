package com.service;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;

public final class GenService {

    private GenService() {
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8082 : Integer.parseInt(args[0]);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        GenHandler handler = new GenHandler();
        server.createContext("/generate", handler);
        server.createContext("/filter", handler);
        server.start();
        System.out.println("Imogene-Gen service running at http://localhost:" + port);
    }
}
