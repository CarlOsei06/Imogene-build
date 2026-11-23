package com.service;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

public final class GAService {
    private GAService() {
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8081 : Integer.parseInt(args[0]);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        GAHandler handler = new GAHandler();
        server.createContext("/ga/start", handler);
        server.createContext("/ga/step", handler);
        server.createContext("/ga/best", handler);
        server.createContext("/ga/smooth", handler);
        server.start();
        System.out.println("Imogene-GA service running at http://localhost:" + port);
    }
}
