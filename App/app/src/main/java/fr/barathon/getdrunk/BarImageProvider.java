package fr.barathon.getdrunk;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * BarImageProvider - A simplified class for fetching bar images from Google
 * Maps
 * 
 * This class uses a thread pool to handle network operations off the main
 * thread,
 * and provides a simple API for fetching images from Google Maps.
 */
public class BarImageProvider {
    private static final String TAG = "BarImageProvider";
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final Map<String, Bitmap> imageCache = new HashMap<>();

    public interface ImageCallback {
        void onImageLoaded(Bitmap bitmap);
    }

    /**
     * Load a bar image and set it on the given ImageView
     * 
     * @param barName   Name of the bar
     * @param latitude  Current latitude
     * @param longitude Current longitude
     * @param imageView ImageView to display the image
     */
    public static void loadBarImage(String barName, double latitude, double longitude, ImageView imageView) {
        // Check cache first
        if (imageCache.containsKey(barName)) {
            imageView.setImageBitmap(imageCache.get(barName));
            return;
        }

        // Set default placeholder
        imageView.setImageResource(R.drawable.ic_bar_placeholder);

        // Load the image in the background
        executor.execute(() -> {
            try {
                // Search for bar on Google Maps
                String query = URLEncoder.encode(barName + " bar near " + latitude + "," + longitude, "UTF-8");
                String urlString = "https://www.google.com/maps/search/" + query;

                // Get the HTML content
                String html = fetchHtmlContent(urlString);
                if (html == null)
                    return;

                // Extract image URL
                String imageUrl = extractImageUrl(html);
                if (imageUrl == null)
                    return;

                // Download the image
                Bitmap bitmap = downloadImage(imageUrl);
                if (bitmap == null)
                    return;

                // Cache the image
                imageCache.put(barName, bitmap);

                // Update UI on main thread
                mainHandler.post(() -> {
                    imageView.setImageBitmap(bitmap);
                });

            } catch (Exception e) {
                Log.e(TAG, "Error loading bar image: " + e.getMessage(), e);
            }
        });
    }

    /**
     * Fetch HTML content from the given URL
     */
    private static String fetchHtmlContent(String urlString) {
        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            URL url = new URL(urlString);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/91.0.4472.124 Safari/537.36");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                Log.w(TAG, "HTTP error code: " + responseCode);
                return null;
            }

            reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            return response.toString();

        } catch (Exception e) {
            Log.e(TAG, "Error fetching HTML: " + e.getMessage(), e);
            return null;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    // Ignore
                }
            }

            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Extract image URL from HTML content
     */
    private static String extractImageUrl(String html) {
        // Try different patterns to find images
        String[] patterns = {
                "\"(https://lh[\\d]+\\.googleusercontent\\.com/[^\"]+)\"",
                "\"(https://maps\\.googleapis\\.com/maps/api/place/js/PhotoService[^\"]+)\"",
                "\"(https://streetviewpixels[^\"]+)\"",
                "\"og:image\"\\s+content=\"([^\"]+)\""
        };

        for (String patternStr : patterns) {
            Pattern pattern = Pattern.compile(patternStr);
            Matcher matcher = pattern.matcher(html);

            if (matcher.find()) {
                return matcher.group(1);
            }
        }

        return null;
    }

    /**
     * Download image from URL
     */
    private static Bitmap downloadImage(String imageUrl) {
        HttpURLConnection connection = null;

        try {
            URL url = new URL(imageUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setDoInput(true);

            return BitmapFactory.decodeStream(connection.getInputStream());

        } catch (Exception e) {
            Log.e(TAG, "Error downloading image: " + e.getMessage(), e);
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Clean up resources
     */
    public static void shutdown() {
        executor.shutdown();
        imageCache.clear();
    }
}