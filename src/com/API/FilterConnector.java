package com.API;

import com.application.panels.ConnectionScreen;
import com.utils.BitMapImage;
import com.utils.Util;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class FilterConnector {

    public static final String FILTER_GRAYSCALE = "grayscale";
    public static final String FILTER_INVERT = "invert";
    //Josh: Added Filters
    public static final String FILTER_SMOOTH_SOFT = "smooth_soft";
    public static final String FILTER_SMOOTH_MEDIUM = "smooth_medium";
    public static final String FILTER_SMOOTH_HARD = "smooth_hard";
    public static final String FILTER_REBALANCE_RED = "rebalance_red";
    public static final String FILTER_REBALANCE_GREEN = "rebalance_green";
    public static final String FILTER_REBALANCE_BLUE = "rebalance_blue";
    // Josh: Added Spectrum Projection Filters
    public static final String PROJECTION_RED_GREEN = "red_green";
    public static final String PROJECTION_GREEN_BLUE = "green_blue";
    public static final String PROJECTION_BLUE_RED = "blue_red";
    public static final String PROJECTION_HUE_SATURATION = "hue_saturation";
    public static final String PROJECTION_SATURATION_LIGHTNESS = "saturation_lightness";
    public static final String PROJECTION_LIGHTNESS_HUE = "lightness_hue";

    public static BitMapImage requestFilter(String type, BitMapImage image) throws IOException, InterruptedException {

        String remote = ConnectionScreen.getInstance().getRemote();

        String imageJson = Util.arrayToJson(image.getRgb());

        String jsonBody = String.format("{\"type\":\"" + type + "\",\"image\":\"%s\"}", imageJson);

        // Send request
        HttpResponse<String> response;
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(remote + "/filter"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        }

        String imageString = response.body();

        int[][][] rgb = Util.parse3DArray(imageString);

        return new BitMapImage(rgb);
    }

}
