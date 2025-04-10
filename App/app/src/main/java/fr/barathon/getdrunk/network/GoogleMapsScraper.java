package fr.barathon.getdrunk.network;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import fr.barathon.getdrunk.R;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.ConnectionPool;
import okhttp3.Dispatcher;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * GoogleMapsScraper - Bar image scraper using Google Maps search URLs
 * 
 * This class aggressively scrapes images from Google Maps using various search
 * approaches
 * and only falls back to local assets as a last resort
 */
public class GoogleMapsScraper {
    private static final String TAG = "GoogleMapsScraper";
    private static final String MAPS_SEARCH_URL_FORMAT = "https://www.google.com/maps/search/%s";
    private static final String MAPS_SEARCH_URL_FORMAT_PLACE = "https://www.google.com/maps/place/%s";
    private static final String USER_AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/116.0.0.0 Safari/537.36";

    // Optimisé pour les téléchargements parallèles
    private static final int MAX_PARALLEL_REQUESTS = 12;
    private static final int CONNECTION_TIMEOUT = 10;
    private static final int READ_TIMEOUT = 15;
    private static final int WRITE_TIMEOUT = 15;
    private static final int MAX_IDLE_CONNECTIONS = 24;
    private static final int KEEP_ALIVE_DURATION = 5; // minutes

    private static final Map<String, Bitmap> imageCache = new HashMap<>();
    // Thread pool avec plus de threads pour le téléchargement parallèle
    private static final ExecutorService executor = Executors.newFixedThreadPool(MAX_PARALLEL_REQUESTS);

    // Optimisation d'OkHttpClient pour les requêtes parallèles
    private static final OkHttpClient client;
    static {
        Dispatcher dispatcher = new Dispatcher();
        dispatcher.setMaxRequests(MAX_PARALLEL_REQUESTS);
        dispatcher.setMaxRequestsPerHost(MAX_PARALLEL_REQUESTS);

        ConnectionPool connectionPool = new ConnectionPool(
                MAX_IDLE_CONNECTIONS,
                KEEP_ALIVE_DURATION,
                TimeUnit.MINUTES);

        client = new OkHttpClient.Builder()
                .dispatcher(dispatcher)
                .connectionPool(connectionPool)
                .connectTimeout(CONNECTION_TIMEOUT, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT, TimeUnit.SECONDS)
                .writeTimeout(WRITE_TIMEOUT, TimeUnit.SECONDS)
                .build();
    }

    private static final Random random = new Random();

    // List of available local asset images as absolute last resort
    private static final String[] FALLBACK_IMAGES = {
            "stock_bar_7_1.jpg", "stock_bar_7_2.jpg", "stock_bar_7_3.jpg",
            "stock_bar_9_1.jpg", "stock_bar_9_2.jpg", "stock_bar_9_3.jpg",
            "stock_bar_10_1.jpg", "stock_bar_10_2.jpg", "stock_bar_10_3.jpg",
            "stock_bar_11_1.jpg", "stock_bar_11_2.jpg", "stock_bar_11_3.jpg",
            "stock_bar_12_1.jpg", "stock_bar_12_2.jpg", "stock_bar_12_3.jpg"
    };

    /**
     * Simple callback interface for image loading completion
     */
    public interface ImageCallback {
        void onImageLoaded(Bitmap bitmap);
    }

    /**
     * Load a bar image into the provided ImageView
     * Will attempt to fetch from Google Maps first, then fall back to local asset
     */
    public static void loadBarImage(String barName, double latitude, double longitude, ImageView imageView) {
        loadBarImage(barName, latitude, longitude, imageView, null);
    }

    /**
     * Load a bar image into the provided ImageView, with callback
     * Will attempt to fetch from Google Maps first, then fall back to local asset
     */
    public static void loadBarImage(String barName, double latitude, double longitude, ImageView imageView,
            ImageCallback callback) {
        // Check cache first
        if (imageCache.containsKey(barName)) {
            Bitmap cachedBitmap = imageCache.get(barName);
            imageView.setImageBitmap(cachedBitmap);
            // Notify via callback
            if (callback != null) {
                callback.onImageLoaded(cachedBitmap);
            }
            return;
        }

        // Set a placeholder initially
        imageView.setImageResource(R.drawable.ic_bar_placeholder);

        // Then try to fetch the actual bar image
        executor.execute(() -> {
            try {
                // Try multiple search methods until we find an image
                Bitmap bitmap = tryAllSearchMethods(barName, latitude, longitude);

                if (bitmap != null) {
                    // Cache the image
                    imageCache.put(barName, bitmap);

                    // Update the ImageView on the main thread
                    if (imageView != null) {
                        imageView.post(() -> imageView.setImageBitmap(bitmap));
                    }

                    // Notify via callback
                    if (callback != null) {
                        if (imageView != null && imageView.getContext() != null) {
                            new Handler(Looper.getMainLooper()).post(() -> callback.onImageLoaded(bitmap));
                        } else {
                            callback.onImageLoaded(bitmap);
                        }
                    }

                    return;
                }

                // If we get here, all methods failed - load a local image as fallback
                Log.d(TAG, "All search methods failed for " + barName + " - using fallback image");
                loadRandomLocalImage(imageView, callback);

            } catch (Exception e) {
                Log.e(TAG, "Error loading bar image: " + e.getMessage());
                // Fall back to local image
                loadRandomLocalImage(imageView, callback);
            }
        });
    }

    /**
     * Try all search methods to find an image for the bar
     */
    private static Bitmap tryAllSearchMethods(String barName, double latitude, double longitude) {
        List<SearchMethod> searchMethods = new ArrayList<>();

        // Add all the search methods we want to try, in order of preference
        searchMethods.add(() -> searchBarMainPhoto(barName));
        searchMethods.add(() -> searchBarDirectly(barName));
        searchMethods.add(() -> searchBarWithPlacePath(barName));
        searchMethods.add(() -> searchBarWithPreview(barName));
        searchMethods.add(() -> searchBarWithCity(barName, latitude, longitude));
        searchMethods.add(() -> searchBarWithTypeAndLocation(barName, "bar", latitude, longitude));
        searchMethods.add(() -> searchBarWithTypeAndLocation(barName, "pub", latitude, longitude));
        searchMethods.add(() -> searchBarWithKeywords(barName, "exterior"));
        searchMethods.add(() -> searchBarWithKeywords(barName, "interior"));
        searchMethods.add(() -> searchBarWithPlaceDataView(barName));

        // Try each method until one works
        for (SearchMethod method : searchMethods) {
            try {
                Bitmap bitmap = method.search();
                if (bitmap != null) {
                    return bitmap;
                }
            } catch (Exception e) {
                Log.e(TAG, "Search method failed: " + e.getMessage());
                // Continue to next method
            }
        }

        return null;
    }

    // Interface for different search methods
    private interface SearchMethod {
        Bitmap search() throws Exception;
    }

    /**
     * Search for bar directly by name
     */
    private static Bitmap searchBarDirectly(String barName) throws Exception {
        String searchQuery = URLEncoder.encode(barName, "UTF-8");
        String mapsUrl = String.format(MAPS_SEARCH_URL_FORMAT, searchQuery);
        Log.d(TAG, "Searching bar directly: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search for bar with city
     */
    private static Bitmap searchBarWithCity(String barName, double latitude, double longitude) throws Exception {
        // This would ideally use reverse geocoding to get the city
        // For now, just use coordinates
        String searchQuery = URLEncoder.encode(barName + " " + latitude + "," + longitude, "UTF-8");
        String mapsUrl = String.format(MAPS_SEARCH_URL_FORMAT, searchQuery);
        Log.d(TAG, "Searching bar with location: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search for bar with type and location
     */
    private static Bitmap searchBarWithTypeAndLocation(String barName, String type, double latitude, double longitude)
            throws Exception {
        String searchQuery = URLEncoder.encode(barName + " " + type + " " + latitude + "," + longitude, "UTF-8");
        String mapsUrl = String.format(MAPS_SEARCH_URL_FORMAT, searchQuery);
        Log.d(TAG, "Searching with type and location: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search for bar with keywords
     */
    private static Bitmap searchBarWithKeywords(String barName, String keyword) throws Exception {
        String searchQuery = URLEncoder.encode(barName + " " + keyword, "UTF-8");
        String mapsUrl = String.format(MAPS_SEARCH_URL_FORMAT, searchQuery);
        Log.d(TAG, "Searching with keyword " + keyword + ": " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search for bar using the place path
     */
    private static Bitmap searchBarWithPlacePath(String barName) throws Exception {
        String searchQuery = URLEncoder.encode(barName, "UTF-8");
        String mapsUrl = String.format(MAPS_SEARCH_URL_FORMAT_PLACE, searchQuery);
        Log.d(TAG, "Searching with place path: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search for bar with place data view format
     * This uses the specific place view URL format which often contains higher
     * quality images
     */
    private static Bitmap searchBarWithPlaceDataView(String barName) throws Exception {
        String searchQuery = URLEncoder.encode(barName, "UTF-8");
        String mapsUrl = String.format("https://www.google.com/maps/place/data=!4m2!3m1!1s0x%s", searchQuery);
        Log.d(TAG, "Searching with place data view: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search specifically for the bar's main photo
     */
    private static Bitmap searchBarMainPhoto(String barName) throws Exception {
        String searchQuery = URLEncoder.encode(barName + " photo", "UTF-8");
        String mapsUrl = String.format(MAPS_SEARCH_URL_FORMAT, searchQuery);
        Log.d(TAG, "Searching for main bar photo: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search for bar using Google's place preview URL
     */
    private static Bitmap searchBarWithPreview(String barName) throws Exception {
        String searchQuery = URLEncoder.encode(barName, "UTF-8");
        String mapsUrl = String.format("https://www.google.com/maps/preview/place/%s", searchQuery);
        Log.d(TAG, "Searching with place preview: " + mapsUrl);

        return searchAndExtractImage(mapsUrl);
    }

    /**
     * Search and extract image helper
     */
    private static Bitmap searchAndExtractImage(String mapsUrl) throws Exception {
        // Fetch HTML content
        String html = fetchHtmlContent(mapsUrl);

        if (html != null && !html.isEmpty()) {
            // Extract image URL from HTML
            String imageUrl = extractImageUrl(html);

            if (imageUrl != null && !imageUrl.isEmpty()) {
                // Download the image
                Bitmap bitmap = downloadImage(imageUrl);
                if (bitmap != null) {
                    return bitmap;
                }
            }
        }

        return null;
    }

    /**
     * Fetch HTML content from a URL with comprehensive desktop browser headers
     */
    private static String fetchHtmlContent(String url) {
        try {
            // Create a request with desktop browser headers
            Request request = new Request.Builder()
                    .url(url)
                    // Full desktop Chrome user agent
                    .header("User-Agent",
                            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/116.0.0.0 Safari/537.36")
                    .header("Accept-Language", "fr-FR,fr;q=0.9,en-US;q=0.8,en;q=0.7")
                    .header("Accept",
                            "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7")
                    .header("Referer", "https://www.google.com/")
                    .header("sec-ch-ua",
                            "\"Chromium\";v=\"116\", \"Not)A;Brand\";v=\"24\", \"Google Chrome\";v=\"116\"")
                    .header("sec-ch-ua-mobile", "?0")
                    .header("sec-ch-ua-platform", "\"macOS\"")
                    .header("sec-fetch-dest", "document")
                    .header("sec-fetch-mode", "navigate")
                    .header("sec-fetch-site", "same-origin")
                    .header("cache-control", "max-age=0")
                    .header("upgrade-insecure-requests", "1")
                    .header("connection", "keep-alive")
                    .build();

            // Execute the request and get the response
            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    Log.e(TAG, "Failed to fetch HTML: " + response.code());
                    return null;
                }

                ResponseBody body = response.body();
                if (body == null) {
                    return null;
                }

                // Save the HTML for debugging if needed
                // saveHtmlToFile(body.string(), "google_maps_response.html");

                return body.string();
            }
        } catch (IOException e) {
            Log.e(TAG, "Error fetching HTML: " + e.getMessage());
            return null;
        }
    }

    /**
     * Extract image URL from Google Maps HTML
     */
    private static String extractImageUrl(String html) {
        try {
            // Simplest approach - just find the first googleusercontent link
            Pattern googleContentPattern = Pattern.compile("src=\"(https://lh\\d+\\.googleusercontent\\.com/[^\"]+)\"");
            Matcher matcher = googleContentPattern.matcher(html);
            if (matcher.find()) {
                String url = matcher.group(1).replace("\\u003d", "=");
                Log.d(TAG, "Found googleusercontent image: " + url);
                return url;
            }

            // If that doesn't work, try a more general pattern
            Pattern anyGoogleContentPattern = Pattern.compile("\"(https://[^\"]*googleusercontent[^\"]+)\"");
            matcher = anyGoogleContentPattern.matcher(html);
            if (matcher.find()) {
                String url = matcher.group(1).replace("\\u003d", "=");
                Log.d(TAG, "Found general googleusercontent image: " + url);
                return url;
            }

            return null;
        } catch (Exception e) {
            Log.e(TAG, "Error extracting image URL: " + e.getMessage());
            return null;
        }
    }

    /**
     * Download an image from a URL
     */
    private static Bitmap downloadImage(String imageUrl) {
        try {
            // Clean the URL - remove unnecessary escapes
            imageUrl = imageUrl.replace("\\=", "=").replace("\\&", "&").replace("\\-", "-");

            Log.d(TAG, "Downloading image from: " + imageUrl);

            // Try with the original URL first
            Bitmap bitmap = downloadWithUrl(imageUrl);
            if (bitmap != null) {
                return bitmap;
            }

            // If that fails, try variations of the URL

            // Try with a larger image size
            if (imageUrl.contains("=w") && imageUrl.contains("-h") && imageUrl.contains("-k-no")) {
                String largerUrl = imageUrl.replaceAll("=w\\d+-h\\d+-k-no", "=w1200-h800-k-no");
                Log.d(TAG, "Trying with larger dimensions: " + largerUrl);
                bitmap = downloadWithUrl(largerUrl);
                if (bitmap != null) {
                    return bitmap;
                }
            }

            // Try removing parameters
            if (imageUrl.contains("=")) {
                String baseUrl = imageUrl.substring(0, imageUrl.indexOf("="));
                Log.d(TAG, "Trying base URL without parameters: " + baseUrl);
                bitmap = downloadWithUrl(baseUrl);
                if (bitmap != null) {
                    return bitmap;
                }
            }

            // Try adding s0 parameter for requesting full size image
            String s0Url = imageUrl + (imageUrl.contains("?") ? "&" : "?") + "s0";
            Log.d(TAG, "Trying with s0 parameter: " + s0Url);
            bitmap = downloadWithUrl(s0Url);
            if (bitmap != null) {
                return bitmap;
            }

            return null;
        } catch (Exception e) {
            Log.e(TAG, "Error in image download process: " + e.getMessage());
            return null;
        }
    }

    /**
     * Helper method to download an image with a specific URL
     */
    private static Bitmap downloadWithUrl(String imageUrl) {
        try {
            // Create a request with browser-like headers
            Request request = new Request.Builder()
                    .url(imageUrl)
                    // Full desktop Chrome user agent
                    .header("User-Agent",
                            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/116.0.0.0 Safari/537.36")
                    .header("Accept", "image/avif,image/webp,image/apng,image/svg+xml,image/*,*/*;q=0.8")
                    .header("Accept-Language", "fr-FR,fr;q=0.9,en-US;q=0.8,en;q=0.7")
                    .header("Referer", "https://www.google.com/maps/")
                    .header("sec-ch-ua",
                            "\"Chromium\";v=\"116\", \"Not)A;Brand\";v=\"24\", \"Google Chrome\";v=\"116\"")
                    .header("sec-ch-ua-mobile", "?0")
                    .header("sec-ch-ua-platform", "\"macOS\"")
                    .header("sec-fetch-dest", "image")
                    .header("sec-fetch-mode", "no-cors")
                    .header("sec-fetch-site", "same-site")
                    .build();

            try (Response response = client.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    Log.d(TAG, "Failed to download image: " + response.code());
                    return null;
                }

                ResponseBody body = response.body();
                if (body == null) {
                    return null;
                }

                byte[] bytes = body.bytes();
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            }
        } catch (Exception e) {
            Log.d(TAG, "Error downloading image: " + e.getMessage());
            return null;
        }
    }

    /**
     * Load a random local image from assets as fallback
     */
    private static void loadRandomLocalImage(ImageView imageView) {
        loadRandomLocalImage(imageView, null);
    }

    /**
     * Load a random local image from assets as fallback, with callback
     */
    private static void loadRandomLocalImage(ImageView imageView, ImageCallback callback) {
        if (imageView == null)
            return;

        executor.execute(() -> {
            try {
                // Select a random image from our asset folder
                String randomImage = FALLBACK_IMAGES[random.nextInt(FALLBACK_IMAGES.length)];
                String assetPath = "bar_images/" + randomImage;

                // Load the image from assets
                InputStream inputStream = imageView.getContext().getAssets().open(assetPath);
                Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                inputStream.close();

                // Update the ImageView on the main thread
                if (bitmap != null) {
                    imageView.post(() -> imageView.setImageBitmap(bitmap));

                    // Notify via callback
                    if (callback != null) {
                        new Handler(Looper.getMainLooper()).post(() -> callback.onImageLoaded(bitmap));
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error loading local image: " + e.getMessage());
                // Notify callback with null bitmap to indicate failure
                if (callback != null) {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onImageLoaded(null));
                }
            }
        });
    }

    /**
     * Shut down the executor service when the app is closed
     */
    public static void shutdown() {
        executor.shutdown();
    }

    /**
     * Précharge les images pour une liste de bars en parallèle
     * Cette méthode lance toutes les requêtes d'images simultanément
     * 
     * @param barNames  Liste des noms de bars à précharger
     * @param latitude  Latitude actuelle
     * @param longitude Longitude actuelle
     */
    public static void preloadBarImages(List<String> barNames, double latitude, double longitude) {
        if (barNames == null || barNames.isEmpty()) {
            return;
        }

        Log.d(TAG, "Préchargement de " + barNames.size() + " images de bars en parallèle");

        // Lancer toutes les requêtes d'images en parallèle
        for (String barName : barNames) {
            // Ignorer les bars dont l'image est déjà en cache
            if (imageCache.containsKey(barName)) {
                continue;
            }

            // Lancer la recherche d'image sans associer d'ImageView
            executor.execute(() -> {
                try {
                    Bitmap bitmap = tryAllSearchMethods(barName, latitude, longitude);
                    if (bitmap != null) {
                        // Mettre en cache l'image
                        imageCache.put(barName, bitmap);
                        Log.d(TAG, "Image préchargée avec succès pour " + barName);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Erreur lors du préchargement de l'image pour " + barName + ": " + e.getMessage());
                }
            });
        }
    }

    /**
     * Récupère une image depuis le cache (après préchargement)
     * 
     * @param barName Nom du bar
     * @return Bitmap de l'image si elle est en cache, null sinon
     */
    public static Bitmap getCachedImage(String barName) {
        return imageCache.getOrDefault(barName, null);
    }
}