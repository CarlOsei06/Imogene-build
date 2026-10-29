package com.API;

import com.application.panels.ConnectionScreen;
import com.utils.BitMapImage;
import com.utils.Util;
import java.io.OutputStream;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class GAConnector {

    // Initialise the GA on the backend
    public static void requestStart(int height, int width,
                                    int population, int elite,
                                    int regeneration,
                                    String generationFunction,
                                    String selectionFunction,
                                    String crossoverFunction,
                                    String mutationFunction,
                                    String fitnessFunction,
                                    BitMapImage targetImage) throws IOException {

        String remote = ConnectionScreen.getInstance().getRemote();

        String endpoint = remote + "/ga/start"
                + "?height=" + height
                + "&width=" + width
                + "&population=" + population
                + "&elite=" + elite
                + "&regeneration=" + regeneration
                + "&generationFunction=" + generationFunction
                + "&selectionFunction=" + selectionFunction
                + "&crossoverFunction=" + crossoverFunction
                + "&mutationFunction=" + mutationFunction
                + "&fitnessFunction=" + fitnessFunction;

        HttpURLConnection conn =
                (HttpURLConnection) new URL(endpoint).openConnection();

        conn.setRequestMethod("POST");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(30000);


        try {

            if (targetImage != null) {
                String json = Util.arrayToJson(targetImage.getRgb());

                conn.setDoOutput(true);
                conn.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                );

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }
            }

            int status = conn.getResponseCode();

            if (status != 200) {
                throw new IOException("GA initialisation failed: HTTP " + status);
            }
        } finally {
            conn.disconnect();
        }
    }

    // Execute one generation on the backend
    public static BitMapImage requestStep() throws IOException {

        String remote = ConnectionScreen.getInstance().getRemote();

        HttpURLConnection conn =
                (HttpURLConnection) new URL(remote + "/ga/step").openConnection();

        conn.setRequestMethod("POST");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(30000);

        try {
            if (conn.getResponseCode() != 200) {
                throw new IOException("GA step failed: HTTP " + conn.getResponseCode());
            }

            String response = new String(
                    conn.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            int[][][] rgb = Util.parse3DArray(response);

            return new BitMapImage(rgb);
        } finally {
            conn.disconnect();
        }
    }

    // Retrieve the latest best image from the backend
    public static BitMapImage requestBest() throws IOException {

        String remote = ConnectionScreen.getInstance().getRemote();

        HttpURLConnection conn =
                (HttpURLConnection) new URL(remote + "/ga/best").openConnection();

        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(30000);

        try {
            if (conn.getResponseCode() != 200) {
                throw new IOException("Retrieving best image failed: HTTP "
                        + conn.getResponseCode());
            }

            String response = new String(
                    conn.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            return new BitMapImage(Util.parse3DArray(response));
        } finally {
            conn.disconnect();
        }
    }
    public static BitMapImage requestSmooth() throws IOException {

        String remote = ConnectionScreen.getInstance().getRemote();

        HttpURLConnection conn = (HttpURLConnection)
                new URL(remote + "/ga/smooth").openConnection();

        conn.setRequestMethod("POST");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(30000);

        try {
            int status = conn.getResponseCode();

            if (status != 200) {
                throw new IOException("GA smoothing failed: HTTP " + status);
            }

            String response = new String(
                    conn.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            return new BitMapImage(Util.parse3DArray(response));

        } finally {
            conn.disconnect();
        }
    }
}
