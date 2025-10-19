package com.dumptruck;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8000), 0);
        server.createContext("/", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                String method = exchange.getRequestMethod();
                System.out.println("Received request: " + method + " " + exchange.getRequestURI());
                if (method.equals("GET")) {
                    String path = exchange.getRequestURI().getPath();
                    System.out.println("Serving file: " + path);
                    try {
                        if (path.equals("/") || path.equals("/index.html")) {
                            String html = Files.readString(Paths.get("web/index.html"));
                            sendResponse(exchange, 200, html, "text/html");
                        } else if (path.equals("/styles.css")) {
                            String css = Files.readString(Paths.get("web/styles.css"));
                            sendResponse(exchange, 200, css, "text/css");
                        } else if (path.equals("/script.js")) {
                            String js = Files.readString(Paths.get("web/script.js"));
                            sendResponse(exchange, 200, js, "application/javascript");
                        } else {
                            sendResponse(exchange, 404, "Not Found", "text/plain");
                        }
                    } catch (IOException e) {
                        System.err.println("Error serving file: " + e.getMessage());
                        sendResponse(exchange, 500, "Server Error: " + e.getMessage(), "text/plain");
                    }
                } else if (method.equals("POST")) {
                    try {
                        InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
                        BufferedReader br = new BufferedReader(isr);
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                        String decodedData = URLDecoder.decode(sb.toString(), StandardCharsets.UTF_8.name());
                        System.out.println("POST data (decoded): " + decodedData);
                        String[] params = decodedData.split("&");
                        if (params.length < 10) {
                            throw new IllegalArgumentException("Incomplete form data: expected 10 parameters, got " + params.length);
                        }
                        int numTrucks = Integer.parseInt(params[0].split("=")[1].trim());
                        int numLoaders = Integer.parseInt(params[1].split("=")[1].trim());
                        int numScales = Integer.parseInt(params[2].split("=")[1].trim());
                        int stopTime = Integer.parseInt(params[3].split("=")[1].trim());
                        int[] initialState = new int[4];
                        String[] stateParams = params[4].split("=")[1].trim().split("\\s*,\\s*");
                        System.out.println("Initial state params: " + Arrays.toString(stateParams));
                        if (stateParams.length != 4) {
                            throw new IllegalArgumentException("Initial state must have exactly 4 values, got " + stateParams.length + ": " + Arrays.toString(stateParams));
                        }
                        for (int i = 0; i < 4; i++) {
                            initialState[i] = Integer.parseInt(stateParams[i].trim());
                        }
                        List<Integer> loaderQueue = parseList(params[5].split("=")[1]);
                        List<Integer> scaleQueue = parseList(params[6].split("=")[1]);
                        List<Integer> loader = parseList(params[7].split("=")[1]);
                        List<Integer> scale = parseList(params[8].split("=")[1]);
                        List<Integer> travel = parseList(params[9].split("=")[1]);

                        DumpTruckSimulation sim = new DumpTruckSimulation(numTrucks, numLoaders, numScales, stopTime,
                                initialState, loaderQueue, scaleQueue, loader, scale, travel);
                        String result = sim.runSimulation();
                        sendResponse(exchange, 200, result, "application/json");
                    } catch (Exception e) {
                        System.err.println("Error processing POST: " + e.getMessage());
                        e.printStackTrace();
                        sendResponse(exchange, 400, "Error: " + e.getMessage(), "text/plain");
                    }
                }
            }

            private void sendResponse(HttpExchange exchange, int code, String response, String contentType) throws IOException {
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(code, response.length());
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
            }

            private List<Integer> parseList(String str) {
                if (str.equals("[]") || str.equals("None")) return new ArrayList<>();
                String[] items = str.replaceAll("[\\[\\]]", "").split(",");
                List<Integer> list = new ArrayList<>();
                for (String item : items) {
                    if (!item.trim().isEmpty()) list.add(Integer.parseInt(item.trim()));
                }
                return list;
            }
        });
        server.setExecutor(null);
        server.start();
        System.out.println("Server running on port 8000");
    }
}