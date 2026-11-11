package com.service;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;

public class GAService {

    public static void main(String[] args) throws IOException {

        int port = 8081;

        HttpServer server = HttpServer.create(
                new InetSocketAddress(port), 0
        );

        GAHandler gaHandler = new GAHandler();

        server.createContext("/ga/start", gaHandler);
        server.createContext("/ga/step", gaHandler);
        server.createContext("/ga/best", gaHandler);
        server.createContext("/ga/smooth", gaHandler);

        server.start();

        System.out.println(
                "Imogene-GA service running at http://localhost:" + port
        );
    }
}
