package fr.barathon.getdrunk.services;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GoogleMapsScraper - A service for scraping bar images from Google Maps
 * This class provides methods to search for bar images using Google Maps
 * and download them for display in the application.
 * 
 * Note: Web scraping may violate terms of service. This is for educational
 * purposes only.
 */
public class GoogleMapsScraper {
    private static final String TAG = "GoogleMapsScraper";
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36";
    private static final ExecutorService executor = Executors.newFixedThreadPool(4);

    /**
     * Interface for callback when image scraping completes
     */
    public interface ImageScrapingCallback {
        void onImageObtained(Bitmap bitmap);

        void onError(Exception e);
    }

    /**
     * Fetch an image for a bar from Google Maps
     * 
     * @param barName   The name of the bar
     * @param latitude  Current latitude
     * @param longitude Current longitude
     * @param callback  Callback for when image is ready
     */
    public static void fetchBarImage(String barName, double latitude, double longitude,
            ImageScrapingCallback callback) {
        executor.execute(() -> {
            try {
                // First get the image URL
                String imageUrl = getImageUrlFromGoogleMaps(barName, latitude, longitude);
                if (imageUrl != null) {
                    // Then download the image
                    Bitmap bitmap = downloadImage(imageUrl);
                    if (bitmap != null) {
                        callback.onImageObtained(bitmap);
                    } else {
                        callback.onError(new Exception("Failed to download image"));
                    }
                } else {
                    callback.onError(new Exception("Could not find image URL"));
                }
            } catch (Exception e) {
                Log.e(TAG, "Error scraping bar image", e);
                callback.onError(e);
            }
        });
    }

    /**
     * Asynchronously get an image URL from Google Maps search
     * 
     * @param barName   Name of the bar
     * @param latitude  Current latitude
     * @param longitude Current longitude
     * @return Future containing the image URL or null
     */
    public static Future<String> getImageUrlAsync(String barName, double latitude, double longitude) {
        return executor.submit(() -> getImageUrlFromGoogleMaps(barName, latitude, longitude));
    }

    /**
     * Asynchronously download an image from a URL
     * 
     * @param imageUrl URL of the image to download
     * @return Future containing the downloaded Bitmap or null
     */
    public static Future<Bitmap> downloadImageAsync(String imageUrl) {
        return executor.submit(() -> downloadImage(imageUrl));
    }

    /**
     * Scrape Google Maps for an image URL of a bar
     * 
     * @param barName   Name of the bar
     * @param latitude  Current latitude
     * @param longitude Current longitude
     * @return URL of bar image or null if not found
     */
    private static String getImageUrlFromGoogleMaps(String barName, double latitude, double longitude) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            // Create search query for Google Maps
            String query = barName.replace(" ", "+") + "+bar+near+" + latitude + "," + longitude;
            String urlString = "https://www.google.com/maps/search/" + URLEncoder.encode(query, "UTF-8");

            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "HTTP error code: " + responseCode);
                return null;
            }

            reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            // Extract image URL using regex
            String htmlContent = response.toString();

            // Regular expressions to try for finding image URLs
            String[] patterns = {
                    "\"(https://lh[\\d]+\\.googleusercontent\\.com/[^\"]+)\"", // Google Street View / User images
                    "\"(https://maps\\.googleapis\\.com/maps/api/place/js/PhotoService[^\"]+)\"", // Places API photos
                    "\"(https://www\\.google\\.com/maps/place/photo[^\"]+)\"", // Direct Google Maps photos
                    "\"(https://streetviewpixels[^\"]+)\"", // Street view pixels
                    "\"og:image\"\\s+content=\"([^\"]+)\"", // OG image meta tag
                    "\"image\":\\s*\"([^\"]+)\"" // JSON image URLs
            };

            for (String patternStr : patterns) {
                Pattern pattern = Pattern.compile(patternStr);
                Matcher matcher = pattern.matcher(htmlContent);

                if (matcher.find()) {
                    String foundUrl = matcher.group(1);
                    Log.d(TAG, "Found image URL: " + foundUrl);
                    return foundUrl;
                }
            }

            Log.w(TAG, "No image URL found for " + barName);
            return null;

        } catch (Exception e) {
            Log.e(TAG, "Error scraping Google Maps", e);
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    Log.e(TAG, "Error closing reader", e);
                }
            }

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Download an image from a URL
     * 
     * @param imageUrl URL of the image to download
     * @return Bitmap of the downloaded image or null if failed
     */
    private static Bitmap downloadImage(String imageUrl) {
        HttpURLConnection connection = null;
        InputStream inputStream = null;

        try {
            URL url = new URL(imageUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setDoInput(true);
            connection.connect();

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "HTTP error code when downloading image: " + responseCode);
                return null;
            }

            inputStream = connection.getInputStream();
            return BitmapFactory.decodeStream(inputStream);

        } catch (Exception e) {
            Log.e(TAG, "Error downloading image: " + e.getMessage(), e);
            return null;
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException e) {
                    Log.e(TAG, "Error closing input stream", e);
                }
            }

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Shutdowns the executor service
     * Call this method when the app is being destroyed
     */
    public static void shutdown() {
        executor.shutdown();
    }
}